package com.sudantha.fluxdns.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

class ApiException(val code: Int, message: String) : IOException(message)
class AuthException(message: String = "Invalid username or password") : IOException(message)

/**
 * Native client for the FluxDNS dashboard REST API (same endpoints the web UI uses):
 * session-cookie auth via /api/auth/login and the `X-FluxDNS-UI: 1` header on every call.
 */
class FluxApi(private val prefs: Prefs) {

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        explicitNulls = false
    }

    private val cookies = mutableMapOf<String, MutableList<Cookie>>()
    private val loginMutex = Mutex()

    private val cookieJar = object : CookieJar {
        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            synchronized(this@FluxApi.cookies) {
                val list = this@FluxApi.cookies.getOrPut(url.host) { mutableListOf() }
                cookies.forEach { c -> list.removeAll { it.name == c.name && it.path == c.path }; list.add(c) }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(cookies) {
            val now = System.currentTimeMillis()
            val list = cookies[url.host] ?: return emptyList()
            list.removeAll { it.expiresAt < now }
            list.filter { it.matches(url) || (it.secure && url.scheme == "http" && it.copyInsecure().matches(url)) }
        }
    }

    val http: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    fun clearSession() = synchronized(cookies) { cookies.clear() }

    private fun base(): String {
        val raw = prefs.baseUrl.trim().trimEnd('/')
        if (raw.isEmpty()) throw IOException("Dashboard URL is not set")
        return raw
    }

    private fun buildRequest(method: String, path: String, body: String?): Request {
        val base = base()
        val url = (base + path).toHttpUrlOrNull() ?: throw IOException("Invalid dashboard URL: $base")
        val origin = "${url.scheme}://${url.host}${if (url.port != HttpUrl.defaultPort(url.scheme)) ":${url.port}" else ""}"
        val b = Request.Builder().url(url)
            .header("X-FluxDNS-UI", "1")
            .header("Accept", "application/json")
            .header("Origin", origin)
            .header("Referer", "$origin/")
        val rb = body?.toRequestBody(JSON_TYPE) ?: if (method == "GET") null else ByteArray(0).toRequestBody(null)
        return b.method(method, rb).build()
    }

    private suspend fun raw(method: String, path: String, body: String? = null): Pair<Int, String> =
        withContext(Dispatchers.IO) {
            http.newCall(buildRequest(method, path, body)).execute().use { r ->
                r.code to (r.body?.string() ?: "")
            }
        }

    /** Performs a request; on 401 transparently logs in with the saved credentials and retries once. */
    suspend fun call(method: String, path: String, body: String? = null): String {
        var (code, text) = raw(method, path, body)
        if (code == 401) {
            relogin()
            val r = raw(method, path, body)
            code = r.first
            text = r.second
        }
        if (code == 401) throw AuthException()
        if (code !in 200..299) throw ApiException(code, text.ifBlank { "HTTP $code" }.take(300))
        return text
    }

    private suspend fun relogin() = loginMutex.withLock { login(prefs.username, prefs.password) }

    suspend fun authStatus(): AuthStatus {
        val (code, text) = raw("GET", "/api/auth/status")
        if (code !in 200..299) throw ApiException(code, "Server responded with HTTP $code. Is this a FluxDNS dashboard URL?")
        return runCatching { json.decodeFromString(AuthStatus.serializer(), text) }
            .getOrElse { throw IOException("Not a FluxDNS dashboard (unexpected response)") }
    }

    suspend fun login(username: String, password: String) {
        val body = buildJsonObject {
            put("username", username)
            put("password", password)
        }.toString()
        val (code, _) = raw("POST", "/api/auth/login", body)
        if (code !in 200..299) throw AuthException()
    }

    suspend fun logout() {
        runCatching { raw("POST", "/api/auth/logout") }
        clearSession()
    }

    /** Connects: checks auth status and signs in when the dashboard has login enabled. */
    suspend fun connect(): AuthStatus {
        clearSession()
        val st = authStatus()
        if (st.authEnabled && !st.authenticated) {
            login(prefs.username, prefs.password)
            return authStatus().copy(authEnabled = true, authenticated = true)
        }
        return st
    }

    suspend fun config(): JsonObject = json.decodeFromString(JsonObject.serializer(), call("GET", "/api/config"))

    suspend fun putConfig(cfg: JsonObject) {
        call("PUT", "/api/config", cfg.toString())
    }

    suspend fun setupInfo(): SetupInfo = json.decodeFromString(SetupInfo.serializer(), call("GET", "/api/setup/info"))

    suspend fun live(): LiveStatus = coroutineScope {
        val s = async { json.decodeFromString(ServerStats.serializer(), call("GET", "/api/stats")) }
        val b = async { json.decodeFromString(BlockingStatus.serializer(), call("GET", "/api/blocking/status")) }
        val c = async { json.decodeFromString(CacheStatus.serializer(), call("GET", "/api/cache/status")) }
        LiveStatus(s.await(), b.await(), c.await())
    }

    suspend fun analytics(range: String, device: String): Analytics {
        val q = StringBuilder("/api/analytics?range=").append(enc(range))
        if (device.isNotEmpty()) q.append("&device=").append(enc(device))
        return json.decodeFromString(Analytics.serializer(), call("GET", q.toString()))
    }

    suspend fun logs(offset: Int, limit: Int, filter: String, query: String, after: Long): LogPage {
        val q = StringBuilder("/api/logs?offset=$offset&limit=$limit&filter=").append(enc(filter))
        if (query.isNotBlank()) q.append("&q=").append(enc(query.trim()))
        if (after > 0) q.append("&after=").append(after)
        return json.decodeFromString(LogPage.serializer(), call("GET", q.toString()))
    }

    suspend fun refreshBlocklists() { call("POST", "/api/blocking/refresh") }
    suspend fun flushCache() { call("POST", "/api/cache/flush") }
    suspend fun resetAnalytics() { call("POST", "/api/analytics/reset") }

    private fun enc(s: String) = java.net.URLEncoder.encode(s, "UTF-8")

    private fun Cookie.copyInsecure(): Cookie = Cookie.Builder()
        .name(name).value(value).path(path)
        .apply { if (hostOnly) hostOnlyDomain(domain) else domain(domain) }
        .expiresAt(expiresAt)
        .build()

    companion object {
        private val JSON_TYPE = "application/json".toMediaType()

        fun normalizeUrl(input: String): String {
            var s = input.trim().trimEnd('/')
            if (s.isEmpty()) return s
            if (!s.startsWith("http://", true) && !s.startsWith("https://", true)) s = "http://$s"
            return s
        }
    }
}
