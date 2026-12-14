package com.sudantha.fluxdns.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Strict 3-color enterprise dark palette:
 * 1. Matte Carbon surfaces (#090A0D / #111318 / #171A21)
 * 2. Alabaster White & Neutral Slate typography (#F3F5F8 / #8C94A4 / #565E6D)
 * 3. Signature Sapphire Blue accent (#3B82F6 / #2563EB), with restrained Crimson (#E05263) strictly for blocked/destructive states.
 */
object Flux {
    // 1. Carbon surfaces
    val Bg = Color(0xFF090A0D)
    val BgBar = Color(0xFF0C0E13)
    val Surface = Color(0xFF111318)
    val SurfaceHi = Color(0xFF171A21)
    val Stroke = Color(0xFF1E222B)
    val StrokeHi = Color(0xFF2B303D)

    // 2. Monochrome typography
    val Text = Color(0xFFF3F5F8)
    val Muted = Color(0xFF8C94A4)
    val Dim = Color(0xFF565E6D)

    // 3. Single primary accent + restrained blocked semantic
    val Accent = Color(0xFF3B82F6)
    val AccentDeep = Color(0xFF2563EB)
    val AccentSoft = Color(0xFF60A5FA)
    val Danger = Color(0xFFE05263)
}

private val scheme = darkColorScheme(
    primary = Flux.Accent,
    onPrimary = Color.White,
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
    surfaceContainerHighest = Flux.SurfaceHi,
    surfaceContainerLow = Flux.Surface,
    outline = Flux.StrokeHi,
    outlineVariant = Flux.Stroke,
    error = Flux.Danger,
)

private val base = Typography()
private val typography = Typography(
    displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.6).sp),
    headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.4).sp),
    headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp),
    titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp),
    labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Medium),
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
