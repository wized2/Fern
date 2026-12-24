package com.endroid.fern.ui

import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.Role
import android.content.Intent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.endroid.fern.monitor.DisplayMath
import com.endroid.fern.monitor.SystemSnapshot

@Composable
internal fun DetailsContent(s: SystemSnapshot?, peakCpu: Float, peakRam: Float, peakNet: Float, onShareMetrics: () -> String, onShareMarkdown: () -> String = { "" }, onShareHistoryCsv: () -> String = { "" }) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                "Hardware & system",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                "Readable snapshot of this device",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (s == null) {
            LoadingSkeleton()
            return
        }

        // Quick peaks strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PeakChip("Peak CPU", String.format("%.0f%%", peakCpu), Modifier.weight(1f))
            PeakChip("Peak RAM", String.format("%.0f%%", peakRam), Modifier.weight(1f))
            val peakNetLabel = if (peakNet >= 1024f) String.format("%.1f MB/s", peakNet / 1024f)
            else String.format("%.0f KB/s", peakNet)
            PeakChip("Peak net", peakNetLabel, Modifier.weight(1f))
        }

        DetailSection(
            icon = Icons.Default.Memory, title = "Processor", index = 1,
            summary = "${s.cpuCores} cores · ${s.cpuHardware}"
        ) {
            SpecRow("Cores", "${s.cpuCores}")
            SpecRow("Chip", s.cpuHardware)
            SpecRow("Board", s.cpuBoard)
            SpecRow("ABI", s.cpuAbi)
            s.cpuCurMhz?.let { SpecRow("Clock now", formatMhz(it)) }
            s.cpuMaxMhz?.let { SpecRow("Max clock", formatMhz(it)) }
            SpecRow("Governor", s.cpuGovernor.ifBlank { "—" })
            SpecRow(
                if (s.cpuAvailable) "CPU" else "Clock speed",
                if (s.cpuAvailable) String.format("%.1f%%", s.cpuPercent)
                else String.format("%.0f%% of max clock", s.cpuPercent)
            )
            s.loadAvg1?.let {
                SpecRow(
                    "Load 1 / 5 / 15",
                    String.format("%.2f  ·  %.2f  ·  %.2f", it, s.loadAvg5 ?: 0f, s.loadAvg15 ?: 0f)
                )
            }
            SpecRow("Thermal", s.thermalLabel.ifBlank { "—" })
            if (s.cpuCoreMhz.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Per-core clock",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val maxMhz = (s.cpuMaxMhz ?: s.cpuCoreMhz.maxOrNull() ?: 1).coerceAtLeast(1)
                s.cpuCoreMhz.forEachIndexed { i, mhz ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "CPU$i",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(44.dp)
                        )
                        androidx.compose.foundation.layout.Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(8.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            androidx.compose.foundation.layout.Box(
                                modifier = Modifier
                                    .fillMaxWidth((mhz.toFloat() / maxMhz).coerceIn(0.02f, 1f))
                                    .height(8.dp)
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                        Text(
                            formatMhz(mhz),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.width(72.dp).padding(start = 8.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.End
                        )
                    }
                }
            }
        }

        DetailSection(
            icon = Icons.Default.Folder, title = "Memory & storage", index = 2,
            summary = "RAM ${formatMb(s.ramTotalMb)} · storage ${String.format("%.0f", s.storageTotalGb)} GB"
        ) {
            SpecRow("RAM used", formatMb(s.ramUsedMb))
            SpecRow("RAM free", formatMb(s.freeRamMb))
            SpecRow("RAM total", formatMb(s.ramTotalMb))
            SpecRow("App heap", "${formatMb(s.appHeapUsedMb)} / ${formatMb(s.appHeapMaxMb)}")
            SpecRow("Storage (data)", String.format("%.1f / %.1f GB", s.storageUsedGb, s.storageTotalGb))
            s.systemUsedGb?.let { SpecRow("System partition", String.format("%.1f GB used", it)) }
            val extFree = s.externalStorageFreeGb
            val extTotal = s.externalStorageTotalGb
            if (extFree != null && extTotal != null) {
                SpecRow("External", String.format("%.1f / %.1f GB free", extFree, extTotal))
            }
        }

        DetailSection(
            icon = Icons.Default.BatteryFull, title = "Power", index = 3, startOpen = false,
            summary = "${s.batteryPercent}% · ${if (s.batteryCharging) "charging" else "discharging"}"
        ) {
            SpecRow("Level", "${s.batteryPercent}%")
            SpecRow("Status", if (s.batteryCharging) "Charging" else "Discharging")
            SpecRow("Health", s.batteryHealth.ifBlank { "—" })
            s.batteryCycleCount?.let { SpecRow("Charge cycles", "$it") }
            SpecRow("Technology", s.batteryTechnology.ifBlank { "—" })
            s.batteryTempC?.let { SpecRow("Temperature", TempUnit.fmt(it)) }
            s.batteryVoltageMv?.let { SpecRow("Voltage", String.format("%.2f V", it / 1000f)) }
            s.batteryCurrentUa?.let {
                SpecRow("Current", String.format("%+.0f mA", it / 1000f))
            }
            s.batteryTimeEstimateMin?.let {
                SpecRow(if (s.batteryCharging) "Time to full" else "Time left", "about ${formatMinutes(it)}")
            }
        }

        DetailSection(
            icon = Icons.Default.PhoneAndroid, title = "Display & device", index = 4, startOpen = false,
            summary = "${s.displayWidthPx} × ${s.displayHeightPx} · ${String.format("%.0f", s.displayRefreshHz)} Hz"
        ) {
            SpecRow("Resolution", "${s.displayWidthPx} × ${s.displayHeightPx}")
            SpecRow("Density", "${s.displayDensityDpi} dpi · ${String.format("%.1f", s.displayDensityDpi / 160f)}×")
            SpecRow("Refresh", String.format("%.0f Hz", s.displayRefreshHz))
            run {
                val ctx = LocalContext.current
                val dm = ctx.resources.displayMetrics
                val display = (ctx.getSystemService(android.content.Context.DISPLAY_SERVICE) as? android.hardware.display.DisplayManager)
                    ?.getDisplay(android.view.Display.DEFAULT_DISPLAY)
                DisplayMath.diagonalInches(s.displayWidthPx, s.displayHeightPx, dm.xdpi, dm.ydpi)?.let {
                    SpecRow("Screen size", DisplayMath.sizeLabel(it))
                }
                DisplayMath.aspect(s.displayWidthPx, s.displayHeightPx)?.let { SpecRow("Aspect ratio", it) }
                display?.supportedModes?.map { it.refreshRate }?.let { rates ->
                    val label = DisplayMath.refreshRates(rates)
                    if (label.isNotEmpty()) SpecRow("Supported refresh rates", label)
                }
                if (display != null) {
                    SpecRow("HDR", if (display.isHdr) "Yes" else "No")
                    SpecRow("Wide color gamut", if (display.isWideColorGamut) "Yes" else "No")
                }
            }
            SpecRow("Model", s.deviceModel)
            SpecRow("Network", s.networkLabel)
            SpecRow("Throughput", formatRate(s.networkKBps))
            SpecRow("Sensors", "${s.sensorCount}")
        }

        CameraSection(index = 5)
        OsSection(s, index = 6)
        FeaturesSection(index = 7)

        val context = LocalContext.current
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        OutlinedButton(
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, onShareMetrics())
                    putExtra(Intent.EXTRA_SUBJECT, "Fern metrics")
                }
                context.startActivity(Intent.createChooser(send, "Share metrics"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Share, contentDescription = "Share plain text snapshot", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Share snapshot")
        }
        OutlinedButton(
            onClick = {
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, onShareMarkdown())
                    putExtra(Intent.EXTRA_SUBJECT, "Fern snapshot.md")
                }
                context.startActivity(Intent.createChooser(send, "Share markdown"))
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Share, contentDescription = "Share markdown snapshot", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Share as Markdown")
        }
        OutlinedButton(
            onClick = {
                val csv = onShareHistoryCsv()
                scope.launch {
                    val uri = withContext(Dispatchers.IO) { ShareFile.write(context, "fern-history.csv", csv) }
                    if (uri != null) ShareFile.share(context, uri, "text/csv", "fern-history.csv", "Share history CSV")
                    else android.widget.Toast.makeText(context, com.endroid.fern.R.string.export_failed, android.widget.Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Share, contentDescription = "Share session history CSV", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Export history CSV")
        }

        OutlinedButton(
            onClick = {
                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                cm.setPrimaryClip(android.content.ClipData.newPlainText("Fern snapshot", onShareMetrics()))
                android.widget.Toast.makeText(context, "Snapshot copied", android.widget.Toast.LENGTH_SHORT).show()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.Share, contentDescription = "Copy snapshot to clipboard", modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(8.dp))
            Text("Copy snapshot")
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
internal fun PeakChip(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$label $value"
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

/**
 * A card for one group of specs. Tap the header to fold it; the one-line [summary] shows while it is folded,
 * so the Details tab stays short and every group is still one tap away.
 */
@Composable
internal fun DetailSection(
    icon: ImageVector,
    title: String,
    index: Int = 0,
    summary: String? = null,
    startOpen: Boolean = true,
    content: @Composable () -> Unit
) {
    var open by rememberSaveable(title) { mutableStateOf(startOpen) }
    Reveal(index) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.extraLarge,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .clickable(role = Role.Button, onClickLabel = if (open) "Collapse" else "Expand") { open = !open }
                    .semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
                    .padding(vertical = 8.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.semantics { heading() }
                    )
                    if (!open && !summary.isNullOrBlank()) {
                        Text(
                            summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                Icon(
                    if (open) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (open) {
                content()
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }
    }
}

@Composable
internal fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .copyOnLongPress(label, value.ifBlank { "—" })
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.42f)
        )
        Text(
            value.ifBlank { "—" },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(0.58f),
            textAlign = androidx.compose.ui.text.style.TextAlign.End
        )
    }
}
