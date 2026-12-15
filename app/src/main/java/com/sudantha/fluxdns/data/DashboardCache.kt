package com.sudantha.fluxdns.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

/** Last dashboard data for instant reopen; intentionally excludes configuration and credentials. */
@Serializable
data class DashboardSnapshot(
    val endpoint: String,
    val setup: SetupInfo? = null,
    val live: LiveStatus? = null,
    val analytics: Analytics? = null,
    val range: String = "24h",
    val device: String = "",
)

class DashboardCache(directory: File) {
    private val file = File(directory, "dashboard_snapshot.json")
    private val temporary = File(directory, "dashboard_snapshot.tmp")
    private val mutex = Mutex()
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }

    suspend fun read(endpoint: String): DashboardSnapshot? = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (endpoint.isBlank() || !file.isFile) return@withLock null
            runCatching {
                json.decodeFromString(DashboardSnapshot.serializer(), file.readText())
                    .takeIf { it.endpoint == endpoint }
            }.getOrNull()
        }
    }

    suspend fun write(snapshot: DashboardSnapshot): Unit = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (snapshot.endpoint.isBlank()) return@withLock
            runCatching {
                file.parentFile?.mkdirs()
                temporary.writeText(json.encodeToString(DashboardSnapshot.serializer(), snapshot))
                if (!temporary.renameTo(file)) {
                    temporary.copyTo(file, overwrite = true)
                    temporary.delete()
                }
            }
            Unit
        }
    }

    suspend fun clear(): Unit = withContext(Dispatchers.IO) {
        mutex.withLock {
            file.delete()
            temporary.delete()
            Unit
        }
    }
}
