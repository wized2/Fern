package com.endroid.fern.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import android.content.Intent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.endroid.fern.data.Prefs
import com.endroid.fern.monitor.AlertLogEntry
import com.endroid.fern.monitor.TrendMetric
import com.endroid.fern.monitor.TrendPoint
import com.endroid.fern.monitor.TrendRange
import com.endroid.fern.monitor.TrendStore
import com.endroid.fern.monitor.Trends
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
internal fun TrendsContent() {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var points by remember { mutableStateOf<List<TrendPoint>>(emptyList()) }
    var alerts by remember { mutableStateOf<List<AlertLogEntry>>(emptyList()) }
    var tick by remember { mutableIntStateOf(0) }
    var range by remember { mutableStateOf(TrendRange.H24) }
    var metric by remember { mutableStateOf(TrendMetric.BATTERY) }

    LaunchedEffect(tick) {
        val (p, a) = withContext(Dispatchers.IO) { TrendStore.load(ctx) to TrendStore.loadAlerts(ctx) }
        points = p
        alerts = a
    }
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

    val now = System.currentTimeMillis()
    val windowed = remember(points, range, tick) { Trends.window(points, range, now) }
    val series = remember(windowed, metric, range) {
        Trends.series(windowed, metric, range, now, Trends.bucketsFor(range))
    }
    val stats = remember(windowed, metric) { Trends.stats(windowed, metric) }
    val drain = remember(points, tick) { Trends.drainPerHour(Trends.window(points, TrendRange.H6, now)) }
    val sessions = remember(points) { Trends.chargeSessions(points).take(5) }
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
                lastBattery == null -> Text("No history yet. Fern saves a point every minute while open" +
                    if (prefs.backgroundHistory) " and about every 15 minutes in the background." else ".")
                stale -> Line("Last recorded", "${lastBattery.battery}% · ${formatDuration(ageMs)} ago")
                lastCharging -> Line("Status", "Charging at ${lastBattery.battery}%")
                else -> {
                    Line("Now", "${lastBattery.battery}%")
                    Line("Drain (last 6 h)", drain?.let { String.format(Locale.US, "%.1f%% / hour", it) } ?: "Not enough data yet")
                    Line("Time left at this rate", left ?: "—")
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            TrendRange.values().forEach { r ->
                FilterChip(selected = range == r, onClick = { range = r }, label = { Text(r.label) })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                TrendChart(series, limit)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("−${range.label}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("now", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Line("Min", fmt(stats.min))
                Line("Average", fmt(stats.avg))
                Line("Max", fmt(stats.max))
                Line("Samples", stats.count.toString())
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
                        "${c.startPct}% → ${c.endPct}% · ${formatDuration(c.endT - c.startT)}" +
                            (c.avgTempC?.let { " · " + TempUnit.fmt(it, 0) } ?: "")
                    )
                }
            }
        }

        Detail("Alert log") {
            if (alerts.isEmpty()) {
                Text(
                    "Nothing has crossed your alert limits. Set limits in Settings → Alerts.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                val df = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
                alerts.take(20).forEach { a ->
                    Line(df.format(Date(a.t)), a.message)
                }
                OutlinedButton(
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            TrendStore.clearAlerts(ctx)
                            withContext(Dispatchers.Main) { tick++ }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Clear alert log") }
            }
        }

        OutlinedButton(
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/csv"
                    putExtra(Intent.EXTRA_SUBJECT, "Fern history")
                    putExtra(Intent.EXTRA_TEXT, Trends.toCsv(points))
                }
                runCatching { ctx.startActivity(Intent.createChooser(send, "Export history")) }
            },
            enabled = points.isNotEmpty(),
            modifier = Modifier.fillMaxWidth()
        ) { Text("Export history as CSV") }

        OutlinedButton(
            onClick = {
                scope.launch(Dispatchers.IO) {
                    TrendStore.clearTrends(ctx, prefs)
                    withContext(Dispatchers.Main) { tick++ }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Clear saved history") }
    }
}

/** Line chart that leaves real gaps where nothing was recorded. */
@Composable
private fun TrendChart(series: List<Float?>, limit: Float?) {
    val line = MaterialTheme.colorScheme.primary
    val guide = MaterialTheme.colorScheme.outlineVariant
    val limitColor = MaterialTheme.colorScheme.error
    val values = series.filterNotNull()
    val lo = minOf(values.minOrNull() ?: 0f, limit ?: Float.MAX_VALUE)
    val hi = maxOf(values.maxOrNull() ?: 1f, limit ?: Float.MIN_VALUE)
    val pad = ((hi - lo) * 0.15f).coerceAtLeast(1f)
    val bottom = lo - pad
    val top = hi + pad
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
    ) {
        val n = series.size
        if (n == 0) return@Canvas
        val stepX = if (n > 1) size.width / (n - 1) else 0f
        fun y(v: Float): Float = size.height - ((v - bottom) / (top - bottom)) * size.height
        for (g in 1..3) {
            val gy = size.height * g / 4f
            drawLine(guide, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
        }
        if (limit != null) {
            val ly = y(limit)
            drawLine(
                limitColor, Offset(0f, ly), Offset(size.width, ly), strokeWidth = 3f,
                pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f))
            )
        }
        var prev: Offset? = null
        var prevIdx = -100
        series.forEachIndexed { i, v ->
            if (v != null) {
                val p = Offset(i * stepX, y(v))
                val q = prev
                // Connect across up to 2 empty buckets (15-minute background samples), break on real gaps.
                if (q != null && i - prevIdx <= 3) {
                    drawLine(line, q, p, strokeWidth = 4f, cap = StrokeCap.Round)
                }
                drawCircle(line, radius = 4f, center = p)
                prev = p
                prevIdx = i
            }
        }
    }
}
