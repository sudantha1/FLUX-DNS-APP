package com.sudantha.fluxdns.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import coil3.compose.AsyncImage
import com.sudantha.fluxdns.ui.theme.Flux
import java.text.NumberFormat
import kotlin.math.abs

// ------------------------------------------------------------------ formatting

private val nf = NumberFormat.getIntegerInstance()
fun fmt(v: Long): String = nf.format(v)
fun compact(v: Long): String = when {
    v >= 1_000_000_000 -> String.format("%.1fB", v / 1e9)
    v >= 1_000_000 -> String.format("%.1fM", v / 1e6)
    v >= 10_000 -> String.format("%.1fK", v / 1e3)
    else -> fmt(v)
}

fun flagEmoji(code: String?): String {
    val c = code?.uppercase() ?: return ""
    if (c.length != 2 || !c.all { it in 'A'..'Z' }) return ""
    val first = Character.codePointAt(c, 0) - 0x41 + 0x1F1E6
    val second = Character.codePointAt(c, 1) - 0x41 + 0x1F1E6
    return String(Character.toChars(first)) + String(Character.toChars(second))
}

private val palette = listOf(Flux.Blue, Flux.Green, Flux.Red, Flux.Violet, Flux.Amber, Flux.Cyan, Flux.Pink, Flux.Indigo)
fun colorFor(s: String): Color {
    var h = 0
    for (ch in s) h = h * 31 + ch.code
    return palette[abs(h) % palette.size]
}

fun faviconDomain(dom: String): String {
    val d = dom.lowercase().trim().trimEnd('.')
    return when {
        listOf("doubleclick.net", "googlesyndication", "googleapis.com", "gstatic.com", "app-measurement.com").any { it in d } -> "google.com"
        "ytimg.com" in d || "googlevideo.com" in d -> "youtube.com"
        "fbcdn.net" in d || "fbsbx.com" in d -> "facebook.com"
        "cdninstagram.com" in d -> "instagram.com"
        "whatsapp.net" in d -> "whatsapp.com"
        "tiktokcdn.com" in d || "tiktokv.com" in d -> "tiktok.com"
        else -> d.split('.').takeLast(2).joinToString(".")
    }
}

// ------------------------------------------------------------------ modifiers

/** Springy press-scale feedback, done in the graphics layer so it never triggers relayout. */
fun Modifier.bounceClick(enabled: Boolean = true, onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.965f else 1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow), label = "press")
    val haptic = LocalHapticFeedback.current
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = src, indication = null, enabled = enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
}

// ------------------------------------------------------------------ containers

val CardShape = RoundedCornerShape(24.dp)

@Composable
fun FluxCard(
    modifier: Modifier = Modifier,
    padding: PaddingValues = PaddingValues(18.dp),
    highlight: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(CardShape)
            .background(Brush.verticalGradient(listOf(Flux.SurfaceHi, Flux.Surface)))
            .border(1.dp, if (highlight) Brush.linearGradient(listOf(Flux.Cyan.copy(.6f), Flux.Violet.copy(.6f))) else Brush.linearGradient(listOf(Flux.StrokeHi, Flux.Stroke)), CardShape)
            .padding(padding),
        content = content,
    )
}

@Composable
fun SectionHeader(title: String, subtitle: String? = null, modifier: Modifier = Modifier, trailing: @Composable (RowScope.() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Flux.Text)
            if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Flux.Muted, modifier = Modifier.padding(top = 2.dp))
        }
        if (trailing != null) Row(verticalAlignment = Alignment.CenterVertically, content = trailing)
    }
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color, size: Dp = 40.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(tint.copy(alpha = .14f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.52f)) }
}

// ------------------------------------------------------------------ buttons

@Composable
fun GradientButton(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val alpha by animateFloatAsState(if (enabled) 1f else .45f, label = "btnAlpha")
    Box(
        modifier
            .height(52.dp)
            .graphicsLayer { this.alpha = alpha }
            .clip(RoundedCornerShape(16.dp))
            .background(Flux.AccentH)
            .bounceClick(enabled && !loading, onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.5.dp)
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (icon != null) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
                Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            }
        }
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null, tint: Color = Flux.Cyan, onClick: () -> Unit) {
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(tint.copy(alpha = .12f))
            .border(1.dp, tint.copy(alpha = .25f), RoundedCornerShape(12.dp))
            .bounceClick(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)) }
        Text(text, color = tint, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, modifier: Modifier = Modifier, tint: Color = Flux.Text, bg: Color = Flux.SurfaceHi, size: Dp = 40.dp, onClick: () -> Unit) {
    Box(
        modifier.size(size).clip(CircleShape).background(bg).border(1.dp, Flux.Stroke, CircleShape).bounceClick(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}

// ------------------------------------------------------------------ selection

@Composable
fun SelectChip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val bg by animateColorAsState(if (selected) Flux.Cyan.copy(alpha = .16f) else Flux.SurfaceHi, tween(220), label = "chipBg")
    val border by animateColorAsState(if (selected) Flux.Cyan.copy(alpha = .7f) else Flux.Stroke, tween(220), label = "chipBorder")
    val fg by animateColorAsState(if (selected) Flux.Cyan else Flux.Muted, tween(220), label = "chipFg")
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .border(1.dp, border, RoundedCornerShape(50))
            .bounceClick(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
}

/** Segmented control with a sliding gradient indicator. */
@Composable
fun Segmented(options: List<String>, selected: Int, modifier: Modifier = Modifier, onSelect: (Int) -> Unit) {
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(46.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Flux.Surface)
            .border(1.dp, Flux.Stroke, RoundedCornerShape(16.dp))
            .padding(4.dp),
    ) {
        val w = maxWidth / options.size
        val x by animateDpAsState(w * selected, spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow), label = "seg")
        Box(
            Modifier.offset(x = x).width(w).fillMaxHeight().clip(RoundedCornerShape(12.dp))
                .background(Brush.horizontalGradient(listOf(Flux.Cyan.copy(.22f), Flux.Violet.copy(.22f))))
                .border(1.dp, Flux.Cyan.copy(.35f), RoundedCornerShape(12.dp)),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, label ->
                val c by animateColorAsState(if (i == selected) Flux.Text else Flux.Muted, label = "segText")
                Box(
                    Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).bounceClick { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) { Text(label, color = c, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1) }
            }
        }
    }
}

@Composable
fun ToggleRow(title: String, desc: String? = null, checked: Boolean, icon: ImageVector? = null, tint: Color = Flux.Cyan, onChange: (Boolean) -> Unit) {
    val haptic = LocalHapticFeedback.current
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onChange(!checked) }.padding(vertical = 10.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { IconBadge(icon, tint, 38.dp); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Text(title, color = Flux.Text, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
            if (desc != null) Text(desc, color = Flux.Muted, fontSize = 12.5.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp))
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); onChange(it) },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = tint,
                checkedBorderColor = tint,
                uncheckedThumbColor = Flux.Muted,
                uncheckedTrackColor = Flux.Bg,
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
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Done,
    onIme: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it, color = Flux.Dim) } },
        leadingIcon = leading?.let { { Icon(it, null, tint = Flux.Muted) } },
        trailingIcon = trailing,
        singleLine = singleLine,
        minLines = minLines,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction, autoCorrectEnabled = false),
        keyboardActions = KeyboardActions(onAny = { onIme?.invoke() }),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = Flux.Cyan,
            unfocusedBorderColor = Flux.Stroke,
            focusedContainerColor = Flux.Bg.copy(alpha = .55f),
            unfocusedContainerColor = Flux.Bg.copy(alpha = .55f),
            focusedLabelColor = Flux.Cyan,
            unfocusedLabelColor = Flux.Muted,
            cursorColor = Flux.Cyan,
            focusedTextColor = Flux.Text,
            unfocusedTextColor = Flux.Text,
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

// ------------------------------------------------------------------ data viz

/** Counts smoothly from the previous value to [value] (double precision, so big totals stay exact). */
@Composable
fun AnimatedNumber(value: Long, style: TextStyle, color: Color = Flux.Text, compactMode: Boolean = false, suffix: String = "") {
    val from = remember { mutableDoubleStateOf(0.0) }
    val anim = remember { Animatable(1f) }
    val target = remember { mutableDoubleStateOf(0.0) }
    LaunchedEffect(value) {
        val cur = from.doubleValue + (target.doubleValue - from.doubleValue) * anim.value
        from.doubleValue = cur
        target.doubleValue = value.toDouble()
        anim.snapTo(0f)
        anim.animateTo(1f, tween(750, easing = FastOutSlowInEasing))
    }
    val shown = (from.doubleValue + (target.doubleValue - from.doubleValue) * anim.value).toLong()
    Text((if (compactMode) compact(shown) else fmt(shown)) + suffix, style = style.copy(fontFeatureSettings = "tnum"), color = color, maxLines = 1)
}

@Composable
fun ProgressRing(fraction: Float, color: Color, modifier: Modifier = Modifier, stroke: Dp = 8.dp, track: Color = Flux.Stroke, content: @Composable () -> Unit = {}) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(900, easing = FastOutSlowInEasing), label = "ring")
    Box(
        modifier.drawBehind {
            val s = stroke.toPx()
            val d = size.minDimension - s
            val tl = Offset((size.width - d) / 2, (size.height - d) / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            drawArc(
                Brush.sweepGradient(listOf(color.copy(alpha = .55f), color, color)), -90f, 360f * f, false, tl, Size(d, d),
                style = Stroke(s, cap = StrokeCap.Round),
            )
        },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
fun LinearBar(fraction: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val f by animateFloatAsState(fraction.coerceIn(0f, 1f), tween(800, easing = FastOutSlowInEasing), label = "bar")
    Box(
        modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(50)).background(Flux.Stroke).drawBehind {
            drawRoundRect(
                Brush.horizontalGradient(listOf(color.copy(alpha = .6f), color)),
                size = Size(size.width * f, size.height),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2),
            )
        },
    )
}

// ------------------------------------------------------------------ misc

@Composable
fun Favicon(domain: String, size: Dp = 36.dp, forced: Color? = null) {
    val host = remember(domain) { faviconDomain(domain) }
    val bg = forced ?: remember(host) { colorFor(host) }
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(bg.copy(alpha = .18f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(host.firstOrNull()?.uppercase() ?: "?", color = bg, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.42f).sp)
        AsyncImage(
            model = "https://www.google.com/s2/favicons?domain=$host&sz=64",
            contentDescription = null,
            modifier = Modifier.size(size * 0.58f),
        )
    }
}

@Composable
fun StatusTag(status: String) {
    val c = when (status) {
        "BLOCKED", "REBIND" -> Flux.Red
        "CACHED", "STALE" -> Flux.Blue
        "RESOLVED", "ALLOWED" -> Flux.Green
        "REWRITE", "CUSTOM" -> Flux.Violet
        "ERROR", "SERVFAIL" -> Flux.Amber
        else -> Flux.Muted
    }
    Text(
        status,
        color = c,
        fontSize = 10.5.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(c.copy(alpha = .14f)).padding(horizontal = 7.dp, vertical = 3.dp),
    )
}

@Composable
fun SmallBadge(text: String, color: Color = Flux.Muted) {
    Text(
        text, color = color, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Flux.Bg).border(1.dp, Flux.Stroke, RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp),
    )
}

@Composable
fun EmptyHint(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Flux.Dim, fontSize = 13.sp, modifier = modifier.fillMaxWidth().padding(vertical = 14.dp))
}

@Composable
fun PulseDot(color: Color, active: Boolean = true, size: Dp = 10.dp) {
    if (!active) {
        Box(Modifier.size(size).clip(CircleShape).background(color.copy(alpha = .5f)))
        return
    }
    val t = rememberInfiniteTransition(label = "pulse")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "pulseP")
    Box(Modifier.size(size * 2.2f), contentAlignment = Alignment.Center) {
        Box(
            Modifier.size(size * 2.2f).graphicsLayer { scaleX = 0.45f + p * 0.55f; scaleY = scaleX; alpha = 1f - p }
                .clip(CircleShape).background(color.copy(alpha = .45f)),
        )
        Box(Modifier.size(size).clip(CircleShape).background(color))
    }
}

/** Skeleton placeholder with a soft shimmer sweep. */
@Composable
fun Skeleton(modifier: Modifier = Modifier, height: Dp = 16.dp) {
    val t = rememberInfiniteTransition(label = "sk")
    val x by t.animateFloat(-1f, 2f, infiniteRepeatable(tween(1300, easing = LinearEasing)), label = "skx")
    Box(
        modifier.height(height).clip(RoundedCornerShape(8.dp)).drawBehind {
            drawRect(Flux.SurfaceHi)
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Flux.StrokeHi.copy(alpha = .55f), Color.Transparent),
                    startX = size.width * x - size.width * .5f, endX = size.width * x + size.width * .5f,
                ),
            )
        },
    )
}
