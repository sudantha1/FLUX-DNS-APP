package com.sudantha.fluxdns.data

import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Immutable
@Serializable
data class AuthStatus(
    @SerialName("auth_enabled") val authEnabled: Boolean = false,
    val authenticated: Boolean = false,
    val username: String? = null,
)

@Immutable
@Serializable
data class SetupInfo(
    @SerialName("dot_hostname") val dotHostname: String? = null,
    @SerialName("doh_url") val dohUrl: String? = null,
    @SerialName("server_host") val serverHost: String? = null,
    @SerialName("dns_port") val dnsPort: String? = null,
    @SerialName("client_ip") val clientIp: String? = null,
)

@Immutable
@Serializable
data class ServerStats(
    @SerialName("heap_mb") val heapMb: Double = 0.0,
    val goroutines: Long = 0,
    @SerialName("log_size_kb") val logSizeKb: Double = 0.0,
)

@Immutable
@Serializable
data class ListStat(val url: String = "", val count: Long = 0)

@Immutable
@Serializable
data class BlockingStatus(
    val refreshing: Boolean = false,
    @SerialName("denylist_exact") val denylistExact: Long = 0,
    @SerialName("denylist_wildcard") val denylistWildcard: Long = 0,
    @SerialName("last_refresh") val lastRefresh: String? = null,
    val lists: List<ListStat> = emptyList(),
)

@Immutable
@Serializable
data class CacheStatus(
    val entries: Long = 0,
    @SerialName("max_items") val maxItems: Long = 0,
    @SerialName("stale_hits") val staleHits: Long = 0,
    val prefetched: Long = 0,
)

@Immutable
@Serializable
data class LiveStatus(
    val stats: ServerStats = ServerStats(),
    val blocking: BlockingStatus = BlockingStatus(),
    val cache: CacheStatus = CacheStatus(),
)

@Immutable
@Serializable
data class LogEntry(
    val ts: Long = 0,
    val domain: String = "",
    val qtype: String = "",
    val status: String = "",
    val reason: String? = null,
    @SerialName("answer_ip") val answerIp: String? = null,
    @SerialName("client_id") val clientId: String? = null,
    @SerialName("client_ip") val clientIp: String? = null,
    val protocol: String? = null,
    @SerialName("latency_ms") val latencyMs: Double = 0.0,
) {
    val isBlocked: Boolean get() = status == "BLOCKED" || status == "REBIND"
}

@Serializable
data class LogPage(
    val items: List<LogEntry> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Immutable
@Serializable
data class NameCount(val name: String = "", val count: Long = 0)

@Immutable
@Serializable
data class TimelinePoint(val ts: Long = 0, val total: Long = 0, val blocked: Long = 0)

@Immutable
@Serializable
data class ClientIp(
    val ip: String = "",
    val count: Long = 0,
    val isp: String? = null,
    val location: String? = null,
    val country: String? = null,
)

@Immutable
@Serializable
data class Gafam(
    val google: Long = 0,
    val meta: Long = 0,
    val amazon: Long = 0,
    val apple: Long = 0,
    val microsoft: Long = 0,
    val others: Long = 0,
)

@Immutable
@Serializable
data class Destination(
    val code: String = "",
    val name: String = "",
    val count: Long = 0,
    @SerialName("top_domains") val topDomains: List<String> = emptyList(),
)

@Immutable
@Serializable
data class Analytics(
    @SerialName("available_devices") val availableDevices: List<String> = emptyList(),
    @SerialName("total_queries") val totalQueries: Long = 0,
    @SerialName("blocked_queries") val blockedQueries: Long = 0,
    val timeline: List<TimelinePoint> = emptyList(),
    @SerialName("resolved_domains") val resolvedDomains: List<NameCount> = emptyList(),
    @SerialName("blocked_domains") val blockedDomains: List<NameCount> = emptyList(),
    @SerialName("block_reasons") val blockReasons: List<NameCount> = emptyList(),
    val devices: List<NameCount> = emptyList(),
    @SerialName("root_domains") val rootDomains: List<NameCount> = emptyList(),
    @SerialName("client_ips") val clientIps: List<ClientIp> = emptyList(),
    val gafam: Gafam = Gafam(),
    @SerialName("encrypted_queries") val encryptedQueries: Long = 0,
    @SerialName("cached_queries") val cachedQueries: Long = 0,
    @SerialName("dnssec_queries") val dnssecQueries: Long = 0,
    val destinations: List<Destination> = emptyList(),
    val range: String? = null,
)
