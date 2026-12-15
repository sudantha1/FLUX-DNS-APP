package com.sudantha.fluxdns.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.sudantha.fluxdns.ui.theme.Flux
import com.sudantha.fluxdns.ui.theme.Mono
import java.text.NumberFormat
import java.util.Locale

// ------------------------------------------------------------------ formatting

private val nf = NumberFormat.getIntegerInstance()
fun fmt(v: Long): String = nf.format(v)
fun compact(v: Long): String = when {
    v >= 1_000_000_000 -> String.format(Locale.US, "%.1fB", v / 1e9)
    v >= 1_000_000 -> String.format(Locale.US, "%.1fM", v / 1e6)
    v >= 10_000 -> String.format(Locale.US, "%.1fK", v / 1e3)
    else -> fmt(v)
}

fun domainGlyph(dom: String): String {
    val clean = dom.lowercase().trim().trimEnd('.').removePrefix("www.")
    if (clean.isEmpty()) return "--"
    val parts = clean.split('.')
    val core = if (parts.size >= 2) parts[parts.size - 2] else parts[0]
    return core.take(2).uppercase()
}

fun faviconDomain(dom: String): String {
    val d = dom.lowercase().trim().trimEnd('.')
    return when {
        "doubleclick.net" in d || "googlesyndication" in d || "googleapis.com" in d ||
            "gstatic.com" in d || "app-measurement.com" in d || "googleadservices.com" in d ||
            "googleusercontent.com" in d || "gvt1.com" in d || "gvt2.com" in d -> "google.com"
        "ytimg.com" in d || "googlevideo.com" in d || "youtu.be" in d -> "youtube.com"
        "fbcdn.net" in d || "fbsbx.com" in d -> "facebook.com"
        "cdninstagram.com" in d -> "instagram.com"
        "whatsapp.net" in d -> "whatsapp.com"
        "vivoglobal.com" in d -> "vivo.com"
        "tiktokcdn.com" in d || "tiktokv.com" in d || "byteoversea.com" in d -> "tiktok.com"
        "icloud-content.com" in d || "apple-dns.net" in d || "mzstatic.com" in d -> "apple.com"
        "msedge.net" in d || "microsoftonline.com" in d || "live.com" in d || "office.net" in d -> "microsoft.com"
        "amazonaws.com" in d || "cloudfront.net" in d -> "amazon.com"
        "twimg.com" in d -> "x.com"
        "redd.it" in d || "redditstatic.com" in d -> "reddit.com"
        "discordapp.com" in d || "discordapp.net" in d -> "discord.com"
        "t.me" in d || "tdesktop.com" in d -> "telegram.org"
        else -> {
            val parts = d.split('.')
            if (parts.size >= 2) parts.takeLast(2).joinToString(".") else d
        }
    }
}

// ------------------------------------------------------------------ interaction

/** Crisp, understated tactile press scale in the GPU layer (no cartoon rubber bounce, zero relayout). */
fun Modifier.bounceClick(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessHigh),
        label = "press",
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = src, indication = null, enabled = enabled, onClick = onClick)
}

// ------------------------------------------------------------------ containers

val CardShape = RoundedCornerShape(14.dp)

@Composable
fun FluxCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(16.dp),
    highlight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Flux.Surface)
            .border(
                width = 1.dp,
                color = if (highlight) Flux.Accent.copy(alpha = 0.42f) else Flux.Stroke,
                shape = CardShape,
            )
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        color = Flux.Dim,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.9.sp,
        modifier = modifier,
    )
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    trailing: @Composable (RowScope.() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Flux.Text)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Flux.Muted,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        if (trailing != null) Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

// ------------------------------------------------------------------ buttons

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val bg = if (danger) Flux.Danger else Flux.AccentDeep
    Box(
        modifier
            .height(46.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .bounceClick(enabled && !loading, onClick)
            .padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) {
                    Icon(icon, null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
            }
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val fg = if (danger) Flux.Danger else Flux.Text
    val border = if (danger) Flux.Danger.copy(alpha = 0.35f) else Flux.StrokeHi
    val bg = if (danger) Flux.Danger.copy(alpha = 0.08f) else Flux.SurfaceHi
    Row(
        modifier
            .height(36.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(9.dp))
            .bounceClick(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, color = fg, fontWeight = FontWeight.Medium, fontSize = 12.5.sp, maxLines = 1)
    }
}

@Composable
fun RoundIconButton(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    tint: Color = Flux.Muted,
    size: Dp = 36.dp,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(size)
            .clip(RoundedCornerShape(9.dp))
            .background(Flux.Surface)
            .border(1.dp, Flux.Stroke, RoundedCornerShape(9.dp))
            .bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(17.dp)) }
}

// ------------------------------------------------------------------ selection

@Composable
fun SelectChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val bg = if (selected) Flux.Accent.copy(alpha = 0.14f) else Flux.Surface
    val border = if (selected) Flux.Accent.copy(alpha = 0.65f) else Flux.Stroke
    val fg = if (selected) Flux.Text else Flux.Muted
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(8.dp))
            .bounceClick(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = fg, fontSize = 12.5.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
    }
}

/** Architectural segmented control with sliding active tab (zero layout thrash via IntOffset). */
@Composable
fun Segmented(
    options: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Flux.Surface)
            .border(1.dp, Flux.Stroke, RoundedCornerShape(10.dp))
            .padding(3.dp),
    ) {
        val w = maxWidth / options.size
        val x by animateDpAsState(
            targetValue = w * selected,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
            label = "seg",
        )
        Box(
            Modifier
                .offset { IntOffset(x.roundToPx(), 0) }
                .width(w)
                .fillMaxHeight()
                .clip(RoundedCornerShape(7.dp))
                .background(Flux.SurfaceHi)
                .border(1.dp, Flux.StrokeHi, RoundedCornerShape(7.dp)),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, label ->
                val c by animateColorAsState(if (i == selected) Flux.Text else Flux.Muted, tween(160), label = "segText")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label,
                        color = c,
                        fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun ToggleRow(
    title: String,
    desc: String? = null,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Flux.Text, fontWeight = FontWeight.Medium, fontSize = 14.sp)
            if (desc != null) {
                Text(
                    desc,
                    color = Flux.Muted,
                    fontSize = 12.sp,
                    lineHeight = 16.5.sp,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Flux.AccentDeep,
                checkedBorderColor = Flux.AccentDeep,
                uncheckedThumbColor = Flux.Muted,
                uncheckedTrackColor = Flux.SurfaceHi,
                uncheckedBorderColor = Flux.StrokeHi,
            ),
        )
    }
}

// ------------------------------------------------------------------ inputs

@Composable
fun FluxField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leading: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
    password: Boolean = false,
    singleLine: Boolean = true,
    minLines: Int = 1,
    monospace: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onIme: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, fontSize = 12.sp) },
        placeholder = placeholder?.let { { Text(it, color = Flux.Dim, fontSize = 13.sp) } },
        leadingIcon = leading?.let { { Icon(it, null, tint = Flux.Muted, modifier = Modifier.size(18.dp)) } },
        trailingIcon = trailing,
        textStyle = if (monospace) Mono.copy(fontSize = 13.5.sp, color = Flux.Text) else TextStyle(fontSize = 14.sp, color = Flux.Text),
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onAny = { onIme?.invoke() }),
        shape = RoundedCornerShape(10.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Flux.Accent,
            unfocusedBorderColor = Flux.Stroke,
            focusedContainerColor = Flux.Bg,
            unfocusedContainerColor = Flux.Bg,
            focusedLabelColor = Flux.AccentSoft,
            unfocusedLabelColor = Flux.Muted,
            cursorColor = Flux.Accent,
            focusedTextColor = Flux.Text,
            unfocusedTextColor = Flux.Text,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

// ------------------------------------------------------------------ data viz & badges

@Composable
fun ProgressRing(
    fraction: Float,
    color: Color = Flux.Accent,
    modifier: Modifier = Modifier,
    stroke: Dp = 5.dp,
    track: Color = Flux.Stroke,
    content: @Composable () -> Unit = {},
) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(500, easing = FastOutSlowInEasing), label = "ring")
    Box(
        modifier.drawBehind {
            val s = stroke.toPx()
            val d = size.minDimension - s
            val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            if (f > 0.001f) {
                drawArc(color, -90f, 360f * f, false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
            }
        },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun LinearBar(
    fraction: Float,
    color: Color = Flux.Accent,
    modifier: Modifier = Modifier,
    height: Dp = 3.dp,
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Flux.Stroke)
            .drawBehind {
                if (clamped > 0f) {
                    drawRoundRect(
                        color = color,
                        size = Size(size.width * clamped, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
            },
    )
}

/**
 * Cached website logo icon inside a clean dark frame.
 * Falls back to a crisp 2-letter monochrome glyph while loading or when offline.
 */
@Composable
fun DomainMark(domain: String, size: Dp = 28.dp) {
    val context = LocalContext.current
    val host = remember(domain) { faviconDomain(domain) }
    val glyph = remember(host) { domainGlyph(host) }
    var loaded by remember(host) { mutableStateOf(false) }

    val req = remember(host) {
        ImageRequest.Builder(context)
            .data("https://www.google.com/s2/favicons?domain=$host&sz=64")
            .size(64, 64)
            .build()
    }

    Box(
        Modifier
            .size(size)
            .clip(RoundedCornerShape(8.dp))
            .background(Flux.SurfaceHi)
            .border(1.dp, Flux.Stroke, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded) {
            Text(
                text = glyph,
                color = Flux.Muted,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 10.sp,
                letterSpacing = 0.3.sp,
            )
        }
        if (host.isNotBlank()) {
            AsyncImage(
                model = req,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                onSuccess = { loaded = true },
                onError = { loaded = false },
                modifier = Modifier
                    .size(size * 0.68f)
                    .clip(RoundedCornerShape(4.dp)),
            )
        }
    }
}

/**
 * Cached country flag icon inside a clean rounded frame.
 * Falls back to the 2-letter ISO code when offline or unavailable.
 */
@Composable
fun CountryCodeBadge(code: String?) {
    val context = LocalContext.current
    val iso = code?.trim()?.uppercase()?.take(2)?.takeIf { it.length == 2 && it.all(Char::isLetter) }
    var loaded by remember(iso) { mutableStateOf(false) }

    val req = remember(iso) {
        iso?.let {
            ImageRequest.Builder(context)
                .data("https://flagcdn.com/w80/${it.lowercase()}.png")
                .size(80, 60)
                .build()
        }
    }

    Box(
        Modifier
            .width(30.dp)
            .height(21.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Flux.SurfaceHi)
            .border(1.dp, Flux.Stroke, RoundedCornerShape(5.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (!loaded || iso == null) {
            Text(
                iso ?: "--",
                color = Flux.Muted,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                fontSize = 9.5.sp,
            )
        }
        if (req != null) {
            AsyncImage(
                model = req,
                contentDescription = iso,
                contentScale = ContentScale.Crop,
                onSuccess = { loaded = true },
                onError = { loaded = false },
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
fun StatusTag(status: String) {
    val isBlocked = status == "BLOCKED" || status == "REBIND"
    val isAccent = status == "CACHED" || status == "STALE"
    val fg = when {
        isBlocked -> Flux.Danger
        isAccent -> Flux.AccentSoft
        else -> Flux.Muted
    }
    val bg = when {
        isBlocked -> Flux.Danger.copy(alpha = 0.12f)
        isAccent -> Flux.Accent.copy(alpha = 0.12f)
        else -> Flux.SurfaceHi
    }
    val border = when {
        isBlocked -> Flux.Danger.copy(alpha = 0.30f)
        isAccent -> Flux.Accent.copy(alpha = 0.30f)
        else -> Flux.Stroke
    }
    Text(
        text = status,
        color = fg,
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.4.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun SmallBadge(text: String, highlighted: Boolean = false) {
    Text(
        text = text,
        color = if (highlighted) Flux.AccentSoft else Flux.Muted,
        fontFamily = FontFamily.Monospace,
        fontSize = 10.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(if (highlighted) Flux.Accent.copy(alpha = 0.10f) else Flux.SurfaceHi)
            .border(1.dp, if (highlighted) Flux.Accent.copy(alpha = 0.28f) else Flux.Stroke, RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Flux.Dim, fontSize = 12.5.sp, modifier = modifier.fillMaxWidth().padding(vertical = 12.dp))
}

@Composable
fun StatusDot(active: Boolean, size: Dp = 7.dp) {
    val c = if (active) Flux.Accent else Flux.Dim
    Box(Modifier.size(size).clip(CircleShape).background(c))
}

@Composable
fun Skeleton(modifier: Modifier = Modifier, height: Dp = 14.dp) {
    val t = rememberInfiniteTransition(label = "sk")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "skx")
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .drawBehind {
                drawRect(Flux.SurfaceHi)
                drawRect(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, Flux.StrokeHi.copy(alpha = 0.45f), Color.Transparent),
                        startX = size.width * x - size.width * 0.5f,
                        endX = size.width * x + size.width * 0.5f,
                    ),
                )
            },
    )
}
