package com.sudantha.fluxdns.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/** Shared motion tokens keep interactive feedback and navigation consistent. */
object Motion {
    const val Quick = 140
    const val Standard = 240
    const val Page = 300
    const val Reveal = 420
    const val LaunchMinimum = 620
    const val LaunchDataWait = 1100
    const val LaunchFade = 220

    val Enter = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val Exit = CubicBezierEasing(0.4f, 0f, 1f, 1f)

    fun <T> selection() = spring<T>(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
    fun <T> press() = spring<T>(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 700f)
    fun <T> enter(duration: Int = Standard) = tween<T>(duration, easing = Enter)
    fun <T> exit(duration: Int = Quick) = tween<T>(duration, easing = Exit)
}
