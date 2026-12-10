package com.endroid.fern.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.DeveloperBoard
import androidx.compose.material.icons.filled.DeviceThermostat
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.endroid.fern.monitor.AdvancedSnapshot
import com.endroid.fern.monitor.BatteryExtras
import com.endroid.fern.monitor.ChartMath
import com.endroid.fern.monitor.DetailMath
import com.endroid.fern.monitor.MemoryExtras
import com.endroid.fern.monitor.MetricDetailsReader
import com.endroid.fern.monitor.NetworkDetails
import com.endroid.fern.monitor.StorageExtras
import com.endroid.fern.monitor.SystemSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** What a Home card opens. */
internal enum class DetailKind { Cpu, Ram, Thermal, Storage, Battery, Network }

private fun pct(v: Float) = String.format("%.0f%%", v)
private fun gb(v: Float) = String.format("%.1f GB", v)
private fun yesNo(b: Boolean) = if (b) "Yes" else "No"

/**
 * Technical details for one Home card. Values refresh live while the sheet is open, and everything is read
 * on the device itself.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MetricDetailSheet(
    kind: DetailKind,
    s: SystemSnapshot,
    history: List<Float>,
    advanced: AdvancedSnapshot,
    advancedEnabled: Boolean,
    permissionVersion: Int,
    onRequestLocation: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (kind) {
                DetailKind.Cpu -> CpuDetails(s, history)
                DetailKind.Ram -> RamDetails(s, history)
                DetailKind.Thermal -> ThermalDetails(s, advanced, advancedEnabled)
                DetailKind.Storage -> StorageDetails(s, history)
                DetailKind.Battery -> BatteryDetails(s, history)
                DetailKind.Network -> NetworkDetailsContent(s, history, permissionVersion, onRequestLocation)
            }
        }
    }
}

@Composable
private fun SheetHeader(icon: ImageVector, title: String, value: String, subtitle: String?) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

/** Lowest / average / highest of what Fern has recorded since the app opened. */
@Composable
private fun SessionCard(history: List<Float>, fmt: (Float) -> String) {
    val sum = remember(history) { ChartMath.summarize(history) } ?: return
    Detail("This session") {
        Line("Lowest", fmt(sum.min))
        Line("Average", fmt(sum.avg))
        Line("Highest", fmt(sum.max))
    }
}

@Composable
private fun CpuDetails(s: SystemSnapshot, history: List<Float>) {
    SheetHeader(
        Icons.Default.DeveloperBoard,
        if (s.cpuAvailable) "CPU" else "Clock speed",
        pct(s.cpuPercent),
        if (s.cpuAvailable) "Overall load" else "Share of the maximum clock (Android hides CPU load)"
    )
    Detail("Processor") {
        Line("Hardware", s.cpuHardware)
        Line("Board", s.cpuBoard)
        Line("Architecture", s.cpuAbi)
        Line("Cores", s.cpuCores.toString())
        s.cpuMaxMhz?.let { Line("Max clock", formatMhz(it)) }
        s.cpuCurMhz?.let { Line("Average clock now", formatMhz(it)) }
        Line("Governor", s.cpuGovernor)
    }
    if (s.cpuCoreMhz.isNotEmpty()) {
        Detail("Clock per core") {
            s.cpuCoreMhz.forEachIndexed { i, mhz -> Line("Core $i", formatMhz(mhz)) }
        }
    }
    if (s.loadAvg1 != null) {
        Detail("Load average") {
            Line("1 min", String.format("%.2f", s.loadAvg1))
            s.loadAvg5?.let { Line("5 min", String.format("%.2f", it)) }
            s.loadAvg15?.let { Line("15 min", String.format("%.2f", it)) }
        }
    }
    SessionCard(history, ::pct)
}

@Composable
private fun RamDetails(s: SystemSnapshot, history: List<Float>) {
    val ctx = LocalContext.current
    val extras by produceState<MemoryExtras?>(null) {
        while (true) {
            value = withContext(Dispatchers.IO) { MetricDetailsReader.memory(ctx) }
            delay(2000)
        }
    }
    SheetHeader(
        Icons.Default.Memory, "RAM", pct(s.ramPercent),
        "${formatMb(s.ramUsedMb)} of ${formatMb(s.ramTotalMb)} in use"
    )
    Detail("Memory") {
        Line("Total", formatMb(s.ramTotalMb))
        Line("Used", formatMb(s.ramUsedMb))
        Line("Available", formatMb(s.freeRamMb))
        extras?.let { e ->
            e.cachedKb?.let { Line("Cached", formatMb(it / 1024)) }
            e.buffersKb?.let { Line("Buffers", formatMb(it / 1024)) }
            val swapTotal = e.swapTotalKb ?: 0L
            if (swapTotal > 0L) {
                val swapUsed = (swapTotal - (e.swapFreeKb ?: 0L)).coerceAtLeast(0L)
                Line("Swap used", formatMb(swapUsed / 1024))
                Line("Swap total", formatMb(swapTotal / 1024))
            }
            Line("Low-memory threshold", formatMb(e.lowMemoryThresholdMb))
        }
        Line("Memory pressure", if (s.lowMemory) "Low memory" else "Normal")
    }
    Detail("Fern itself") {
        Line("App heap", "${formatMb(s.appHeapUsedMb)} / ${formatMb(s.appHeapMaxMb)}")
    }
    SessionCard(history, ::pct)
}

@Composable
private fun ThermalDetails(s: SystemSnapshot, advanced: AdvancedSnapshot, advancedEnabled: Boolean) {
    val zone = if (advancedEnabled) advanced.maxTempC else null
    val shown = zone ?: s.batteryTempC
    val level = classifyThermal(shown)
    SheetHeader(
        Icons.Default.DeviceThermostat, "Thermal",
        shown?.let { TempUnit.fmt(it) } ?: "Unavailable",
        when (level) {
            ThermalLevel.Normal -> "Normal"
            ThermalLevel.Overheating -> "Overheating"
            ThermalLevel.Extreme -> "Extreme"
            ThermalLevel.Unknown -> null
        }
    )
    Detail("Temperatures") {
        s.batteryTempC?.let { Line("Battery", TempUnit.fmt(it)) }
        zone?.let { Line("Hottest sensor", TempUnit.fmt(it)) }
        Line("System thermal status", s.thermalLabel)
    }
    Detail("How Fern rates it") {
        Line("Normal", "below ${TempUnit.fmt(40f, 0)}")
        Line("Overheating", "${TempUnit.fmt(40f, 0)} to ${TempUnit.fmt(50f, 0)}")
        Line("Extreme", "${TempUnit.fmt(50f, 0)} and above")
    }
}

@Composable
private fun StorageDetails(s: SystemSnapshot, history: List<Float>) {
    val extras by produceState<StorageExtras?>(null) {
        value = withContext(Dispatchers.IO) { MetricDetailsReader.storage() }
    }
    SheetHeader(
        Icons.Default.Folder, "Storage", pct(s.storagePercent),
        "${gb(s.storageUsedGb)} of ${gb(s.storageTotalGb)} used"
    )
    Detail("Internal storage") {
        Line("Total", gb(s.storageTotalGb))
        Line("Used", gb(s.storageUsedGb))
        Line("Free", gb((s.storageTotalGb - s.storageUsedGb).coerceAtLeast(0f)))
        extras?.let { e ->
            e.fsType?.let { Line("Filesystem", it) }
            Line("Block size", "${e.blockSizeBytes / 1024} KB")
            val total = e.systemTotalBytes
            val free = e.systemFreeBytes
            if (total != null && free != null && total > 0L) {
                Line("System partition", "${gb((total - free) / 1e9f)} of ${gb(total / 1e9f)}")
            }
        }
    }
    val extTotal = s.externalStorageTotalGb
    val extFree = s.externalStorageFreeGb
    if (extTotal != null && extFree != null) {
        Detail("SD card / external") {
            Line("Total", gb(extTotal))
            Line("Used", gb((extTotal - extFree).coerceAtLeast(0f)))
            Line("Free", gb(extFree))
        }
    }
    SessionCard(history, ::pct)
}

@Composable
private fun BatteryDetails(s: SystemSnapshot, history: List<Float>) {
    val ctx = LocalContext.current
    val extras by produceState<BatteryExtras?>(null) {
        while (true) {
            value = withContext(Dispatchers.IO) { MetricDetailsReader.battery(ctx) }
            delay(2000)
        }
    }
    SheetHeader(
        if (s.batteryCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryFull,
        "Battery", "${s.batteryPercent}%",
        extras?.status ?: if (s.batteryCharging) "Charging" else "On battery"
    )
    Detail("Charge") {
        Line("Level", "${s.batteryPercent}%")
        extras?.let { e ->
            Line("State", e.status)
            e.source?.let { Line("Charger", it) }
            e.chargeNowMah?.let { Line("Charge stored", "$it mAh") }
        }
        s.batteryTimeEstimateMin?.let {
            Line(if (s.batteryCharging) "Time to full" else "Time left", formatMinutes(it))
        }
    }
    Detail("Health") {
        Line("Health", s.batteryHealth)
        s.batteryCycleCount?.let { Line("Charge cycles", it.toString()) }
        Line("Technology", s.batteryTechnology)
        s.batteryTempC?.let { Line("Temperature", TempUnit.fmt(it)) }
    }
    if (s.batteryVoltageMv != null || s.batteryCurrentUa != null) {
        Detail("Electrical") {
            s.batteryVoltageMv?.let { Line("Voltage", String.format("%.2f V", it / 1000f)) }
            s.batteryCurrentUa?.let {
                Line(
                    if (s.batteryCharging) "Charging current" else "Current draw",
                    "${kotlin.math.abs(it) / 1000} mA"
                )
            }
            extras?.avgCurrentMa?.let { Line("Average current", "${kotlin.math.abs(it)} mA") }
            s.batteryPowerMw?.let {
                Line(if (s.batteryCharging) "Charging power" else "Power draw", String.format("%.2f W", kotlin.math.abs(it) / 1000f))
            }
        }
    }
    SessionCard(history, ::pct)
}

@Composable
private fun NetworkDetailsContent(
    s: SystemSnapshot,
    history: List<Float>,
    permissionVersion: Int,
    onRequestLocation: () -> Unit
) {
    val ctx = LocalContext.current
    val net by produceState<NetworkDetails?>(null, permissionVersion) {
        while (true) {
            value = withContext(Dispatchers.IO) { MetricDetailsReader.network(ctx) }
            delay(2000)
        }
    }
    val d = net
    SheetHeader(
        networkIcon(s.networkLabel), "Network",
        d?.displayName ?: s.networkLabel,
        "${s.networkLabel} · ${formatRate(s.networkKBps)}"
    )
    if (d == null) return

    if (d.ssidNeedsPermission) {
        Detail("Wi‑Fi name") {
            Text(
                "Android only shares the Wi‑Fi name with apps that have location access. " +
                    "Fern uses it just to show the name here. It stays on your device and is never sent anywhere.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            FilledTonalButton(onClick = onRequestLocation) { Text("Show Wi‑Fi name") }
        }
    } else if (d.ssidNeedsLocationOn) {
        Detail("Wi‑Fi name") {
            Text(
                "Android is hiding the name. Switch Location on in your system settings and it will appear here.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    Detail("Connection") {
        Line("Type", d.transport)
        d.ssid?.let { Line("Wi‑Fi name", it) }
        d.carrier?.let { Line("Carrier", it) }
        d.simName?.let { Line("SIM", it) }
        if (d.transport != "Offline") {
            Line("Internet", if (d.validated) "Reachable" else "Not verified")
            Line("Metered", yesNo(d.metered))
            if (d.vpn) Line("VPN", "Active")
            Line("Live speed", formatRate(s.networkKBps))
        }
        d.ipv4?.let { Line("IP address", it) }
        d.interfaceName?.let { Line("Interface", it) }
        d.downKbps?.let { Line("Down estimate", "${it / 1000} Mbps") }
        d.upKbps?.let { Line("Up estimate", "${it / 1000} Mbps") }
    }
    if (d.rssiDbm != null || d.linkMbps != null) {
        Detail("Wi‑Fi") {
            d.rssiDbm?.let { Line("Signal", "$it dBm · ${DetailMath.signalLabel(it)}") }
            d.linkMbps?.let { Line("Link speed", "$it Mbps") }
            DetailMath.wifiBand(d.frequencyMhz)?.let { Line("Band", "$it (${d.frequencyMhz} MHz)") }
            d.wifiStandard?.let { Line("Standard", it) }
        }
    }
    if (d.cellGeneration != null || d.roaming != null || d.countryIso != null || d.mccMnc != null) {
        Detail("Mobile") {
            d.cellGeneration?.let { Line("Network type", it) }
            d.roaming?.let { Line("Roaming", yesNo(it)) }
            d.countryIso?.let { Line("Country", it) }
            d.mccMnc?.let { Line("Operator code", it) }
        }
    }
    SessionCard(history, ::formatRate)
}
