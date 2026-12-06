package com.endroid.fern.ui

import com.endroid.fern.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.endroid.fern.monitor.AdvancedSnapshot
import com.endroid.fern.monitor.ElevatedBackend
import com.endroid.fern.monitor.ElevatedStatus
import com.endroid.fern.monitor.InsightInputs
import com.endroid.fern.monitor.InsightLevel
import com.endroid.fern.monitor.Insights
import com.endroid.fern.monitor.SystemSnapshot
import kotlinx.coroutines.delay

@Composable
internal fun HomeContent(
    s: SystemSnapshot?,
    cpuH: List<Float>,
    ramH: List<Float>,
    batH: List<Float>,
    netH: List<Float>,
    storageH: List<Float>,
    lastUpdatedMs: Long,
    haptics: Boolean,
    onRefreshNow: () -> Unit,
    advancedSnapshot: AdvancedSnapshot = AdvancedSnapshot(emptyList(), null, emptyMap()),
    advancedMode: Boolean = false,
    elevatedStatus: ElevatedStatus = ElevatedStatus(ElevatedBackend.None, "Off", ""),
    avgCpu: Float = 0f,
    avgRam: Float = 0f
) {
    val fahrenheit = TempUnit.fahrenheit
    val pulse = remember(s, avgCpu, avgRam, fahrenheit) {
        s?.let { snap -> Insights.evaluate(snap.toInsightInputs(avgCpu, avgRam)) { c -> TempUnit.fmt(c, 0) } }
    }
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            PulseOrb(pulse?.level ?: InsightLevel.Good)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    Insights.greeting(hour),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    pulse?.headline ?: "Taking your phone's pulse…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (pulse != null) levelColor(pulse.level) else MaterialTheme.colorScheme.onSurfaceVariant
                )
                LiveStatus(lastUpdatedMs, s?.thermalLabel)
            }
            val haptic = LocalHapticFeedback.current
            var spin by remember { mutableIntStateOf(0) }
            val spinDeg by animateFloatAsState(
                spin * 360f,
                animationSpec = tween(600, easing = FastOutSlowInEasing),
                label = "refreshSpin"
            )
            IconButton(onClick = {
                if (haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                spin++
                onRefreshNow()
            }) {
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = stringResource(R.string.refresh_now),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.rotate(spinDeg)
                )
            }
        }
        if (s == null) {
            LoadingSkeleton()
            return
        }
        if (pulse != null) Reveal(0) { InsightsCard(pulse) }
        s.batteryTimeEstimateMin?.let { mins ->
            Reveal(0) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        (if (s.batteryCharging) "Full in about " else "Battery lasts about ") + formatMinutes(mins) +
                            " · ${s.batteryPercent}%",
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
        Reveal(0) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PeakChip("Avg CPU", String.format("%.0f%%", avgCpu), Modifier.weight(1f))
            PeakChip("Avg RAM", String.format("%.0f%%", avgRam), Modifier.weight(1f))
            PeakChip(
                "Uptime",
                if (s.uptimeHours >= 24f) String.format("%.1fd", s.uptimeHours / 24f)
                else String.format("%.1fh", s.uptimeHours),
                Modifier.weight(1f)
            )
        }
        }
        s.batteryPowerMw?.let { mw ->
            val watts = kotlin.math.abs(mw) / 1000f
            Text(
                buildString {
                    append(if (s.batteryCharging) "Charging ~" else "Draw ~")
                    append(String.format("%.2f W", watts))
                    s.batteryTempC?.let { append(" · "); append(TempUnit.fmt(it)) }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Reveal(1) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val cpuSub = if (s.cpuAvailable) {
                String.format("%.0f%%", s.cpuPercent)
            } else {
                s.loadAvg1?.let { String.format("~%.0f%% · load %.2f", s.cpuPercent, it) }
                    ?: String.format("~%.0f%% (est.)", s.cpuPercent)
            }
            Gauge("CPU", s.cpuPercent, cpuSub, Modifier.weight(1f))
            Gauge(
                "RAM",
                s.ramPercent,
                "${formatMb(s.ramUsedMb)} / ${formatMb(s.ramTotalMb)}",
                Modifier.weight(1f)
            )
        }
        }
        Reveal(2) {
        ThermalBar(
            tempC = s.batteryTempC,
            thermalLabel = s.thermalLabel,
            advancedTempC = advancedSnapshot.maxTempC,
            advancedEnabled = advancedMode && elevatedStatus.backend != ElevatedBackend.None
        )
        }
        Reveal(3) {
        Bar(
            Icons.Default.Folder,
            "Storage",
            s.storagePercent,
            String.format("%.1f / %.1f GB", s.storageUsedGb, s.storageTotalGb),
            warn = 1
        )
        }
        Reveal(4) {
        Bar(
            if (s.batteryCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
            "Battery",
            s.batteryPercent.toFloat().coerceAtLeast(0f),
            buildString {
                append("${s.batteryPercent}%")
                if (s.batteryCharging) append(" · charging")
                s.batteryTempC?.let { append(" · "); append(TempUnit.fmt(it)) }
            },
            warn = if (s.batteryCharging) 0 else 2
        )
        }
        Reveal(5) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Live trends",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Smoothed session history",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spark(
                    if (cpuH.size >= 2) cpuH else listOf(0f, 0f),
                    MaterialTheme.colorScheme.primary,
                    "CPU",
                    fixedMax = 100f
                )
                Spark(
                    if (ramH.size >= 2) ramH else listOf(0f, 0f),
                    MaterialTheme.colorScheme.secondary,
                    "RAM",
                    fixedMax = 100f
                )
                val netLabel = s?.let {
                    if (it.networkKBps >= 1024f) String.format("Net · %.1f MB/s", it.networkKBps / 1024f)
                    else String.format("Net · %.0f KB/s · %s", it.networkKBps, it.networkLabel)
                } ?: "Net"
                Spark(
                    if (netH.size >= 2) netH else listOf(0f, 0f),
                    MaterialTheme.colorScheme.tertiary,
                    netLabel,
                    fixedMax = null
                )
            }
        }
        }
    }
}

private fun SystemSnapshot.toInsightInputs(avgCpu: Float, avgRam: Float) = InsightInputs(
    ramPercent = ramPercent,
    storagePercent = storagePercent,
    batteryPercent = batteryPercent,
    charging = batteryCharging,
    tempC = batteryTempC,
    thermalLabel = thermalLabel,
    batteryHealth = batteryHealth,
    lowMemory = lowMemory,
    uptimeHours = uptimeHours,
    avgCpu = avgCpu,
    avgRam = avgRam,
    cycleCount = batteryCycleCount,
)

/** Freshness + thermal line under the greeting; owns the 1 Hz ticker so only it recomposes. */
@Composable
private fun LiveStatus(lastUpdatedMs: Long, thermalLabel: String?) {
    var nowTick by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            nowTick = System.currentTimeMillis()
        }
    }
    val age = if (lastUpdatedMs > 0L) {
        val sec = ((nowTick - lastUpdatedMs) / 1000L).coerceAtLeast(0)
        when {
            sec < 3 -> "Live"
            sec < 60 -> "Updated ${sec}s ago"
            else -> "Updated ${sec / 60}m ago"
        }
    } else {
        "Warming up…"
    }
    val thermal = thermalLabel?.takeIf { it.isNotBlank() && !it.equals("Unknown", true) && !it.equals("None", true) && it != "—" }
    val thermalHot = thermal != null && (
        thermal.contains("HOT", true) || thermal.contains("CRITICAL", true) ||
            thermal.contains("EMERGENCY", true) || thermal.contains("SEVERE", true)
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (age == "Live") {
            Box(
                modifier = Modifier
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        RoundedCornerShape(50)
                    )
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulseDot(MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        "Live",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (thermal != null) {
                Text(
                    "Thermal $thermal",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (thermalHot) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Text(
                buildString {
                    append(age)
                    if (thermal != null) append(" · Thermal $thermal")
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (thermalHot) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
