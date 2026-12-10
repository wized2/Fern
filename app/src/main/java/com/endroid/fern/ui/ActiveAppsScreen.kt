package com.endroid.fern.ui

import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.semantics.Role
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.withContext
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.endroid.fern.monitor.ActiveApp
import com.endroid.fern.monitor.ActiveAppsRepository
import com.endroid.fern.monitor.ActiveWindow
import com.endroid.fern.monitor.AppState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class AppSort { Recent, Cpu, Ram }

@Composable
internal fun ActiveAppsContent(
    haptics: Boolean,
    advancedMode: Boolean = false,
    elevated: Boolean = false,
    shellOk: Boolean = false,
    rssByPackage: Map<String, Long> = emptyMap(),
    cpuByPackage: Map<String, Float> = emptyMap(),
    processCount: Int = 0,
    onForceStop: suspend (String) -> Boolean = { false },
    onRefreshElevated: () -> Unit = {}
) {
    val context = LocalContext.current
    val repo = remember { ActiveAppsRepository(context) }
    var hasAccess by remember { mutableStateOf(repo.hasUsageAccess()) }
    var window by remember { mutableStateOf(ActiveWindow.HOUR_1) }
    var showSystem by remember { mutableStateOf(false) }
    var sort by remember { mutableStateOf(AppSort.Recent) }
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf<List<ActiveApp>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var loadJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val haptic = LocalHapticFeedback.current

    fun refresh() {
        hasAccess = repo.hasUsageAccess()
        if (!hasAccess) {
            apps = emptyList()
            return
        }
        loadJob?.cancel()
        loadJob = scope.launch {
            loading = true
            apps = runCatching { repo.load(window, showSystem) }.getOrElse { emptyList() }
            loading = false
        }
    }

    // Re-check permission when returning from system settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    LaunchedEffect(window, showSystem) { refresh() }

    // Auto-refresh while visible
    LaunchedEffect(hasAccess, window, showSystem, lifecycleOwner) {
        if (!hasAccess) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                kotlinx.coroutines.delay(5_000)
                apps = runCatching { repo.load(window, showSystem) }.getOrElse { apps }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Active Apps",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "Recently in the foreground",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (advancedMode && elevated) {
                TextButton(onClick = onRefreshElevated) {
                    Text("Refresh")
                }
            }
        }
        if (advancedMode && elevated) {
            Text(
                if (shellOk)
                    "Shell OK · ${cpuByPackage.size} CPU · ${rssByPackage.size} RAM" +
                        if (processCount > 0) " · $processCount procs" else ""
                else
                    "Shell warming up — tap Refresh",
                style = MaterialTheme.typography.labelSmall,
                color = if (shellOk) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error
            )
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search apps") },
            placeholder = { Text("Name or package") }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(AppSort.Recent to "Recent", AppSort.Cpu to "CPU", AppSort.Ram to "RAM").forEach { (s, label) ->
                FilterChip(
                    selected = sort == s,
                    onClick = { sort = s },
                    enabled = s == AppSort.Recent || (advancedMode && elevated),
                    label = { Text(label) }
                )
            }
        }
        Spacer(modifier = Modifier.size(12.dp))

        if (!hasAccess) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                shape = MaterialTheme.shapes.extraLarge,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Usage access needed",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Fern can show which apps were recently active. Everything stays on this device — nothing is uploaded. Grant Usage access to enable this list.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open Usage access")
                    }
                }
            }
            return
        }

        // Time window chips
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ActiveWindow.entries.forEach { w ->
                FilterChip(
                    selected = window == w,
                    onClick = {
                        if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        window = w
                    },
                    label = { Text(w.label) }
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "System apps",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Switch(checked = showSystem, onCheckedChange = {
                if (haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                showSystem = it
            })
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (apps.isEmpty() && !loading) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Icons.Default.Apps,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(40.dp),
                )
                Text(
                    "No apps to show yet",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    if (advancedMode) {
                        "No recent activity in this window. Pull refresh or open apps, then return here."
                    } else {
                        "Usage access shows recent apps. Enable Advanced mode (Shizuku/root) for per-app CPU and RAM."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val displayApps = remember(apps, sort, rssByPackage, cpuByPackage, query) {
                val q = query.trim().lowercase()
                val base = if (q.isEmpty()) apps else apps.filter {
                    it.packageName.lowercase().contains(q) ||
                        it.label.lowercase().contains(q)
                }
                when (sort) {
                    AppSort.Recent -> base
                    AppSort.Cpu -> base.sortedByDescending { lookupFloat(cpuByPackage, it.packageName) ?: -1f }
                    AppSort.Ram -> base.sortedByDescending { lookupLong(rssByPackage, it.packageName) ?: -1L }
                }
            }
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(displayApps, key = { it.packageName }) { app ->
                    val rss = lookupLong(rssByPackage, app.packageName)
                    val cpuPct = lookupFloat(cpuByPackage, app.packageName)
                    Box(Modifier.animateItem()) {
                    ActiveAppRow(
                        app = app,
                        rssKb = if (advancedMode && elevated) rss else null,
                        cpuPercent = if (advancedMode && elevated) cpuPct else null,
                        canForceStop = advancedMode && elevated,
                        onOpenInfo = {
                            runCatching {
                                val uri = Uri.parse("package:${app.packageName}")
                                context.startActivity(
                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri)
                                )
                            }
                        },
                        onForceStop = {
                            scope.launch {
                                val ok = onForceStop(app.packageName)
                                if (ok) refresh()
                            }
                        }
                    )
                    }
                }
                item {
                    Text(
                        if (advancedMode && elevated)
                            "Elevated: RAM on ${rssByPackage.size} apps · CPU on ${cpuByPackage.size} apps. Tap Refresh for latest. Stop uses Shizuku."
                        else
                            "Android doesn't allow normal apps to see other apps' CPU or RAM. Enable Advanced mode (Shizuku) in Settings.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

internal fun lookupLong(map: Map<String, Long>, pkg: String): Long? {
    map[pkg]?.let { return it }
    var best: Long? = null
    for ((k, v) in map) {
        if (k == pkg || k.startsWith("$pkg:")) {
            best = maxOf(best ?: 0L, v)
        }
    }
    return best
}

internal fun lookupFloat(map: Map<String, Float>, pkg: String): Float? {
    map[pkg]?.let { return it }
    var best: Float? = null
    for ((k, v) in map) {
        if (k == pkg || k.startsWith("$pkg:")) {
            best = maxOf(best ?: 0f, v)
        }
    }
    return best
}

@Composable
internal fun ActiveAppRow(
    app: ActiveApp,
    rssKb: Long? = null,
    cpuPercent: Float? = null,
    canForceStop: Boolean = false,
    onOpenInfo: () -> Unit,
    onForceStop: () -> Unit = {}
) {
    val context = LocalContext.current
    val iconPainter by produceState<BitmapPainter?>(initialValue = null, app.packageName) {
        value = withContext(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val d = context.packageManager.getApplicationIcon(app.packageName)
                BitmapPainter(d.toBitmap(96, 96).asImageBitmap())
            } catch (_: Exception) {
                null
            }
        }
    }
    val now = System.currentTimeMillis()
    val ago = relativeTime(now - app.lastUsedMs)
    val fg = formatDuration(app.foregroundTimeMs)
    val memLabel = rssKb?.let {
        if (it >= 1024) String.format("%.1f MB", it / 1024.0) else "$it KB"
    }
    val cpuLabel = cpuPercent?.let { String.format("%.1f%% CPU", it) }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenInfo)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val icon = iconPainter
            if (icon != null) {
                Image(
                    painter = icon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            MaterialTheme.shapes.medium
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Apps, contentDescription = "Apps", tint = MaterialTheme.colorScheme.primary)
                }
            }
            Spacer(modifier = Modifier.size(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        app.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (app.state == AppState.FOREGROUND) {
                        Spacer(modifier = Modifier.size(8.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Text(
                                "Active now",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    buildString {
                        append("Used $ago · Foreground $fg")
                        if (memLabel != null) append(" · $memLabel")
                        if (cpuLabel != null) append(" · $cpuLabel")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (canForceStop) {
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    "Stop",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .clickable(role = Role.Button, onClick = onForceStop)
                        .padding(8.dp)
                        .minimumInteractiveComponentSize()
                )
            }
        }
    }
}
