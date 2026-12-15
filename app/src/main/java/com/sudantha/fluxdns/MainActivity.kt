package com.sudantha.fluxdns

import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.sudantha.fluxdns.ui.AppViewModel
import com.sudantha.fluxdns.ui.MainScreen
import com.sudantha.fluxdns.ui.theme.FluxTheme
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels()
    private val composeReady = AtomicBoolean(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { !composeReady.get() }
        splash.setOnExitAnimationListener { provider -> provider.remove() }
        super.onCreate(savedInstanceState)

        // Start authentication and dashboard preloading before the first Compose frame.
        vm.prepareForLaunch()

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        unlockHighRefreshRate()

        setContent {
            FluxTheme {
                MainScreen(vm = vm, onFirstLayout = {
                    if (composeReady.compareAndSet(false, true)) window.decorView.postInvalidate()
                })
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.onForeground(true)
    }

    override fun onStop() {
        vm.onForeground(false)
        super.onStop()
    }

    /** Unlocks 90Hz / 120Hz / 144Hz rendering on high-refresh-rate displays. */
    @Suppress("DEPRECATION")
    private fun unlockHighRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        runCatching {
            val disp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) display else windowManager.defaultDisplay
            val current = disp?.mode ?: return
            val best = disp.supportedModes
                .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: return
            if (best.modeId != current.modeId) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = best.modeId
                }
            }
        }
    }
}
