package com.sudantha.fluxdns.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.mutableStateOf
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sudantha.fluxdns.data.TimelinePoint
import com.sudantha.fluxdns.ui.theme.Flux
import com.sudantha.fluxdns.ui.theme.Motion
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Cached Canvas paths and gradients, interpolated polling updates and a fixed-height scrub header.
 */
@Composable
fun TimelineChart(
    points: List<TimelinePoint>,
    rangeKey: String,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
) {
    var scrubIndex by remember(points.size, rangeKey) { mutableIntStateOf(-1) }
    var frame by remember(rangeKey) { mutableStateOf(ChartFrame(points, points)) }
    val progress = remember(rangeKey) { Animatable(1f) }
    val reveal = remember(rangeKey) { Animatable(0f) }

    LaunchedEffect(rangeKey) { reveal.animateTo(1f, Motion.enter(Motion.Reveal)) }
    LaunchedEffect(points, rangeKey) {
        if (frame.to == points) return@LaunchedEffect
        val previous = frame.to
        if (previous.size != points.size || previous.firstOrNull()?.ts != points.firstOrNull()?.ts ||
            previous.lastOrNull()?.ts != points.lastOrNull()?.ts
        ) {
            frame = ChartFrame(points, points)
            progress.snapTo(1f)
        } else {
            val from = if (progress.value < 1f) {
                frame.from.indices.map { i ->
                    val a = frame.from[i]
                    val b = frame.to[i]
                    TimelinePoint(b.ts, mix(a.total.toFloat(), b.total.toFloat(), progress.value).roundToLong(),
                        mix(a.blocked.toFloat(), b.blocked.toFloat(), progress.value).roundToLong())
                }
            } else previous
            frame = ChartFrame(from, points)
            progress.snapTo(0f)
            progress.animateTo(1f, Motion.enter(Motion.Reveal))
        }
    }
    val fromMax = remember(frame.from) { maxOf(5L, frame.from.maxOfOrNull { it.total } ?: 0L).toFloat() }
    val toMax = remember(frame.to) { maxOf(5L, frame.to.maxOfOrNull { it.total } ?: 0L).toFloat() }

    val timeFormatter = remember(rangeKey) {
        SimpleDateFormat(
            if (rangeKey in setOf("30m", "6h", "24h")) "HH:mm" else "MMM d, HH:mm",
            Locale.getDefault(),
        )
    }
    val axisFormatter = remember(rangeKey) {
        SimpleDateFormat(
            if (rangeKey in setOf("30m", "6h", "24h")) "HH:mm" else "MMM d",
            Locale.getDefault(),
        )
    }

    // Reused Path & Brush objects — zero heap allocations inside Canvas onDraw
    val totalLinePath = remember { Path() }
    val totalAreaPath = remember { Path() }
    val blockedLinePath = remember { Path() }
    val blockedAreaPath = remember { Path() }
    val totalAreaBrush = remember {
        Brush.verticalGradient(listOf(Flux.Accent.copy(alpha = 0.24f), Flux.Accent.copy(alpha = 0.0f)))
    }
    val blockedAreaBrush = remember {
        Brush.verticalGradient(listOf(Flux.Danger.copy(alpha = 0.20f), Flux.Danger.copy(alpha = 0.0f)))
    }

    Column(modifier.fillMaxWidth()) {
        // Fixed-height scrub bar prevents vertical layout shift when touching the chart
        val activePoint = points.getOrNull(scrubIndex)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
                .height(26.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (activePoint != null) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Flux.SurfaceHi)
                        .border(1.dp, Flux.StrokeHi, RoundedCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        timeFormatter.format(Date(activePoint.ts)),
                        color = Flux.Muted,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "TOTAL ${fmt(activePoint.total)}",
                        color = Flux.Text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "BLK ${fmt(activePoint.blocked)}",
                        color = Flux.Danger,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Flux.Accent))
                    Text(" Total   ", color = Flux.Muted, fontSize = 11.5.sp)
                    Box(Modifier.size(7.dp).clip(CircleShape).background(Flux.Danger))
                    Text(" Blocked", color = Flux.Muted, fontSize = 11.5.sp)
                    Spacer(Modifier.weight(1f))
                    Text("Drag to inspect", color = Flux.Dim, fontSize = 11.sp)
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
                            scrubIndex = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.size - 1)
                            tryAwaitRelease()
                            scrubIndex = -1
                        },
                    )
                }
                .pointerInput(points.size) {
                    if (points.size < 2) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { offset ->
                            scrubIndex = ((offset.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.size - 1)
                        },
                        onDragEnd = { scrubIndex = -1 },
                        onDragCancel = { scrubIndex = -1 },
                        onHorizontalDrag = { change, _ ->
                            change.consume()
                            val idx = ((change.position.x / size.width.coerceAtLeast(1)) * (points.size - 1))
                                .roundToInt()
                                .coerceIn(0, points.size - 1)
                            if (idx != scrubIndex) scrubIndex = idx
                        },
                    )
                },
        ) {
            val w = size.width
            val h = size.height
            val top = 8.dp.toPx()
            for (i in 0..3) {
                val y = top + (h - top) * i / 3f
                drawLine(Flux.Stroke, Offset(0f, y), Offset(w, y), 1f)
            }
            if (frame.to.size < 2) return@Canvas
            val stepX = w / (frame.to.size - 1)
            val maxVal = mix(fromMax, toMax, progress.value)
            val opacity = reveal.value
            fun y(v: Float) = h - (v / maxVal) * (h - top)
            fun value(index: Int, sel: (TimelinePoint) -> Long): Float {
                val target = sel(frame.to[index]).toFloat()
                val start = frame.from.getOrNull(index)?.let(sel)?.toFloat() ?: target
                return mix(start, target, progress.value)
            }

            fun fillPaths(line: Path, area: Path, sel: (TimelinePoint) -> Long) {
                line.rewind()
                area.rewind()
                var px = 0f
                var py = y(value(0, sel))
                line.moveTo(px, py)
                for (i in 1 until frame.to.size) {
                    val x = i * stepX
                    val yy = y(value(i, sel))
                    val cx = (px + x) * 0.5f
                    line.cubicTo(cx, py, cx, yy, x, yy)
                    px = x
                    py = yy
                }
                area.addPath(line)
                area.lineTo(w, h)
                area.lineTo(0f, h)
                area.close()
            }

            fillPaths(totalLinePath, totalAreaPath) { it.total }
            fillPaths(blockedLinePath, blockedAreaPath) { it.blocked }

            drawPath(totalAreaPath, totalAreaBrush, alpha = opacity)
            drawPath(totalLinePath, Flux.Accent, alpha = opacity, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(blockedAreaPath, blockedAreaBrush, alpha = opacity)
            drawPath(blockedLinePath, Flux.Danger, alpha = opacity, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))

            if (scrubIndex in frame.to.indices) {
                val sx = scrubIndex * stepX
                val ty = y(value(scrubIndex) { it.total })
                val by = y(value(scrubIndex) { it.blocked })
                drawLine(Flux.StrokeHi, Offset(sx, 0f), Offset(sx, h), 1.dp.toPx())
                drawCircle(Flux.Bg, 5.dp.toPx(), Offset(sx, ty))
                drawCircle(Flux.Accent, 3.5.dp.toPx(), Offset(sx, ty))
                drawCircle(Flux.Bg, 4.5.dp.toPx(), Offset(sx, by))
                drawCircle(Flux.Danger, 3.dp.toPx(), Offset(sx, by))
            }
        }

        if (points.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf(points.first(), points[points.size / 2], points.last()).forEach {
                    Text(
                        axisFormatter.format(Date(it.ts)),
                        color = Flux.Dim,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                    )
                }
            }
        }
    }
}

private data class ChartFrame(val from: List<TimelinePoint>, val to: List<TimelinePoint>)

private fun mix(start: Float, end: Float, progress: Float): Float = start + (end - start) * progress

data class DonutSeg(val name: String, val value: Long, val color: Color)

@Composable
fun Donut(segs: List<DonutSeg>, modifier: Modifier = Modifier, size: Dp = 118.dp, center: @Composable () -> Unit = {}) {
    val total = segs.sumOf { it.value }.coerceAtLeast(1)
    val reveal by animateFloatAsState(if (segs.any { it.value > 0 }) 1f else 0f, Motion.enter(Motion.Reveal), label = "donutReveal")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val s = 14.dp.toPx()
            val d = this.size.minDimension - s
            val tl = Offset(s / 2, s / 2)
            drawArc(Flux.Stroke, 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            var start = -90f
            val nonZero = segs.filter { it.value > 0 }
            val gap = if (nonZero.size > 1) 2f else 0f
            nonZero.forEach { seg ->
                val ang = 360f * seg.value / total
                drawArc(
                    seg.color,
                    start + gap / 2f,
                    ((ang - gap).coerceAtLeast(0.5f)) * reveal,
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
fun Legend(color: Color, name: String, pctText: String, countText: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(color))
        Spacer(Modifier.width(8.dp))
        Text(name, color = Flux.Text, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
        Text(
            pctText,
            color = Flux.Text,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.width(8.dp))
        Text(
            countText,
            color = Flux.Dim,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp,
            modifier = Modifier.width(48.dp),
        )
    }
}
