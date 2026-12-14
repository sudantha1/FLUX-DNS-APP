package com.sudantha.fluxdns.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Flux {
    val Bg = Color(0xFF060A14)
    val BgTop = Color(0xFF0B1224)
    val Surface = Color(0xFF0E1527)
    val SurfaceHi = Color(0xFF141D33)
    val Stroke = Color(0xFF1C2742)
    val StrokeHi = Color(0xFF2A3A5E)
    val Text = Color(0xFFE8EDF7)
    val Muted = Color(0xFF8B97B0)
    val Dim = Color(0xFF5B6680)

    val Cyan = Color(0xFF22D3EE)
    val Indigo = Color(0xFF6366F1)
    val Violet = Color(0xFFA855F7)
    val Blue = Color(0xFF3B82F6)
    val Green = Color(0xFF34D399)
    val Red = Color(0xFFF87171)
    val Amber = Color(0xFFFBBF24)
    val Teal = Color(0xFF2DD4BF)
    val Pink = Color(0xFFF472B6)

    val Accent = Brush.linearGradient(listOf(Cyan, Indigo, Violet))
    val AccentH = Brush.horizontalGradient(listOf(Cyan, Indigo, Violet))
    val Screen = Brush.verticalGradient(listOf(BgTop, Bg, Bg))
}

private val scheme = darkColorScheme(
    primary = Flux.Cyan,
    onPrimary = Color(0xFF00141A),
    secondary = Flux.Violet,
    tertiary = Flux.Indigo,
    background = Flux.Bg,
    onBackground = Flux.Text,
    surface = Flux.Surface,
    onSurface = Flux.Text,
    surfaceVariant = Flux.SurfaceHi,
    onSurfaceVariant = Flux.Muted,
    surfaceContainer = Flux.Surface,
    surfaceContainerHigh = Flux.SurfaceHi,
    surfaceContainerHighest = Flux.SurfaceHi,
    surfaceContainerLow = Flux.Surface,
    outline = Flux.StrokeHi,
    outlineVariant = Flux.Stroke,
    error = Flux.Red,
)

private val base = Typography()
private val typography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    bodySmall = base.bodySmall.copy(color = Flux.Muted),
)

val Mono = TextStyle(fontFeatureSettings = "tnum")

@Composable
fun FluxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
