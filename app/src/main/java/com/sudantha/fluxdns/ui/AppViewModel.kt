package com.sudantha.fluxdns.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sudantha.fluxdns.FluxApp
import com.sudantha.fluxdns.data.Analytics
import com.sudantha.fluxdns.data.AuthException
import com.sudantha.fluxdns.data.Cfg.str
import com.sudantha.fluxdns.data.Cfg.strList
import com.sudantha.fluxdns.data.Cfg.withStrings
import com.sudantha.fluxdns.data.FluxApi
import com.sudantha.fluxdns.data.LiveStatus
import com.sudantha.fluxdns.data.LogEntry
import com.sudantha.fluxdns.data.SetupInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonObject
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

sealed interface Conn {
    data object NotConfigured : Conn
    data object Connecting : Conn
    data class Connected(val username: String?, val authEnabled: Boolean) : Conn
    data class Failed(val message: String) : Conn
}

enum class Tab { Home, Logs, Shield, Lists, Settings }

@Immutable
data class LogRow(val id: Long, val e: LogEntry)

@Immutable
data class LogsState(
    val rows: List<LogRow> = emptyList(),
    val filter: String = "ALL",
    val query: String = "",
    val hasMore: Boolean = true,
    val loading: Boolean = false,
    val refreshing: Boolean = false,
    val paused: Boolean = false,
    val loadedOnce: Boolean = false,
)

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val fluxApp = app as FluxApp
    private val prefs = fluxApp.prefs
    val api: FluxApi = fluxApp.api

    private val _conn = MutableStateFlow<Conn>(if (prefs.isConfigured) Conn.Connecting else Conn.NotConfigured)
    val conn: StateFlow<Conn> = _conn.asStateFlow()

    private val _config = MutableStateFlow<JsonObject?>(null)
    val config: StateFlow<JsonObject?> = _config.asStateFlow()

    private val _setup = MutableStateFlow<SetupInfo?>(null)
    val setup: StateFlow<SetupInfo?> = _setup.asStateFlow()

    private val _live = MutableStateFlow<LiveStatus?>(null)
    val live: StateFlow<LiveStatus?> = _live.asStateFlow()

    private val _analytics = MutableStateFlow<Analytics?>(null)
    val analytics: StateFlow<Analytics?> = _analytics.asStateFlow()

    private val _range = MutableStateFlow("24h")
    val range: StateFlow<String> = _range.asStateFlow()

    private val _device = MutableStateFlow("")
    val device: StateFlow<String> = _device.asStateFlow()

    private val _analyticsLoading = MutableStateFlow(false)
    val analyticsLoading: StateFlow<Boolean> = _analyticsLoading.asStateFlow()

    private val _logs = MutableStateFlow(LogsState())
    val logs: StateFlow<LogsState> = _logs.asStateFlow()

    private val _tab = MutableStateFlow(Tab.Home)
    val tab: StateFlow<Tab> = _tab.asStateFlow()

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8, onBufferOverflow = BufferOverflow.DROP_OLDEST)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var pollJob: Job? = null
    private var foreground = false
    private var rowSeq = 0L
    private var newestTs = 0L
    private var logsJob: Job? = null
    private val saveMutex = Mutex()

    val savedUrl get() = prefs.baseUrl
    val savedUser get() = prefs.username
    val savedPass get() = prefs.password

    init {
        if (prefs.isConfigured) connect()
    }

    fun toast(msg: String) { _messages.tryEmit(msg) }

    fun selectTab(t: Tab) {
        if (_tab.value == t) return
        _tab.value = t
        when (t) {
            Tab.Home -> refreshAnalytics()
            Tab.Logs -> if (!_logs.value.loadedOnce) reloadLogs()
            else -> Unit
        }
    }

    fun onForeground(fg: Boolean) {
        foreground = fg
        if (fg) startPolling() else pollJob?.cancel()
    }

    // ---------------------------------------------------------------- connection

    fun saveConnection(url: String, user: String, pass: String) {
        val norm = FluxApi.normalizeUrl(url)
        if (norm.isBlank()) { toast("Enter your dashboard URL"); return }
        prefs.save(norm, user.trim().ifEmpty { "admin" }, pass)
        connect()
    }

    fun connect() {
        viewModelScope.launch {
            _conn.value = Conn.Connecting
            try {
                val st = api.connect()
                _conn.value = Conn.Connected(st.username ?: prefs.username, st.authEnabled)
                bootstrap()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _conn.value = Conn.Failed(friendly(e))
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            pollJob?.cancel()
            api.logout()
            prefs.password = ""
            _config.value = null
            _analytics.value = null
            _live.value = null
            _logs.value = LogsState()
            _conn.value = Conn.Failed("Signed out. Enter your password to sign in again.")
        }
    }

    private suspend fun bootstrap() {
        runCatching { _config.value = api.config() }.onFailure { toast(friendly(it)) }
        runCatching { _setup.value = api.setupInfo() }
        refreshAnalytics()
        refreshLive()
        if (_tab.value == Tab.Logs) reloadLogs()
        startPolling()
    }

    private fun startPolling() {
        if (!foreground || _conn.value !is Conn.Connected) return
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            while (isActive) {
                delay(3000)
                refreshLiveNow()
                when (_tab.value) {
                    Tab.Home -> fetchAnalytics(silent = true)
                    Tab.Logs -> if (!_logs.value.paused) pollNewLogs()
                    else -> Unit
                }
            }
        }
    }

    // ---------------------------------------------------------------- live / analytics

    fun refreshLive() { viewModelScope.launch { refreshLiveNow() } }

    private suspend fun refreshLiveNow() {
        runCatching { api.live() }.onSuccess { _live.value = it }.onFailure { handleBackground(it) }
    }

    fun setRange(r: String) { if (_range.value != r) { _range.value = r; refreshAnalytics() } }
    fun setDevice(d: String) { if (_device.value != d) { _device.value = d; refreshAnalytics() } }

    fun refreshAnalytics() { viewModelScope.launch { fetchAnalytics(silent = false) } }

    private suspend fun fetchAnalytics(silent: Boolean) {
        if (_conn.value !is Conn.Connected) return
        if (!silent) _analyticsLoading.value = true
        runCatching { api.analytics(_range.value, _device.value) }
            .onSuccess { _analytics.value = it }
            .onFailure { if (!silent) toast(friendly(it)) else handleBackground(it) }
        _analyticsLoading.value = false
    }

    // ---------------------------------------------------------------- logs

    fun setLogFilter(f: String) { if (_logs.value.filter != f) { _logs.update { it.copy(filter = f) }; reloadLogs() } }

    private var searchJob: Job? = null
    fun setLogQuery(q: String) {
        _logs.update { it.copy(query = q) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch { delay(320); reloadLogs() }
    }

    fun toggleLogPause() = _logs.update { it.copy(paused = !it.paused) }

    fun reloadLogs(pull: Boolean = false) {
        logsJob?.cancel()
        newestTs = 0
        _logs.update { it.copy(rows = if (pull) it.rows else emptyList(), hasMore = true, loading = true, refreshing = pull) }
        logsJob = viewModelScope.launch {
            val s = _logs.value
            runCatching { api.logs(0, PAGE, s.filter, s.query, 0) }
                .onSuccess { page ->
                    newestTs = page.items.firstOrNull()?.ts ?: 0
                    _logs.update {
                        it.copy(rows = page.items.map { e -> LogRow(++rowSeq, e) }, hasMore = page.hasMore,
                            loading = false, refreshing = false, loadedOnce = true)
                    }
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _logs.update { it.copy(loading = false, refreshing = false, loadedOnce = true) }
                    toast(friendly(e))
                }
        }
    }

    fun loadMoreLogs() {
        val s = _logs.value
        if (s.loading || !s.hasMore || !s.loadedOnce) return
        _logs.update { it.copy(loading = true) }
        logsJob = viewModelScope.launch {
            runCatching { api.logs(s.rows.size, PAGE, s.filter, s.query, 0) }
                .onSuccess { page ->
                    _logs.update {
                        it.copy(rows = it.rows + page.items.map { e -> LogRow(++rowSeq, e) }, hasMore = page.hasMore, loading = false)
                    }
                }
                .onFailure { e ->
                    if (e is CancellationException) throw e
                    _logs.update { it.copy(loading = false) }
                }
        }
    }

    private suspend fun pollNewLogs() {
        val s = _logs.value
        if (s.loading || !s.loadedOnce) return
        if (newestTs == 0L) { if (s.rows.isEmpty()) reloadLogs(); return }
        runCatching { api.logs(0, PAGE, s.filter, s.query, newestTs) }.onSuccess { page ->
            if (page.items.isEmpty()) return
            newestTs = page.items.first().ts
            _logs.update { cur ->
                val merged = page.items.map { LogRow(++rowSeq, it) } + cur.rows
                cur.copy(rows = if (merged.size > MAX_ROWS) merged.take(MAX_ROWS) else merged)
            }
        }
    }

    // ---------------------------------------------------------------- config

    /** Applies [transform] optimistically, PUTs the full config and rolls back on failure. */
    fun updateConfig(successMsg: String? = "Saved & applied live", transform: (JsonObject) -> JsonObject) {
        val old = _config.value ?: run { toast("Config not loaded yet"); return }
        val new = transform(old)
        _config.value = new
        viewModelScope.launch {
            saveMutex.withLock {
                _saving.value = true
                try {
                    api.putConfig(new)
                    successMsg?.let { toast(it) }
                    val newUser = new.str("auth.username", "admin")
                    val newPass = new.str("auth.password")
                    if (newUser != old.str("auth.username", "admin") || newPass != old.str("auth.password")) {
                        prefs.username = newUser
                        prefs.password = newPass
                        delay(400)
                        runCatching { api.connect() }
                    }
                    runCatching { _setup.value = api.setupInfo() }
                    delay(600)
                    refreshLiveNow()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _config.value = old
                    toast("Error: " + friendly(e))
                } finally {
                    _saving.value = false
                }
            }
        }
    }

    fun addDomain(kind: String, raw: String) {
        val d = raw.trim().removePrefix("https://").removePrefix("http://").substringBefore('/').lowercase()
        if (d.isEmpty()) return
        val path = if (kind == "deny") "blocking.manual_deny" else "blocking.allowlists"
        val list = _config.value?.strList(path) ?: return
        if (d in list) { toast("$d is already in the ${if (kind == "deny") "Denylist" else "Allowlist"}"); return }
        updateConfig(if (kind == "deny") "Blocked $d" else "Allowed $d") { it.withStrings(path, list + d) }
    }

    fun removeDomain(kind: String, d: String) {
        val path = if (kind == "deny") "blocking.manual_deny" else "blocking.allowlists"
        val list = _config.value?.strList(path) ?: return
        updateConfig("Removed $d") { it.withStrings(path, list - d) }
    }

    fun refreshBlocklists() = action("Refreshing blocklists in background…") { api.refreshBlocklists() }
    fun flushCache() = action("DNS cache flushed") { api.flushCache(); refreshLiveNow() }
    fun resetAnalytics() = action("Saved logs & analytics cleared") {
        api.resetAnalytics(); fetchAnalytics(true); reloadLogs(); refreshLiveNow()
    }

    private fun action(msg: String, block: suspend () -> Unit) {
        viewModelScope.launch {
            runCatching { block() }.onSuccess { toast(msg) }.onFailure { if (it !is CancellationException) toast(friendly(it)) }
        }
    }

    private fun handleBackground(e: Throwable) {
        if (e is AuthException) {
            pollJob?.cancel()
            _conn.value = Conn.Failed("Session expired — check your username & password")
        }
    }

    private fun friendly(e: Throwable): String = when (e) {
        is AuthException -> e.message ?: "Invalid username or password"
        is UnknownHostException -> "Can't resolve host. Check the dashboard URL."
        is ConnectException -> "Can't connect to the dashboard. Is the server running?"
        is SocketTimeoutException -> "Connection timed out"
        is javax.net.ssl.SSLException -> "TLS/SSL error: ${e.message}"
        else -> e.message ?: e.javaClass.simpleName
    }

    companion object {
        private const val PAGE = 50
        private const val MAX_ROWS = 2000
    }
}
