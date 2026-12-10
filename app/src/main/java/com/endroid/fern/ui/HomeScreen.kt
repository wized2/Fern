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
    avgRam: Float = 0f,
    refreshMs: Int = 1500,
    compact: Boolean = false
) {
    val fahrenheit = TempUnit.fahrenheit
    val pulse = remember(s, avgCpu, avgRam, fahrenheit) {
        s?.let { snap -> Insights.evaluate(snap.toInsightInputs(avgCpu, avgRam)) { c -> TempUnit.fmt(c, 0) } }
    }
    val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    // Read when Home enters composition, so a change made in Settings applies as soon as you come back.
    val homePrefs = remember { com.endroid.fern.data.Prefs(appCtx) }
    val showTrends = remember { homePrefs.showTrends }
    val showStats = remember { homePrefs.showSessionStats }
    // Which card's detail sheet is open, and a counter that restarts the network reader after the location prompt.
    var detail by remember { mutableStateOf<DetailKind?>(null) }
    var permissionVersion by remember { mutableIntStateOf(0) }
    val locationPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { permissionVersion++ }
    Box(Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (compact) 14.dp else 18.dp, vertical = if (compact) 10.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 14.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 6.dp)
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
        }
        if (s == null) {
            LoadingSkeleton()
            return
        }
        Reveal(1) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val cpuSub = if (s.cpuAvailable) {
                String.format("%.0f%%", s.cpuPercent)
            } else {
                String.format("%.0f%% of max clock", s.cpuPercent)
            }
            Gauge(
                if (s.cpuAvailable) "CPU" else "Clock speed",
                s.cpuPercent,
                cpuSub,
                Modifier.weight(1f),
                alert = s.cpuAvailable,
                onClick = { detail = DetailKind.Cpu }
            )
            Gauge(
                "RAM",
                s.ramPercent,
                "${formatMb(s.ramUsedMb)} / ${formatMb(s.ramTotalMb)}",
                Modifier.weight(1f),
                onClick = { detail = DetailKind.Ram }
            )
        }
        }
        if (showTrends) {
            Reveal(2) {
                HomeTrendsCard(
                    cpuH = cpuH,
                    ramH = ramH,
                    netH = netH,
                    batH = batH,
                    netLabel = s.networkLabel,
                    refreshMs = refreshMs,
                    cpuEstimated = !s.cpuAvailable,
                    compact = compact
                )
            }
        }
        if (showStats) Reveal(2) {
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
        Reveal(3) {
        ThermalBar(
            tempC = s.batteryTempC,
            thermalLabel = s.thermalLabel,
            advancedTempC = advancedSnapshot.maxTempC,
            advancedEnabled = advancedMode && elevatedStatus.backend != ElevatedBackend.None,
            onClick = { detail = DetailKind.Thermal }
        )
        }
        Reveal(4) {
        Bar(
            Icons.Default.Folder,
            "Storage",
            s.storagePercent,
            String.format("%.1f / %.1f GB", s.storageUsedGb, s.storageTotalGb),
            warn = 1,
            onClick = { detail = DetailKind.Storage }
        )
        }
        Reveal(5) {
        Bar(
            if (s.batteryCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
            "Battery",
            s.batteryPercent.toFloat().coerceAtLeast(0f),
            buildString {
                append("${s.batteryPercent}%")
                if (s.batteryCharging) append(" · charging")
                s.batteryTimeEstimateMin?.let {
                    append(" · ")
                    append(if (s.batteryCharging) "full in " else "")
                    append(formatMinutes(it))
                    if (!s.batteryCharging) append(" left")
                }
                s.batteryPowerMw?.let { mw ->
                    append(" · ")
                    append(if (s.batteryCharging) "charging " else "using ")
                    append(String.format("%.2f W", kotlin.math.abs(mw) / 1000f))
                }
                s.batteryTempC?.let { append(" · "); append(TempUnit.fmt(it)) }
            },
            warn = if (s.batteryCharging) 0 else 2,
            onClick = { detail = DetailKind.Battery }
        )
        }
        Reveal(6) {
        NetworkCard(s) { detail = DetailKind.Network }
        }
    }
    val snap = s
    val open = detail
    if (snap != null && open != null) {
        MetricDetailSheet(
            kind = open,
            s = snap,
            history = when (open) {
                DetailKind.Cpu -> cpuH
                DetailKind.Ram -> ramH
                DetailKind.Storage -> storageH
                DetailKind.Battery -> batH
                DetailKind.Network -> netH
                DetailKind.Thermal -> emptyList()
            },
            advanced = advancedSnapshot,
            advancedEnabled = advancedMode && elevatedStatus.backend != ElevatedBackend.None,
            permissionVersion = permissionVersion,
            onRequestLocation = {
                locationPermission.launch(android.Manifest.permission.ACCESS_FINE_LOCATION)
            },
            onDismiss = { detail = null }
        )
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
