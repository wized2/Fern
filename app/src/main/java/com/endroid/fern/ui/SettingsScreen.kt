package com.endroid.fern.ui

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.Role
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.endroid.fern.data.ThemeMode
import com.endroid.fern.monitor.ElevatedBackend
import com.endroid.fern.monitor.ElevatedStatus
import androidx.compose.runtime.LaunchedEffect
import com.endroid.fern.ui.theme.DefaultSeedColor
import com.endroid.fern.ui.theme.HexColor
import com.endroid.fern.ui.theme.PresetSeedColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SettingsContent(
    themeMode: ThemeMode,
    seedColorArgb: Int,
    onSeedColor: (Int) -> Unit,
    refreshMs: Int,
    keepScreenOn: Boolean,
    haptics: Boolean,
    pauseInBackground: Boolean,
    onThemeMode: (ThemeMode) -> Unit,
    onRefreshMs: (Int) -> Unit,
    onKeepScreenOn: (Boolean) -> Unit,
    onHaptics: (Boolean) -> Unit,
    onPauseInBackground: (Boolean) -> Unit,
    onClearHistory: () -> Unit,
    advancedMode: Boolean = false,
    elevatedStatus: ElevatedStatus = ElevatedStatus(ElevatedBackend.None, "Off", ""),
    onAdvancedMode: (Boolean) -> Unit = {},
    onRequestShizuku: () -> Unit = {},
    onRefreshElevated: () -> Unit = {},
    alertCpu: Int = 0,
    alertTemp: Int = 0,
    onAlertCpu: (Int) -> Unit = {},
    onAlertTemp: (Int) -> Unit = {},
    showTrends: Boolean = true,
    onShowTrends: (Boolean) -> Unit = {},
    compactHome: Boolean = false,
    onCompactHome: (Boolean) -> Unit = {},
    onAmoledDark: (Boolean) -> Unit = {},
    elevatedProfile: Int = 1,
    onElevatedProfile: (Int) -> Unit = {},
    elevatedIntervalSec: Int = 5,
    onElevatedInterval: (Int) -> Unit = {},
    alertRam: Int = 0,
    onAlertRam: (Int) -> Unit = {}
) {
    val ctx = LocalContext.current
    val localPrefs = remember { com.endroid.fern.data.Prefs(ctx) }
    var alertCpu by remember { mutableIntStateOf(localPrefs.alertCpuPercent) }
    var alertTemp by remember { mutableIntStateOf(localPrefs.alertTempC) }
    var alertBatLow by remember { mutableIntStateOf(localPrefs.alertBatteryLow) }
    var alertCharge by remember { mutableIntStateOf(localPrefs.alertChargeLimit) }
    var notifyAlerts by remember { mutableStateOf(localPrefs.notifyAlerts) }
    var backgroundHistory by remember { mutableStateOf(localPrefs.backgroundHistory) }
    val notifPermission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "Settings",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Theme",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                var expanded by remember { mutableStateOf(false) }
                val label = when (themeMode) {
                    ThemeMode.AUTO -> "Auto"
                    ThemeMode.LIGHT -> "Light"
                    ThemeMode.DARK -> "Dark"
                }
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    OutlinedTextField(
                        value = label,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Appearance") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        when (mode) {
                                            ThemeMode.AUTO -> "Auto"
                                            ThemeMode.LIGHT -> "Light"
                                            ThemeMode.DARK -> "Dark"
                                        }
                                    )
                                },
                                onClick = {
                                    onThemeMode(mode)
                                    expanded = false
                                }
                            )
                        }
                    }
                }
            }
        }

        LanguageCard()

        var showColorPicker by remember { mutableStateOf(false) }
        val seedColor = Color(seedColorArgb)
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "Color palette",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "Pick a seed color — Material colors are generated for the whole app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable(role = Role.Button, onClickLabel = "Change seed color") { showColorPicker = true }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(seedColor)
                            .border(2.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Seed color", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            "#%06X".format(seedColorArgb and 0xFFFFFF),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = { showColorPicker = true }) {
                        Text("Choose")
                    }
                }
                TextButton(
                    onClick = { onSeedColor(DefaultSeedColor.toArgb()) },
                    enabled = seedColorArgb != DefaultSeedColor.toArgb()
                ) {
                    Text("Reset to Fern green")
                }
            }
        }
        if (showColorPicker) {
            SeedColorPickerDialog(
                initial = seedColor,
                onDismiss = { showColorPicker = false },
                onConfirm = { c ->
                    onSeedColor(c.toArgb())
                    showColorPicker = false
                }
            )
        }
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    "Refresh every ${"%.1f".format(refreshMs / 1000f)} s",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                var slider by remember(refreshMs) { mutableStateOf(refreshMs.toFloat()) }
                Slider(
                    value = slider,
                    onValueChange = { slider = it },
                    onValueChangeFinished = { onRefreshMs(slider.toInt()) },
                    valueRange = 500f..5000f,
                    steps = 9
                )
            }
        }
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Keep screen on",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "While Fern is open",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = keepScreenOn, onCheckedChange = onKeepScreenOn, modifier = Modifier.semantics { contentDescription = "Keep screen on" })
            }
        }

        var amoledLocal by remember { mutableStateOf(localPrefs.amoledDark) }
        var compactLocal by remember { mutableStateOf(localPrefs.compactUi) }
        var trendsLocal by remember { mutableStateOf(localPrefs.showTrends) }
        var statsLocal by remember { mutableStateOf(localPrefs.showSessionStats) }
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "AMOLED black",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Pure black surfaces in dark theme",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = amoledLocal,
                        onCheckedChange = {
                            amoledLocal = it
                            localPrefs.amoledDark = it
                            onAmoledDark(it)
                        }
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Compact home",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Tighter metric cards and spacing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = compactLocal,
                        onCheckedChange = {
                            compactLocal = it
                            localPrefs.compactUi = it
                            onCompactHome(it)
                        }
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Live trends on Home",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "The scrubbable CPU, RAM, network and battery chart",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = trendsLocal,
                        onCheckedChange = {
                            trendsLocal = it
                            localPrefs.showTrends = it
                        },
                        modifier = Modifier.semantics { contentDescription = "Live trends on Home" }
                    )
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Session stats on Home",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Average CPU, average RAM and uptime chips",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = statsLocal,
                        onCheckedChange = {
                            statsLocal = it
                            localPrefs.showSessionStats = it
                        },
                        modifier = Modifier.semantics { contentDescription = "Session stats on Home" }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(500 to "0.5s", 1000 to "1s", 1500 to "1.5s", 2000 to "2s", 5000 to "5s").forEach { (ms, label) ->
                val selected = refreshMs == ms
                androidx.compose.material3.FilterChip(
                    selected = selected,
                    onClick = { onRefreshMs(ms) },
                    label = { Text(label) }
                )
            }
        }
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Haptic feedback", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Vibrate on manual refresh", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = haptics, onCheckedChange = onHaptics, modifier = Modifier.semantics { contentDescription = "Haptic feedback" })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Temperature in °F", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Show temperatures in Fahrenheit. Alerts and exports stay in °C", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = TempUnit.fahrenheit,
                        onCheckedChange = { TempUnit.fahrenheit = it; localPrefs.tempFahrenheit = it },
                        modifier = Modifier.semantics { contentDescription = "Show temperature in Fahrenheit" }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pause in background", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                        Text("Stop sampling when app is not visible", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = pauseInBackground, onCheckedChange = onPauseInBackground, modifier = Modifier.semantics { contentDescription = "Pause sampling in background" })
                }
                androidx.compose.material3.OutlinedButton(onClick = onClearHistory, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear sparkline history")
                }
            }
        }


        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Alerts", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                Text(
                    "Local only. Alerts show as a notification and are kept in the Alert log (More, then History). The same kind of alert repeats at most every 10 minutes.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text("CPU ≥ ${if (alertCpu == 0) "off" else "$alertCpu%"}", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 70, 85, 95).forEach { v ->
                        androidx.compose.material3.FilterChip(
                            selected = alertCpu == v,
                            onClick = { alertCpu = v; localPrefs.alertCpuPercent = v },
                            label = { Text(if (v == 0) "Off" else "$v%") }
                        )
                    }
                }
                Text("Battery temp alert (°C) ≥ ${if (alertTemp == 0) "off" else "${alertTemp}°C"}", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 40, 45, 50).forEach { v ->
                        androidx.compose.material3.FilterChip(
                            selected = alertTemp == v,
                            onClick = { alertTemp = v; localPrefs.alertTempC = v },
                            label = { Text(if (v == 0) "Off" else "${v}°") }
                        )
                    }
                }
                Text("Battery low (unplugged) ≤ ${if (alertBatLow == 0) "off" else "$alertBatLow%"}", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 10, 15, 20).forEach { v ->
                        androidx.compose.material3.FilterChip(
                            selected = alertBatLow == v,
                            onClick = { alertBatLow = v; localPrefs.alertBatteryLow = v },
                            label = { Text(if (v == 0) "Off" else "$v%") }
                        )
                    }
                }
                Text("Charging reminder: unplug at ${if (alertCharge == 0) "off" else "$alertCharge%"}", style = MaterialTheme.typography.labelLarge)
                Text(
                    "Staying between 20% and 80% is gentler on the battery over the years.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0, 80, 90, 95).forEach { v ->
                        androidx.compose.material3.FilterChip(
                            selected = alertCharge == v,
                            onClick = { alertCharge = v; localPrefs.alertChargeLimit = v },
                            label = { Text(if (v == 0) "Off" else "$v%") }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Notifications", modifier = Modifier.weight(1f))
                    Switch(
                        checked = notifyAlerts,
                        onCheckedChange = {
                            notifyAlerts = it
                            localPrefs.notifyAlerts = it
                            if (it && android.os.Build.VERSION.SDK_INT >= 33 &&
                                !com.endroid.fern.monitor.AlertNotifier.canNotify(ctx)
                            ) {
                                notifPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Record history in background")
                        Text(
                            "Saves battery, RAM and temperature about every 15 min while Fern is closed, so Trends covers the whole day. Alerts for those also work.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = backgroundHistory,
                        onCheckedChange = {
                            backgroundHistory = it
                            localPrefs.backgroundHistory = it
                            com.endroid.fern.monitor.TrendJobService.sync(ctx)
                        }
                    )
                }
            }
        }

        // --- Advanced mode (Shizuku / Root) ---
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            shape = MaterialTheme.shapes.extraLarge,
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Advanced mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Optional Shizuku or root for thermal zones, per-app memory, force-stop",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(checked = advancedMode, onCheckedChange = onAdvancedMode, modifier = Modifier.semantics { contentDescription = "Advanced mode with Shizuku or root" })
                }
                if (advancedMode) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (elevatedStatus.backend != ElevatedBackend.None)
                                Icons.Default.VerifiedUser else Icons.Default.Security,
                            contentDescription = null,
                            tint = if (elevatedStatus.backend != ElevatedBackend.None)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.size(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                elevatedStatus.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                elevatedStatus.detail,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRequestShizuku,
                            enabled = elevatedStatus.backend == ElevatedBackend.None,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                if (elevatedStatus.backend != ElevatedBackend.None) "Granted"
                                else "Grant Shizuku"
                            )
                        }
                        OutlinedButton(
                            onClick = onRefreshElevated,
                            modifier = Modifier.weight(1f)
                        ) { Text("Refresh") }
                    }
                    Text(
                        "Shizuku is recommended (no full root). Install the Shizuku app, start it, then grant Fern. Root works if su is available. Fern never enables this without your switch above.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )
                    if (advancedMode) {
                        Text(
                            "Elevated load (lower = less lag)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0 to "Lite", 1 to "Balanced", 2 to "Full").forEach { (v, label) ->
                                FilterChip(
                                    selected = elevatedProfile == v,
                                    onClick = { onElevatedProfile(v) },
                                    label = { Text(label) }
                                )
                            }
                        }
                        Text(
                            "Shell interval: ${elevatedIntervalSec}s",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = elevatedIntervalSec.toFloat(),
                            onValueChange = { onElevatedInterval(it.toInt()) },
                            valueRange = 3f..15f,
                            steps = 11
                        )
                        Text(
                            "Lite rotates light reads only. Balanced spreads per-app CPU/RAM across ticks. Full is more frequent but still staggered — never all dumpsys at once.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline
                        )
                    }
                }
            }
        }


    }
}

@Composable
internal fun SeedColorPickerDialog(
    initial: Color,
    onDismiss: () -> Unit,
    onConfirm: (Color) -> Unit
) {
    var hue by remember {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(initial.toArgb(), hsv)
        mutableStateOf(hsv[0])
    }
    var sat by remember {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(initial.toArgb(), hsv)
        mutableStateOf(hsv[1].coerceIn(0.25f, 1f))
    }
    var value by remember {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(initial.toArgb(), hsv)
        mutableStateOf(hsv[2].coerceIn(0.25f, 1f))
    }
    val preview = Color(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    var hex by remember { mutableStateOf(HexColor.format(initial.toArgb())) }
    // Set while the change came from typing a hex code, so the text is not rewritten under the cursor.
    val typed = remember { booleanArrayOf(false) }
    LaunchedEffect(hue, sat, value) {
        if (typed[0]) typed[0] = false else hex = HexColor.format(preview.toArgb())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose seed color") },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .background(preview)
                        .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
                )
                OutlinedTextField(
                    value = hex,
                    onValueChange = { t ->
                        hex = t.take(9)
                        HexColor.parse(hex)?.let { argb ->
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(argb, hsv)
                            typed[0] = true
                            hue = hsv[0]
                            sat = hsv[1].coerceIn(0.15f, 1f)
                            value = hsv[2].coerceIn(0.2f, 1f)
                        }
                    },
                    label = { Text("Hex color") },
                    placeholder = { Text("#1B7A3D") },
                    singleLine = true,
                    isError = hex.isNotBlank() && HexColor.parse(hex) == null,
                    supportingText = {
                        Text(
                            if (hex.isNotBlank() && HexColor.parse(hex) == null) "Use 6 digits, like #1B7A3D"
                            else "Very pale or very dark colors are adjusted to stay readable"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Presets", style = MaterialTheme.typography.labelLarge)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(6),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(168.dp)
                ) {
                    items(PresetSeedColors) { c ->
                        val isPicked = (c.toArgb() and 0xFFFFFF) == (preview.toArgb() and 0xFFFFFF)
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(CircleShape)
                                .background(c)
                                .border(
                                    if (isPicked) 3.dp else 1.dp,
                                    if (isPicked) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline,
                                    CircleShape
                                )
                                .semantics {
                                    contentDescription = "Preset color #%06X".format(c.toArgb() and 0xFFFFFF)
                                    this.selected = isPicked
                                }
                                .clickable(role = Role.Button) {
                                    val hsv = FloatArray(3)
                                    android.graphics.Color.colorToHSV(c.toArgb(), hsv)
                                    hue = hsv[0]
                                    sat = hsv[1].coerceIn(0.25f, 1f)
                                    value = hsv[2].coerceIn(0.25f, 1f)
                                }
                        )
                    }
                }
                Text("Hue", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = hue,
                    modifier = Modifier.semantics { contentDescription = "Hue" },
                    onValueChange = { hue = it },
                    valueRange = 0f..360f
                )
                Text("Saturation", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = sat,
                    modifier = Modifier.semantics { contentDescription = "Saturation" },
                    onValueChange = { sat = it },
                    valueRange = 0.15f..1f
                )
                Text("Brightness", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = value,
                    modifier = Modifier.semantics { contentDescription = "Brightness" },
                    onValueChange = { value = it },
                    valueRange = 0.2f..1f
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(preview) }) { Text("Apply") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
