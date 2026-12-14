package com.sudantha.fluxdns.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.data.TimelinePoint
import com.sudantha.fluxdns.ui.theme.Flux
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Interactive smooth area chart (Total vs Blocked) with range-change reveal sweep
 * and 120fps touch scrubbing.
 */
@Composable
fun TimelineChart(
    points: List<TimelinePoint>,
    rangeKey: String,
    modifier: Modifier = Modifier,
    height: Dp = 176.dp,
) {
    val reveal = remember { Animatable(0f) }
    var scrubIndex by remember(points.size, rangeKey) { mutableIntStateOf(-1) }
    val haptic = LocalHapticFeedback.current

    LaunchedEffect(rangeKey) {
        reveal.snapTo(0f)
        reveal.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
    }

    val maxVal = remember(points) { maxOf(5L, points.maxOfOrNull { it.total } ?: 0L).toFloat() }
    val timeFormatter = remember(rangeKey) {
        SimpleDateFormat(
            if (rangeKey in setOf("30m", "6h", "24h")) "h:mm a" else "MMM d, h:mm a",
            Locale.getDefault(),
        )
    }
    val axisFormatter = remember(rangeKey) {
        SimpleDateFormat(
            if (rangeKey in setOf("30m", "6h", "24h")) "h:mm a" else "MMM d",
            Locale.getDefault(),
        )
    }

    Column(modifier.fillMaxWidth()) {
        val activePoint = points.getOrNull(scrubIndex)
        AnimatedVisibility(
            visible = activePoint != null,
            enter = fadeIn(tween(140)),
            exit = fadeOut(tween(140)),
        ) {
            if (activePoint != null) {
                Row(
                    modifier = Modifier
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Flux.Bg)
                        .border(1.dp, Flux.Cyan.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        timeFormatter.format(Date(activePoint.ts)),
                        color = Flux.Muted,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Flux.Cyan))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        fmt(activePoint.total),
                        color = Flux.Text,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Flux.Red))
                    Spacer(Modifier.width(5.dp))
                    Text(
                        fmt(activePoint.blocked),
                        color = Flux.Red,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Canvas(
            Modifier
                .fillMaxWidth()
                .height(height)
                .pointerInput(points.size) {
                    if (points.size < 2) return@pointerInput
                    detectTapGestures(
                        onPress = { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.size - 1)
                            scrubIndex = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            tryAwaitRelease()
                            scrubIndex = -1
                        },
                    )
                }
                .pointerInput(points.size) {
                    if (points.size < 2) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            val idx = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.size - 1)
                            scrubIndex = idx
                        },
                        onDragEnd = { scrubIndex = -1 },
                        onDragCancel = { scrubIndex = -1 },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.size - 1)
                            if (idx != scrubIndex) {
                                scrubIndex = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                    )
                },
        ) {
            val w = size.width
            val h = size.height
            val top = 12.dp.toPx()
            val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 10f))
            for (i in 0..3) {
                val y = top + (h - top) * i / 3f
                drawLine(Flux.Stroke, Offset(0f, y), Offset(w, y), 1f, pathEffect = dash)
            }
            if (points.size < 2) return@Canvas
            val stepX = w / (points.size - 1)
            fun y(v: Long) = h - (v / maxVal) * (h - top)
            fun build(sel: (TimelinePoint) -> Long): Pair<Path, Path> {
                val line = Path()
                var px = 0f
                var py = y(sel(points[0]))
                line.moveTo(px, py)
                for (i in 1 until points.size) {
                    val x = i * stepX
                    val yy = y(sel(points[i]))
                    val cx = (px + x) / 2f
                    line.cubicTo(cx, py, cx, yy, x, yy)
                    px = x
                    py = yy
                }
                val area = Path().apply {
                    addPath(line)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                return line to area
            }
            val (tLine, tArea) = build { it.total }
            val (bLine, bArea) = build { it.blocked }
            clipRect(right = w * reveal.value) {
                drawPath(tArea, Brush.verticalGradient(listOf(Flux.Cyan.copy(alpha = .36f), Flux.Indigo.copy(alpha = .02f))))
                drawPath(tLine, Brush.horizontalGradient(listOf(Flux.Cyan, Flux.Indigo)), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                drawPath(bArea, Brush.verticalGradient(listOf(Flux.Red.copy(alpha = .40f), Flux.Red.copy(alpha = .02f))))
                drawPath(bLine, Flux.Red, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }

            if (scrubIndex in points.indices) {
                val sx = scrubIndex * stepX
                val ty = y(points[scrubIndex].total)
                val by = y(points[scrubIndex].blocked)
                drawLine(Flux.Cyan.copy(alpha = .55f), Offset(sx, 0f), Offset(sx, h), 1.5.dp.toPx())
                drawCircle(Flux.Cyan.copy(alpha = .30f), 9.dp.toPx(), Offset(sx, ty))
                drawCircle(Color.White, 4.dp.toPx(), Offset(sx, ty))
                drawCircle(Flux.Red.copy(alpha = .35f), 8.dp.toPx(), Offset(sx, by))
                drawCircle(Flux.Red, 3.5.dp.toPx(), Offset(sx, by))
            } else {
                val lastX = (w * reveal.value).coerceAtMost(w)
                val idx = ((lastX / stepX).toInt()).coerceIn(0, points.size - 1)
                val hy = y(points[idx].total)
                drawCircle(Flux.Cyan.copy(alpha = .25f), 9.dp.toPx(), Offset(idx * stepX, hy))
                drawCircle(Color.White, 3.5.dp.toPx(), Offset(idx * stepX, hy))
            }
        }

        if (points.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(points.first(), points[points.size / 2], points.last()).forEach {
                    Text(axisFormatter.format(Date(it.ts)), color = Flux.Dim, fontSize = 11.sp)
                }
            }
        }
    }
}

data class DonutSeg(val name: String, val value: Long, val color: Color)

@Composable
fun Donut(segs: List<DonutSeg>, modifier: Modifier = Modifier, size: Dp = 132.dp, center: @Composable () -> Unit = {}) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) { sweep.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val total = segs.sumOf { it.value }.coerceAtLeast(1)
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val s = 18.dp.toPx()
            val d = this.size.minDimension - s
            val tl = Offset(s / 2, s / 2)
            drawArc(Flux.Stroke, 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            var start = -90f
            val gap = if (segs.count { it.value > 0 } > 1) 2.5f else 0f
            segs.filter { it.value > 0 }.forEach { seg ->
                val ang = 360f * seg.value / total * sweep.value
                drawArc(
                    seg.color,
                    start + gap / 2,
                    (ang - gap).coerceAtLeast(0.5f),
                    false,
                    tl,
                    Size(d, d),
                    style = Stroke(s, cap = StrokeCap.Butt),
                )
                start += ang
            }
        }
        center()
    }
}

@Composable
fun Legend(color: Color, name: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
        Box(Modifier.size(9.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(name, color = Flux.Text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.width(6.dp))
        Text(value, color = Flux.Muted, fontSize = 12.sp)
    }
}
