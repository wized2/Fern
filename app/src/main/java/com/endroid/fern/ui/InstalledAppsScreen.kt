@file:Suppress("DEPRECATION")

package com.endroid.fern.ui

import androidx.compose.ui.res.stringResource
import com.endroid.fern.R
import androidx.compose.ui.semantics.Role
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.endroid.fern.monitor.AppEntry
import com.endroid.fern.monitor.AppFilter
import com.endroid.fern.monitor.AppMath
import com.endroid.fern.monitor.AppSort
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Date

private val AppFilter.label: Int
    get() = when (this) {
        AppFilter.User -> R.string.apps_filter_user
        AppFilter.System -> R.string.apps_filter_system
        AppFilter.All -> R.string.apps_filter_all
        AppFilter.Disabled -> R.string.apps_filter_disabled
    }

private val AppSort.label: Int
    get() = when (this) {
        AppSort.Name -> R.string.apps_sort_name
        AppSort.Size -> R.string.apps_sort_size
        AppSort.Installed -> R.string.apps_sort_installed
        AppSort.Updated -> R.string.apps_sort_updated
    }

private fun loadApps(pm: PackageManager): List<AppEntry> =
    pm.getInstalledPackages(0).mapNotNull { p ->
        val ai = p.applicationInfo ?: return@mapNotNull null
        AppEntry(
            label = runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(p.packageName),
            pkg = p.packageName,
            system = (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
            enabled = ai.enabled,
            versionName = p.versionName ?: "",
            installTime = p.firstInstallTime,
            updateTime = p.lastUpdateTime,
            sizeBytes = runCatching { File(ai.sourceDir).length() }.getOrDefault(0L),
        )
    }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InstalledAppsContent() {
    val ctx = LocalContext.current
    val pm = ctx.packageManager
    val apps by produceState<List<AppEntry>?>(null) { value = withContext(Dispatchers.IO) { loadApps(pm) } }
    var filter by remember { mutableStateOf(AppFilter.User) }
    var sort by remember { mutableStateOf(AppSort.Name) }
    var query by remember { mutableStateOf("") }
    var open by remember { mutableStateOf<AppEntry?>(null) }
    val scope = rememberCoroutineScope()

    val all = apps
    if (all == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(stringResource(R.string.apps_loading)) }
        return
    }
    val shown = remember(all, filter, sort, query) { AppMath.filterSort(all, filter, sort, query) }

    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.apps_summary, all.size, all.count { !it.system }, all.count { it.system }),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                enabled = shown.isNotEmpty(),
                onClick = {
                    scope.launch {
                        val uri = withContext(Dispatchers.IO) { ShareFile.write(ctx, "fern-apps.csv", AppMath.csv(shown)) }
                        if (uri != null) ShareFile.share(ctx, uri, "text/csv", "fern-apps.csv", ctx.getString(R.string.apps_export_chooser))
                        else Toast.makeText(ctx, R.string.export_failed, Toast.LENGTH_SHORT).show()
                    }
                }
            ) { Text(stringResource(R.string.apps_export)) }
        }
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.apps_search)) },
            placeholder = { Text(stringResource(R.string.apps_search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        // One line each; they scroll sideways on a narrow screen instead of wrapping a label like "Updated".
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppFilter.values().forEach { f ->
                FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(stringResource(f.label), maxLines = 1, softWrap = false) })
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.apps_sort), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            AppSort.values().forEach { s ->
                FilterChip(selected = sort == s, onClick = { sort = s }, label = { Text(stringResource(s.label), maxLines = 1, softWrap = false) })
            }
        }
        if (shown.isEmpty()) {
            Text(
                stringResource(R.string.apps_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 16.dp)
            )
        }
        LazyColumn(Modifier.fillMaxSize()) {
            items(shown, key = { it.pkg }) { a ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Show details") { open = a }.padding(vertical = 10.dp)
                ) {
                    AppIcon(a.pkg, 40)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(a.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            a.pkg,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        AppMath.formatSize(a.sizeBytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
            }
        }
    }

    open?.let { a ->
        ModalBottomSheet(onDismissRequest = { open = null }) { AppDetail(a) }
    }
}

@Composable
private fun AppIcon(pkg: String, dp: Int) {
    val pm = LocalContext.current.packageManager
    val icon by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null, pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching { pm.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }
    }
    Box(Modifier.size(dp.dp)) {
        icon?.let { Image(BitmapPainter(it), null, Modifier.size(dp.dp)) }
    }
}

private fun date(ctx: Context, t: Long): String =
    if (t <= 0) "Unknown" else DateFormat.getMediumDateFormat(ctx).format(Date(t)) + " " + DateFormat.getTimeFormat(ctx).format(Date(t))

@Composable
private fun AppDetail(a: AppEntry) {
    val ctx = LocalContext.current
    val pm = ctx.packageManager
    val info by produceState<PackageInfo?>(null, a.pkg) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                var flags = PackageManager.GET_PERMISSIONS
                flags = flags or if (Build.VERSION.SDK_INT >= 28) PackageManager.GET_SIGNING_CERTIFICATES
                else PackageManager.GET_SIGNATURES
                pm.getPackageInfo(a.pkg, flags)
            }.getOrNull()
        }
    }
    val p = info
    val ai = p?.applicationInfo
    val installer = remember(a.pkg) {
        runCatching {
            if (Build.VERSION.SDK_INT >= 30) pm.getInstallSourceInfo(a.pkg).installingPackageName
            else pm.getInstallerPackageName(a.pkg)
        }.getOrNull()
    }
    val cert = remember(p) {
        runCatching {
            val sig = if (Build.VERSION.SDK_INT >= 28) p?.signingInfo?.apkContentsSigners?.firstOrNull()
            else p?.signatures?.firstOrNull()
            sig?.let {
                java.security.MessageDigest.getInstance("SHA-256").digest(it.toByteArray())
                    .joinToString("") { b -> "%02x".format(b) }.take(32)
            }
        }.getOrNull()
    }
    val perms = p?.requestedPermissions?.map { AppMath.permissionShort(it) }?.sorted().orEmpty()

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AppIcon(a.pkg, 48)
            Column(Modifier.padding(start = 12.dp)) {
                Text(a.label, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(a.pkg, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Line("Type", (if (a.system) "System app" else "User app") + if (!a.enabled) ", disabled" else "")
        Line("Version", a.versionName.ifBlank { "Unknown" } + if (p != null) " (${if (Build.VERSION.SDK_INT >= 28) p.longVersionCode else p.versionCode.toLong()})" else "")
        if (ai != null) {
            Line("Target SDK", "API ${ai.targetSdkVersion}")
            if (Build.VERSION.SDK_INT >= 24) Line("Min SDK", "API ${ai.minSdkVersion}")
        }
        Line("Installed", date(ctx, a.installTime))
        Line("Updated", date(ctx, a.updateTime))
        Line("Installed by", AppMath.installerLabel(installer))
        Line("APK size", AppMath.formatSize(a.sizeBytes))
        if (ai != null) {
            Line("APK path", ai.sourceDir)
            Line("Data folder", ai.dataDir)
        }
        if (cert != null) Line("Signing cert", cert)
        Line("Permissions", if (perms.isEmpty()) "None requested" else "${perms.size} requested")
        perms.take(40).forEach {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (perms.size > 40) Text("and ${perms.size - 40} more", style = MaterialTheme.typography.bodySmall)

        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                ctx.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", a.pkg, null))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }) { Text("App info") }
            val launch = remember(a.pkg) { pm.getLaunchIntentForPackage(a.pkg) }
            if (launch != null) OutlinedButton(onClick = { ctx.startActivity(launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }) { Text("Open") }
            OutlinedButton(onClick = {
                (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
                    .setPrimaryClip(ClipData.newPlainText("Package id", a.pkg))
            }) { Text("Copy id") }
        }
    }
}
