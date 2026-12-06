package com.endroid.fern.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun LeafMark(modifier: Modifier = Modifier) {
    val leaf = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.08f)
            cubicTo(w * 0.15f, h * 0.35f, w * 0.1f, h * 0.6f, w * 0.5f, h * 0.92f)
            cubicTo(w * 0.9f, h * 0.6f, w * 0.85f, h * 0.35f, w * 0.5f, h * 0.08f)
            close()
        }
        drawPath(path, color = leaf)
        drawLine(
            Color.White.copy(alpha = 0.4f),
            Offset(w * 0.5f, h * 0.2f),
            Offset(w * 0.5f, h * 0.85f),
            strokeWidth = w * 0.055f,
            cap = StrokeCap.Round
        )
        drawLine(
            Color.White.copy(alpha = 0.25f),
            Offset(w * 0.5f, h * 0.38f),
            Offset(w * 0.32f, h * 0.5f),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round
        )
        drawLine(
            Color.White.copy(alpha = 0.25f),
            Offset(w * 0.5f, h * 0.38f),
            Offset(w * 0.68f, h * 0.5f),
            strokeWidth = w * 0.035f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
internal fun Gauge(
    title: String,
    percent: Float,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val a by animateFloatAsState(
        percent.coerceIn(0f, 100f) / 100f,
        animationSpec = tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "g"
    )
    val track = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val cs = MaterialTheme.colorScheme
    val arcTarget = when {
        percent >= 90f -> cs.error
        percent >= 75f -> Color(0xFFE6A817)
        else -> cs.primary
    }
    val arc by animateColorAsState(arcTarget, animationSpec = tween(500), label = "gaugeColor")
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$title ${percent.coerceIn(0f, 100f).toInt()} percent, $subtitle"
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .padding(4.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = size.minDimension * 0.11f
                    val d = size.minDimension - stroke
                    val tl = Offset((size.width - d) / 2f, (size.height - d) / 2f)
                    drawArc(
                        track, 135f, 270f, false, tl, Size(d, d),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        arc, 135f, 270f * a, false, tl, Size(d, d),
                        style = Stroke(stroke, cap = StrokeCap.Round)
                    )
                }
                Text(
                    String.format("%.0f%%", percent.coerceIn(0f, 100f)),
                    style = MaterialTheme.typography.displaySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Battery / device thermal strip for Home.
 *  < 40°C Normal · 40–50°C Overheating · 50°C+ Extreme
 */
internal enum class ThermalLevel { Normal, Overheating, Extreme, Unknown }

internal fun classifyThermal(tempC: Float?): ThermalLevel {
    if (tempC == null) return ThermalLevel.Unknown
    return when {
        tempC >= 50f -> ThermalLevel.Extreme
        tempC >= 40f -> ThermalLevel.Overheating
        else -> ThermalLevel.Normal
    }
}

@Composable
internal fun ThermalBar(
    tempC: Float?,
    thermalLabel: String,
    advancedTempC: Float? = null,
    advancedEnabled: Boolean = false
) {
    // Prefer hottest thermal zone when Advanced mode is elevated
    val effectiveTemp = when {
        advancedEnabled && advancedTempC != null -> advancedTempC
        else -> tempC
    }
    val level = classifyThermal(effectiveTemp)
    val progressTarget = when {
        effectiveTemp == null -> 0f
        else -> ((effectiveTemp - 25f) / 35f).coerceIn(0.05f, 1f)
    }
    val a by animateFloatAsState(
        progressTarget,
        animationSpec = tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "thermal"
    )
    val barColor = when (level) {
        ThermalLevel.Normal -> MaterialTheme.colorScheme.primary
        ThermalLevel.Overheating -> Color(0xFFE6A817) // amber
        ThermalLevel.Extreme -> MaterialTheme.colorScheme.error
        ThermalLevel.Unknown -> MaterialTheme.colorScheme.outline
    }
    val statusText = when (level) {
        ThermalLevel.Normal -> "Normal"
        ThermalLevel.Overheating -> "Overheating"
        ThermalLevel.Extreme -> "Extreme"
        ThermalLevel.Unknown -> "Unavailable"
    }
    val detail = buildString {
        if (effectiveTemp != null) {
            append(TempUnit.fmt(effectiveTemp))
            append(" · ")
            append(statusText)
            if (advancedEnabled && advancedTempC != null) append(" · zone")
            else if (tempC != null) append(" · battery")
        } else {
            append(statusText)
        }
        val sys = thermalLabel.takeIf {
            it.isNotBlank() && !it.equals("Unknown", true) &&
                !it.equals("None", true) && it != "—"
        }
        if (sys != null) append(" · System $sys")
    }
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Thermal $detail" }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.DeviceThermostat,
                    contentDescription = null,
                    tint = barColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    "Thermal",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    statusText,
                    style = MaterialTheme.typography.labelMedium,
                    color = barColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
            LinearProgressIndicator(
                progress = { a },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = barColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                strokeCap = StrokeCap.Round
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun Bar(icon: ImageVector, title: String, percent: Float, detail: String, warn: Int = 0) {
    // warn: 0 = neutral, 1 = high values are bad (storage), 2 = low values are bad (battery)
    val cs = MaterialTheme.colorScheme
    val amber = Color(0xFFE6A817)
    val tintTarget = when (warn) {
        1 -> when { percent >= 95f -> cs.error; percent >= 85f -> amber; else -> cs.primary }
        2 -> when { percent <= 10f -> cs.error; percent <= 20f -> amber; else -> cs.primary }
        else -> cs.primary
    }
    val tint by animateColorAsState(tintTarget, animationSpec = tween(500), label = "barColor")
    val a by animateFloatAsState(
        (percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(900, easing = androidx.compose.animation.core.FastOutSlowInEasing),
        label = "b"
    )
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$title $detail" }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(8.dp))
                Text(title, style = MaterialTheme.typography.titleSmall)
            }
            LinearProgressIndicator(
                progress = { a },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = tint,
                trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                strokeCap = StrokeCap.Round
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun Spark(
    values: List<Float>,
    color: Color,
    label: String,
    fixedMax: Float? = 100f
) {
    val latest = values.lastOrNull() ?: 0f
    val peak = values.maxOrNull() ?: 0f
    Column(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Medium
            )
            Text(
                buildString {
                    append(String.format("%.0f", latest))
                    if (fixedMax != null) append("%")
                    append(" · peak ")
                    append(String.format("%.0f", peak))
                    if (fixedMax != null) append("%")
                },
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            color.copy(alpha = 0.10f),
                            MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.55f)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 10.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                if (values.size < 2) return@Canvas
                val lo: Float
                val hi: Float
                if (fixedMax != null) {
                    lo = 0f
                    hi = fixedMax.coerceAtLeast(1f)
                } else {
                    lo = 0f
                    val vmax = values.maxOrNull() ?: 1f
                    hi = maxOf(vmax * 1.2f, 1f)
                }
                val range = (hi - lo).coerceAtLeast(0.001f)
                val n = values.size
                val step = size.width / (n - 1).coerceAtLeast(1)
                fun yOf(v: Float): Float {
                    val t = ((v - lo) / range).coerceIn(0f, 1f)
                    return size.height - t * size.height * 0.90f - size.height * 0.05f
                }
                val pts = values.mapIndexed { i, v -> Offset(i * step, yOf(v)) }

                // soft horizontal guides
                val guide = color.copy(alpha = 0.08f)
                for (g in 1..3) {
                    val gy = size.height * g / 4f
                    drawLine(
                        guide,
                        Offset(0f, gy),
                        Offset(size.width, gy),
                        strokeWidth = 1f
                    )
                }

                // smooth cubic path through points
                fun smoothPath(closeBottom: Boolean): Path {
                    val path = Path()
                    if (pts.isEmpty()) return path
                    path.moveTo(pts[0].x, pts[0].y)
                    if (pts.size == 2) {
                        path.lineTo(pts[1].x, pts[1].y)
                    } else {
                        for (i in 0 until pts.lastIndex) {
                            val p0 = pts[if (i == 0) 0 else i - 1]
                            val p1 = pts[i]
                            val p2 = pts[i + 1]
                            val p3 = pts[if (i + 2 < pts.size) i + 2 else i + 1]
                            val c1 = Offset(
                                p1.x + (p2.x - p0.x) / 6f,
                                p1.y + (p2.y - p0.y) / 6f
                            )
                            val c2 = Offset(
                                p2.x - (p3.x - p1.x) / 6f,
                                p2.y - (p3.y - p1.y) / 6f
                            )
                            path.cubicTo(c1.x, c1.y, c2.x, c2.y, p2.x, p2.y)
                        }
                    }
                    if (closeBottom) {
                        path.lineTo(pts.last().x, size.height)
                        path.lineTo(pts.first().x, size.height)
                        path.close()
                    }
                    return path
                }

                val fillPath = smoothPath(closeBottom = true)
                drawPath(
                    fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            color.copy(alpha = 0.32f),
                            color.copy(alpha = 0.06f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height
                    )
                )

                val linePath = smoothPath(closeBottom = false)
                drawPath(
                    linePath,
                    color = color.copy(alpha = 0.22f),
                    style = Stroke(width = 7f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
                drawPath(
                    linePath,
                    color = color,
                    style = Stroke(width = 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                // end glow + tip
                val tip = pts.last()
                drawCircle(color.copy(alpha = 0.20f), radius = 10f, center = tip)
                drawCircle(Color.White.copy(alpha = 0.9f), radius = 4.2f, center = tip)
                drawCircle(color, radius = 2.6f, center = tip)
            }
        }
    }
}
