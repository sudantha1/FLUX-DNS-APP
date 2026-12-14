package com.sudantha.fluxdns

import android.app.Application
import com.sudantha.fluxdns.data.FluxApi
import com.sudantha.fluxdns.data.Prefs

class FluxApp : Application() {
    lateinit var prefs: Prefs
        private set
    lateinit var api: FluxApi
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        api = FluxApi(prefs)
    }
}
