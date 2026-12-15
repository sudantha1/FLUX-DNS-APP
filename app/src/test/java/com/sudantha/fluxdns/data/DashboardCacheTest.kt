package com.sudantha.fluxdns.data

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class DashboardCacheTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun restoresOnlyTheMatchingDashboard() = runBlocking {
        val cache = DashboardCache(temporary.root)
        val snapshot = DashboardSnapshot(
            endpoint = "https://dns.example.test",
            setup = SetupInfo(dotHostname = "dns.example.test"),
            live = LiveStatus(stats = ServerStats(heapMb = 42.5)),
            analytics = Analytics(totalQueries = 120, blockedQueries = 15),
            range = "24h",
        )

        cache.write(snapshot)

        assertEquals(snapshot, cache.read(snapshot.endpoint))
        assertNull(cache.read("https://other.example.test"))
    }

    @Test fun clearRemovesStoredData() = runBlocking {
        val cache = DashboardCache(temporary.root)
        val snapshot = DashboardSnapshot(endpoint = "https://dns.example.test", analytics = Analytics(totalQueries = 1))
        cache.write(snapshot)
        cache.clear()

        assertNull(cache.read(snapshot.endpoint))
    }

    @Test fun corruptCacheIsIgnored() = runBlocking {
        File(temporary.root, "dashboard_snapshot.json").writeText("not valid json")

        assertNull(DashboardCache(temporary.root).read("https://dns.example.test"))
    }
}
