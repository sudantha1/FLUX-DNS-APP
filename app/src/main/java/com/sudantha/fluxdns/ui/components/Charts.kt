package com.sudantha.fluxdns.ui.components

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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Zero-allocation, pre-cached Canvas area chart (Sapphire = Total, Muted Crimson = Blocked)
 * with 120fps touch scrubbing and fixed-height header slot (no layout shift when scrubbing).
 */
@Composable
fun TimelineChart(
    points: List<TimelinePoint>,
    rangeKey: String,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
) {
    var scrubIndex by remember(points.size, rangeKey) { mutableIntStateOf(-1) }
    val maxVal = remember(points) { maxOf(5L, points.maxOfOrNull { it.total } ?: 0L).toFloat() }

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
            if (points.size < 2) return@Canvas
            val stepX = w / (points.size - 1)
            fun y(v: Long) = h - (v / maxVal) * (h - top)

            fun fillPaths(line: Path, area: Path, sel: (TimelinePoint) -> Long) {
                line.rewind()
                area.rewind()
                var px = 0f
                var py = y(sel(points[0]))
                line.moveTo(px, py)
                for (i in 1 until points.size) {
                    val x = i * stepX
                    val yy = y(sel(points[i]))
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

            drawPath(totalAreaPath, totalAreaBrush)
            drawPath(totalLinePath, Flux.Accent, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            drawPath(blockedAreaPath, blockedAreaBrush)
            drawPath(blockedLinePath, Flux.Danger, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))

            if (scrubIndex in points.indices) {
                val sx = scrubIndex * stepX
                val ty = y(points[scrubIndex].total)
                val by = y(points[scrubIndex].blocked)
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

data class DonutSeg(val name: String, val value: Long, val color: Color)

@Composable
fun Donut(segs: List<DonutSeg>, modifier: Modifier = Modifier, size: Dp = 118.dp, center: @Composable () -> Unit = {}) {
    val total = segs.sumOf { it.value }.coerceAtLeast(1)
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
