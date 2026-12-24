package com.endroid.fern.ui

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.endroid.fern.data.Prefs
import com.endroid.fern.monitor.AlertLogEntry
import com.endroid.fern.monitor.TrendMetric
import com.endroid.fern.monitor.TrendPoint
import com.endroid.fern.monitor.TrendRange
import com.endroid.fern.monitor.TrendStore
import com.endroid.fern.monitor.Trends
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

private enum class Confirm { ClearHistory, ClearAlerts }

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrendsContent() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var points by remember { mutableStateOf<List<TrendPoint>>(emptyList()) }
    var alerts by remember { mutableStateOf<List<AlertLogEntry>>(emptyList()) }
    var tick by remember { mutableIntStateOf(0) }
    var range by remember { mutableStateOf(TrendRange.H24) }
    var metric by remember { mutableStateOf(TrendMetric.BATTERY) }
    var scrub by remember { mutableStateOf<Float?>(null) }
    var confirm by remember { mutableStateOf<Confirm?>(null) }

    LaunchedEffect(tick) {
        val (p, a) = withContext(Dispatchers.IO) { TrendStore.load(ctx) to TrendStore.loadAlerts(ctx) }
        points = p
        alerts = a
    }
    LaunchedEffect(metric, range) { scrub = null }
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(lifecycleOwner) {
        // Only reload while the screen is actually visible.
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                delay(30_000L)
                tick++
            }
        }
    }

    val now = remember(points, tick) { System.currentTimeMillis() }
    val windowed = remember(points, range, now) { Trends.window(points, range, now) }
    val series = remember(windowed, metric, range, now) {
        Trends.series(windowed, metric, range, now, Trends.bucketsFor(range))
    }
    val stats = remember(windowed, metric) { Trends.stats(windowed, metric) }
    val extremes = remember(windowed, metric) { Trends.extremes(windowed, metric) }
    val delta = remember(points, metric, range, now) { Trends.deltaVsPrevious(points, metric, range, now) }
    val drain = remember(points, now) { Trends.drainPerHour(Trends.window(points, TrendRange.H6, now)) }
    val sessions = remember(points) { Trends.chargeSessions(points).take(5) }
    val hourly = remember(points, metric) {
        Trends.hourlyAverages(points, metric) { t ->
            Calendar.getInstance().apply { timeInMillis = t }.get(Calendar.HOUR_OF_DAY)
        }
    }
    val lastBattery = points.lastOrNull { it.battery >= 0 }
    val ageMs = if (lastBattery == null) 0L else now - lastBattery.t
    val stale = ageMs > 60 * 60_000L
    val lastCharging = lastBattery?.charging == true
    val left = if (lastCharging || stale) null else Trends.remainingLabel(lastBattery?.battery ?: -1, drain)
    val limit = when (metric) {
        TrendMetric.CPU -> prefs.alertCpuPercent.toFloat()
        TrendMetric.RAM -> prefs.alertRamPercent.toFloat()
        TrendMetric.TEMP -> prefs.alertTempC.toFloat()
        TrendMetric.BATTERY -> prefs.alertBatteryLow.toFloat()
    }.takeIf { it > 0f }

    fun fmt(v: Float): String =
        if (metric == TrendMetric.TEMP) TempUnit.fmt(v) else String.format(Locale.US, "%.0f%s", v, metric.unit)

    val clock = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val dayClock = remember { SimpleDateFormat("EEE HH:mm", Locale.getDefault()) }
    fun stamp(t: Long): String = (if (range == TrendRange.D7) dayClock else clock).format(Date(t))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Trends",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        Detail("Battery") {
            when {
                lastBattery == null -> Text(
                    "No history yet. Fern saves a point every minute while open" +
                        if (prefs.backgroundHistory) " and about every 15 minutes in the background." else ".",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                stale -> Line("Last recorded", "${lastBattery.battery}% · ${formatDuration(ageMs)} ago")
                lastCharging -> Line("Status", "Charging at ${lastBattery.battery}%")
                else -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("Now", "${lastBattery.battery}%", Modifier.weight(1f))
                    MiniStat(
                        "Drain / hour",
                        drain?.let { String.format(Locale.US, "%.1f%%", it) } ?: "–",
                        Modifier.weight(1f)
                    )
                    MiniStat("Time left", left ?: "–", Modifier.weight(1f))
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            TrendRange.values().forEach { r ->
                FilterChip(selected = range == r, onClick = { range = r }, label = { Text(r.label) })
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            TrendMetric.values().forEach { m ->
                FilterChip(selected = metric == m, onClick = { metric = m }, label = { Text(m.label) })
            }
        }

        Detail("${metric.label} · last ${range.label}") {
            if (stats == null) {
                Text(
                    if (metric == TrendMetric.CPU) "CPU is only recorded while Fern is open." else "No samples in this range yet.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val n = series.size
                val idx = scrub?.let { com.endroid.fern.monitor.ChartMath.indexAt(it, 1f, n) }
                val scrubbed = idx?.let { series.getOrNull(it) }
                val headline = when {
                    idx == null -> fmt(stats.avg)
                    scrubbed != null -> fmt(scrubbed)
                    else -> "No data"
                }
                val sub = if (idx != null) {
                    stamp(now - range.ms + ((idx + 0.5f) / n * range.ms).toLong())
                } else {
                    "average"
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            headline,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (idx == null && delta != null) {
                        val tiny = if (metric == TrendMetric.TEMP) 0.5f else 1f
                        val deltaText = if (abs(delta) < tiny) {
                            "≈ same as before"
                        } else {
                            val mag = if (metric == TrendMetric.TEMP) {
                                String.format(Locale.US, "%.1f°", abs(delta) * if (TempUnit.fahrenheit) 1.8f else 1f)
                            } else {
                                String.format(Locale.US, "%.0f%%", abs(delta))
                            }
                            mag + (if (delta > 0) " higher" else " lower") + " than before"
                        }
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                deltaText,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
                HistoryChart(series, limit, scrub, { scrub = it }, ::fmt)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("−${range.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MiniStat("Low", fmt(stats.min), Modifier.weight(1f), extremes?.first?.let { "at ${stamp(it.t)}" })
                    MiniStat("Average", fmt(stats.avg), Modifier.weight(1f))
                    MiniStat("High", fmt(stats.max), Modifier.weight(1f), extremes?.second?.let { "at ${stamp(it.t)}" })
                }
                Text(
                    "${stats.count} samples" + if (limit != null) " · dashed line = your alert limit" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val hourlyKnown = hourly.count { it != null }
        if (hourlyKnown >= 6) {
            Detail("${metric.label} by hour of day") {
                // Battery is most interesting where it is lowest; everything else where it peaks.
                val lowest = metric == TrendMetric.BATTERY
                val pick = if (lowest) Trends.peakIndex(hourly.map { it?.let { v -> -v } }) else Trends.peakIndex(hourly)
                HourBars(hourly, pick)
                if (pick >= 0) {
                    Text(
                        (if (lowest) "Usually lowest around " else "Usually highest around ") +
                            String.format(Locale.getDefault(), "%02d:00", pick) +
                            " (" + fmt(hourly[pick] ?: 0f) + ")",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Detail("Charging sessions") {
            if (sessions.isEmpty()) {
                Text("No charging sessions recorded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                val df = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                sessions.forEach { c ->
                    Line(
                        df.format(Date(c.startT)),
                        "${c.startPct}% to ${c.endPct}% · ${formatDuration(c.endT - c.startT)}" +
                            (c.ratePerHour()?.takeIf { c.gainedPct > 0 }?.let { String.format(Locale.US, " · +%.0f%%/h", it) } ?: "") +
                            (c.avgTempC?.let { " · " + TempUnit.fmt(it, 0) } ?: "")
                    )
                }
            }
        }

        Detail("Alert log") {
            if (alerts.isEmpty()) {
                Text(
                    "Nothing has crossed your alert limits. Set limits in Settings, under Alerts.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val df = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                alerts.take(20).forEach { a ->
                    Line(df.format(Date(a.t)), a.message)
                }
                OutlinedButton(
                    onClick = { confirm = Confirm.ClearAlerts },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Clear alert log") }
            }
        }

        OutlinedButton(
            onClick = {
                scope.launch {
                    val csv = Trends.toCsv(points)
                    val uri = withContext(Dispatchers.IO) { ShareFile.write(ctx, "fern-history.csv", csv) }
                    if (uri != null) ShareFile.share(ctx, uri, "text/csv", "Fern history", "Export history")
                }
            },
            enabled = points.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export history as CSV") }

        OutlinedButton(
            onClick = { confirm = Confirm.ClearHistory },
            enabled = points.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Clear saved history") }
    }

    confirm?.let { what ->
        val clearingHistory = what == Confirm.ClearHistory
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(if (clearingHistory) "Clear saved history?" else "Clear alert log?") },
            text = {
                Text(
                    if (clearingHistory) "This deletes every saved trend point. It cannot be undone."
                    else "This removes all entries from the alert log."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirm = null
                    scope.launch(Dispatchers.IO) {
                        if (clearingHistory) TrendStore.clearTrends(ctx, prefs) else TrendStore.clearAlerts(ctx)
                        withContext(Dispatchers.Main) { tick++ }
                    }
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun MiniStat(label: String, value: String, modifier: Modifier = Modifier, sub: String? = null) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1
        )
        if (sub != null) {
            Text(
                sub,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/** Line + area chart that leaves real gaps where nothing was recorded, with touch scrubbing. */
@Composable
private fun HistoryChart(
    series: List<Float?>,
    limit: Float?,
    scrubFrac: Float?,
    onScrub: (Float?) -> Unit,
    fmt: (Float) -> String,
) {
    val cs = MaterialTheme.colorScheme
    val line = cs.primary
    val guide = cs.outlineVariant
    val limitColor = cs.error
    val surface = cs.surface
    val labelColor = cs.onSurfaceVariant.copy(alpha = 0.75f)
    val values = series.filterNotNull()
    val lo = minOf(values.minOrNull() ?: 0f, limit ?: Float.MAX_VALUE)
    val hi = maxOf(values.maxOrNull() ?: 1f, limit ?: Float.MIN_VALUE)
    val pad = ((hi - lo) * 0.15f).coerceAtLeast(1f)
    val bottom = lo - pad
    val top = hi + pad
    val spoken = if (values.isEmpty()) "History chart, nothing recorded"
    else "History chart, lowest ${fmt(values.min())}, highest ${fmt(values.max())}, latest ${fmt(values.last())}"
    Box(
        modifier = Modifier
            .semantics { contentDescription = spoken }
            .fillMaxWidth()
            .height(170.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(line.copy(alpha = 0.08f), cs.surfaceContainer.copy(alpha = 0.6f))))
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
            val n = series.size
            if (n == 0) return@Canvas
            val padTop = 20.dp.toPx()
            val padBottom = 12.dp.toPx()
            val plotH = (size.height - padTop - padBottom).coerceAtLeast(1f)
            val stepX = if (n > 1) size.width / (n - 1) else 0f
            fun y(v: Float): Float = padTop + plotH - ((v - bottom) / (top - bottom)).coerceIn(0f, 1f) * plotH
            for (g in 0..2) {
                val gy = padTop + plotH * g / 2f
                drawLine(guide.copy(alpha = 0.6f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1.dp.toPx())
            }
            if (limit != null) {
                val ly = y(limit)
                drawLine(
                    limitColor, Offset(0f, ly), Offset(size.width, ly), strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
                )
            }
            // Connect across up to 2 empty buckets (15-minute background samples), break on real gaps.
            var seg = ArrayList<Offset>()
            var prevIdx = -100
            fun flush() {
                if (seg.size >= 2) {
                    val area = Path().apply {
                        moveTo(seg.first().x, size.height)
                        seg.forEach { lineTo(it.x, it.y) }
                        lineTo(seg.last().x, size.height)
                        close()
                    }
                    drawPath(
                        area,
                        Brush.verticalGradient(
                            listOf(line.copy(alpha = 0.28f), Color.Transparent),
                            startY = padTop, endY = size.height
                        )
                    )
                    val path = Path().apply {
                        moveTo(seg.first().x, seg.first().y)
                        seg.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path, line, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                seg = ArrayList()
            }
            series.forEachIndexed { i, v ->
                if (v != null) {
                    if (i - prevIdx > 3) flush()
                    seg.add(Offset(i * stepX, y(v)))
                    prevIdx = i
                }
            }
            flush()
            // Dots for every recorded bucket so sparse background history stays readable.
            series.forEachIndexed { i, v ->
                if (v != null) drawCircle(line, radius = 2.4.dp.toPx(), center = Offset(i * stepX, y(v)))
            }
            if (scrubFrac != null) {
                val si = com.endroid.fern.monitor.ChartMath.indexAt(scrubFrac, 1f, n)
                val x = si * stepX
                drawLine(
                    line.copy(alpha = 0.45f), Offset(x, padTop - 8.dp.toPx()), Offset(x, size.height),
                    strokeWidth = 1.5.dp.toPx(), cap = StrokeCap.Round
                )
                series[si]?.let { v ->
                    val c = Offset(x, y(v))
                    drawCircle(line.copy(alpha = 0.22f), radius = 9.dp.toPx(), center = c)
                    drawCircle(surface, radius = 5.dp.toPx(), center = c)
                    drawCircle(line, radius = 3.4.dp.toPx(), center = c)
                }
            }
        }
        Text(
            fmt(top),
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 10.dp, top = 4.dp)
        )
        Text(
            fmt(bottom),
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 2.dp)
        )
    }
}

/** 24 bars, one per hour of the day; the highlighted hour is drawn in full colour. */
@Composable
private fun HourBars(values: List<Float?>, highlight: Int) {
    val cs = MaterialTheme.colorScheme
    val accent = cs.primary
    val faint = accent.copy(alpha = 0.32f)
    val maxV = (values.filterNotNull().maxOrNull() ?: 1f).coerceAtLeast(0.001f)
    val busiest = values.indices.filter { values[it] != null }.maxByOrNull { values[it] ?: 0f }
    val spoken = if (busiest == null) "Hourly chart, nothing recorded"
    else "Hourly chart, highest at %02d:00".format(busiest)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .semantics { contentDescription = spoken }
    ) {
        val slot = size.width / 24f
        val gap = slot * 0.22f
        val minBar = 3.dp.toPx()
        values.forEachIndexed { i, v ->
            val h = if (v == null) minBar else (v / maxV * size.height).coerceAtLeast(minBar)
            val color = when {
                v == null -> cs.outlineVariant
                i == highlight -> accent
                else -> faint
            }
            drawRoundRect(
                color,
                topLeft = Offset(i * slot + gap / 2f, size.height - h),
                size = Size((slot - gap).coerceAtLeast(1f), h),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
            )
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("00", "06", "12", "18", "23").forEach {
            Text(it, style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
}
