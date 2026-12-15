package com.sudantha.fluxdns.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Midnight navy surfaces, readable slate typography and a single electric-blue accent. */
object Flux {
    val Bg = Color(0xFF080D18)
    val BgBar = Color(0xFF0B1220)
    val BgGlow = Color(0xFF0E1B32)
    val Surface = Color(0xFF111B2B)
    val SurfaceHi = Color(0xFF19263A)
    val SurfaceRaised = Color(0xFF20324D)
    val Nav = Color(0xFF111E32)
    val Stroke = Color(0xFF23324A)
    val StrokeHi = Color(0xFF344B6B)

    val Text = Color(0xFFF2F6FF)
    val Muted = Color(0xFF9AABC4)
    val Dim = Color(0xFF8295B3)

    val Accent = Color(0xFF4C8DFF)
    val AccentDeep = Color(0xFF2563EB)
    val AccentButton = Color(0xFF2F70EB)
    val AccentSoft = Color(0xFF8AB8FF)
    val Danger = Color(0xFFFF7383)
    val DangerDeep = Color(0xFFBD354D)

    val backgroundBrush = Brush.verticalGradient(listOf(BgGlow, Bg, Bg), 0f, 920f)
    val cardBrush = Brush.verticalGradient(listOf(SurfaceHi.copy(alpha = 0.72f), Surface))
    val heroBrush = Brush.linearGradient(listOf(Color(0xFF18345C), Surface, Surface))
    val buttonBrush = Brush.horizontalGradient(listOf(AccentDeep, AccentButton))
    val navBrush = Brush.horizontalGradient(listOf(Stroke, Accent.copy(alpha = 0.60f), Stroke))
}

private val scheme = darkColorScheme(
    primary = Flux.Accent,
    onPrimary = Color.White,
    primaryContainer = Flux.SurfaceRaised,
    onPrimaryContainer = Flux.AccentSoft,
    secondary = Flux.AccentSoft,
    onSecondary = Color(0xFF071122),
    tertiary = Flux.Accent,
    background = Flux.Bg,
    onBackground = Flux.Text,
    surface = Flux.Surface,
    onSurface = Flux.Text,
    surfaceVariant = Flux.SurfaceHi,
    onSurfaceVariant = Flux.Muted,
    surfaceContainer = Flux.Surface,
    surfaceContainerHigh = Flux.SurfaceHi,
    surfaceContainerHighest = Flux.SurfaceRaised,
    surfaceContainerLow = Flux.BgBar,
    outline = Flux.StrokeHi,
    outlineVariant = Flux.Stroke,
    error = Flux.Danger,
)

private val base = Typography()
private val typography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.7).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.5).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp),
    bodyLarge = base.bodyLarge.copy(color = Flux.Text),
    bodyMedium = base.bodyMedium.copy(fontSize = 13.5.sp, color = Flux.Text),
    bodySmall = base.bodySmall.copy(fontSize = 12.sp, color = Flux.Muted),
)

val Mono = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum",
)

@Composable
fun FluxTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = scheme, typography = typography, content = content)
}
