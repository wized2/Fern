package com.endroid.fern.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Icon
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.automirrored.filled.TrendingFlat
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.endroid.fern.monitor.ChartMath
import com.endroid.fern.monitor.TrendDirection
import java.util.Locale

internal enum class HomeMetric(val label: String) { Cpu("CPU"), Ram("RAM"), Net("Net"), Battery("Battery") }

/**
 * The Home "Live trends" card: one large, scrubbable chart with a metric switcher and a min / average / peak strip.
 * It uses the same surface, shape and type scale as the gauges so it reads as part of the dashboard.
 */
@Composable
internal fun HomeTrendsCard(
    cpuH: List<Float>,
    ramH: List<Float>,
    netH: List<Float>,
    batH: List<Float>,
    netLabel: String,
    refreshMs: Int,
    cpuEstimated: Boolean,
    netName: String? = null,
    onOpenDetails: (HomeMetric) -> Unit = {},
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val cs = MaterialTheme.colorScheme
    var selected by rememberSaveable { mutableStateOf(HomeMetric.Cpu) }
    var scrubFrac by remember { mutableStateOf<Float?>(null) }

    val values = when (selected) {
        HomeMetric.Cpu -> cpuH
        HomeMetric.Ram -> ramH
        HomeMetric.Net -> netH
        HomeMetric.Battery -> batH
    }
    val accent by animateColorAsState(
        when (selected) {
            HomeMetric.Cpu -> cs.primary
            HomeMetric.Ram -> cs.primary
            HomeMetric.Net -> cs.primary
            HomeMetric.Battery -> cs.primary
        },
        animationSpec = tween(350),
        label = "trendAccent"
    )
    val isPercent = selected != HomeMetric.Net
    val peak = values.maxOrNull() ?: 0f
    val axisMax = when (selected) {
        HomeMetric.Battery -> 100f
        HomeMetric.Net -> ChartMath.niceCeil(peak * 1.15f)
        else -> ChartMath.percentCeil(peak)
    }
    val n = values.size
    val idx = scrubFrac?.takeIf { n > 0 }?.let { ChartMath.indexAt(it, 1f, n) }
    val shown = if (idx != null) values.getOrNull(idx) else values.lastOrNull()
    val ageSec = if (idx != null) (n - 1 - idx).toLong() * refreshMs / 1000L else 0L
    val stats = remember(values) { ChartMath.summarize(values) }
    val direction = remember(values, isPercent) {
        ChartMath.direction(values, ChartMath.steadyBand(isPercent, peak))
    }

    fun fmt(v: Float?): String = when {
        v == null -> "–"
        selected == HomeMetric.Net -> ChartMath.formatRate(v)
        else -> String.format(Locale.US, "%.0f%%", v)
    }

    val subtitle = when {
        idx != null -> ChartMath.ageLabel(ageSec)
        selected == HomeMetric.Cpu -> if (cpuEstimated) "Clock speed, not load (enable Shizuku for load)" else "Processor load"
        selected == HomeMetric.Ram -> "Memory in use"
        selected == HomeMetric.Net -> if (netName != null) "$netLabel · $netName" else netLabel
        else -> "Charge level"
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = cs.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = false) {
                contentDescription = "Live trends. ${selected.label} ${fmt(shown)}, ${ChartMath.windowLabel(ChartMath.windowSeconds(n, refreshMs))}"
            }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Live trends",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = cs.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    ChartMath.windowLabel(ChartMath.windowSeconds(n, refreshMs)),
                    style = MaterialTheme.typography.labelMedium,
                    color = cs.onSurfaceVariant
                )
            }

            MetricPills(selected = selected, onSelect = { selected = it; scrubFrac = null })

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .offset(x = (-6).dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onOpenDetails(selected) }
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .semantics { contentDescription = "${selected.label} details" }
                ) {
                    Text(
                        fmt(shown),
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface,
                        maxLines = 1
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = cs.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (idx == null && n >= 6) DirectionChip(direction)
                DetailChevron()
            }

            TrendChart(
                values = values,
                axisMax = axisMax,
                accent = accent,
                scrubFrac = scrubFrac,
                onScrub = { scrubFrac = it },
                axisTop = if (selected == HomeMetric.Net) ChartMath.formatRate(axisMax) else String.format(Locale.US, "%.0f%%", axisMax),
                axisBottom = if (selected == HomeMetric.Net) "0" else "0%",
                empty = n < 2,
                height = if (compact) 108.dp else 150.dp
            )

            if (stats != null && !compact) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(cs.surfaceContainer)
                        .padding(vertical = 10.dp),
                ) {
                    StatCell("Low", fmt(stats.min), Modifier.weight(1f))
                    StatCell("Average", fmt(stats.avg), Modifier.weight(1f))
                    StatCell("Peak", fmt(stats.max), Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun MetricPills(selected: HomeMetric, onSelect: (HomeMetric) -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(cs.surfaceContainer)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        HomeMetric.values().forEach { m ->
            val on = m == selected
            val bg by animateColorAsState(
                if (on) cs.primaryContainer else Color.Transparent,
                animationSpec = tween(220),
                label = "pillBg"
            )
            val fg by animateColorAsState(
                if (on) cs.onPrimaryContainer else cs.onSurfaceVariant,
                animationSpec = tween(220),
                label = "pillFg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(bg)
                    .selectable(selected = on, role = Role.Tab, onClick = { onSelect(m) })
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    m.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                    color = fg,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DirectionChip(direction: TrendDirection) {
    val cs = MaterialTheme.colorScheme
    val (text, icon) = when (direction) {
        TrendDirection.Rising -> "Rising" to Icons.AutoMirrored.Filled.TrendingUp
        TrendDirection.Falling -> "Falling" to Icons.AutoMirrored.Filled.TrendingDown
        TrendDirection.Steady -> "Steady" to Icons.AutoMirrored.Filled.TrendingFlat
    }
    val tint = if (direction == TrendDirection.Steady) cs.onSurfaceVariant else cs.primary
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(tint.copy(alpha = 0.14f))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            Text(text, style = MaterialTheme.typography.labelLarge, color = tint, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun StatCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.size(2.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun TrendChart(
    values: List<Float>,
    axisMax: Float,
    accent: Color,
    scrubFrac: Float?,
    onScrub: (Float?) -> Unit,
    axisTop: String,
    axisBottom: String,
    empty: Boolean,
    height: androidx.compose.ui.unit.Dp,
) {
    val cs = MaterialTheme.colorScheme
    val surface = cs.surface
    val labelColor = cs.onSurfaceVariant.copy(alpha = 0.75f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.verticalGradient(listOf(accent.copy(alpha = 0.08f), cs.surfaceContainer.copy(alpha = 0.6f)))
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectTapGestures(onPress = { off ->
                        onScrub((off.x / size.width).coerceIn(0f, 1f))
                        tryAwaitRelease()
                        onScrub(null)
                    })
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragStart = { off -> onScrub((off.x / size.width).coerceIn(0f, 1f)) },
                        onDragEnd = { onScrub(null) },
                        onDragCancel = { onScrub(null) },
                        onHorizontalDrag = { change, _ ->
                            onScrub((change.position.x / size.width).coerceIn(0f, 1f))
                            change.consume()
                        }
                    )
                }
        ) {
            val w = size.width
            val h = size.height
            val padTop = 22.dp.toPx()
            val padBottom = 14.dp.toPx()
            val plotH = (h - padTop - padBottom).coerceAtLeast(1f)

            // Three dashed guides: top, middle and baseline of the plot.
            val dash = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 7.dp.toPx()))
            for (g in 0..2) {
                val gy = padTop + plotH * g / 2f
                drawLine(
                    accent.copy(alpha = if (g == 2) 0.22f else 0.12f),
                    Offset(0f, gy), Offset(w, gy),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = dash
                )
            }
            val n = values.size
            if (n < 2) return@Canvas

            val step = w / (n - 1)
            val top = padTop
            val bottom = padTop + plotH
            val max = axisMax.coerceAtLeast(0.001f)
            val pts = List(n) { i ->
                Offset(i * step, bottom - (values[i] / max).coerceIn(0f, 1f) * plotH)
            }

            fun curve(closed: Boolean): Path {
                val path = Path()
                path.moveTo(pts[0].x, pts[0].y)
                if (n == 2) {
                    path.lineTo(pts[1].x, pts[1].y)
                } else {
                    for (i in 0 until n - 1) {
                        val p0 = pts[if (i == 0) 0 else i - 1]
                        val p1 = pts[i]
                        val p2 = pts[i + 1]
                        val p3 = pts[if (i + 2 < n) i + 2 else i + 1]
                        // Catmull-Rom to cubic Bézier; control points are kept inside the plot so peaks never overshoot.
                        val c1y = (p1.y + (p2.y - p0.y) / 6f).coerceIn(top, bottom)
                        val c2y = (p2.y - (p3.y - p1.y) / 6f).coerceIn(top, bottom)
                        path.cubicTo(
                            p1.x + (p2.x - p0.x) / 6f, c1y,
                            p2.x - (p3.x - p1.x) / 6f, c2y,
                            p2.x, p2.y
                        )
                    }
                }
                if (closed) {
                    path.lineTo(pts.last().x, h)
                    path.lineTo(pts.first().x, h)
                    path.close()
                }
                return path
            }

            drawPath(
                curve(closed = true),
                brush = Brush.verticalGradient(
                    listOf(accent.copy(alpha = 0.34f), accent.copy(alpha = 0.05f), Color.Transparent),
                    startY = padTop,
                    endY = h
                )
            )
            val line = curve(closed = false)
            drawPath(
                line, color = accent.copy(alpha = 0.22f),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                line, color = accent,
                style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            val marker = if (scrubFrac != null) pts[ChartMath.indexAt(scrubFrac, 1f, n)] else pts.last()
            if (scrubFrac != null) {
                drawLine(
                    accent.copy(alpha = 0.45f),
                    Offset(marker.x, top - 8.dp.toPx()), Offset(marker.x, h),
                    strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round
                )
            }
            drawCircle(accent.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = marker)
            drawCircle(surface, radius = 5.dp.toPx(), center = marker)
            drawCircle(accent, radius = 3.4.dp.toPx(), center = marker)
        }

        Text(
            axisTop,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 4.dp)
        )
        Text(
            axisBottom,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 2.dp)
        )
        if (empty) {
            Text(
                "Collecting data…",
                style = MaterialTheme.typography.bodySmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}
