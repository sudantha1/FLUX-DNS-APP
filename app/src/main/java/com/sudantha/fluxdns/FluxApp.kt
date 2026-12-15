package com.sudantha.fluxdns

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.sudantha.fluxdns.data.DashboardCache
import com.sudantha.fluxdns.data.FluxApi
import com.sudantha.fluxdns.data.Prefs
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class FluxApp : Application(), SingletonImageLoader.Factory {
    lateinit var prefs: Prefs
        private set
    lateinit var api: FluxApi
        private set
    lateinit var dashboardCache: DashboardCache
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        api = FluxApi(prefs)
        dashboardCache = DashboardCache(cacheDir)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val iconHttp = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(6, TimeUnit.SECONDS)
            .build()
        return ImageLoader.Builder(context)
            .components {
                add(OkHttpNetworkFetcherFactory(callFactory = { iconHttp }))
            }
            .memoryCache {
                MemoryCache.Builder()
                    .maxSizePercent(context, 0.15)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(cacheDir.resolve("flux_icons"))
                    .maxSizeBytes(32L * 1024L * 1024L)
                    .build()
            }
            .crossfade(false)
            .build()
    }
}
