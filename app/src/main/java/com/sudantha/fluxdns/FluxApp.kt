package com.sudantha.fluxdns

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.request.crossfade
import com.sudantha.fluxdns.data.FluxApi
import com.sudantha.fluxdns.data.Prefs

class FluxApp : Application(), SingletonImageLoader.Factory {
    lateinit var prefs: Prefs
        private set
    lateinit var api: FluxApi
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        api = FluxApi(prefs)
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .crossfade(180)
            .build()
}
