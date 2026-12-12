package com.endroid.fern.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.endroid.fern.monitor.OsInfo
import com.endroid.fern.monitor.OsInfoReader
import com.endroid.fern.monitor.SystemSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun yesNo(v: Boolean?): String = when (v) {
    true -> "Yes"
    false -> "No"
    null -> "Not reported"
}

@Composable
private fun SubHeading(text: String) {
    Spacer(Modifier.height(8.dp))
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary
    )
}

/** Android version, build, updates, boot security and runtime, grouped in one card. */
@Composable
internal fun OsSection(s: SystemSnapshot, index: Int) {
    val ctx = LocalContext.current
    val info by produceState<OsInfo?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { OsInfoReader.read(ctx) }.getOrNull() }
    }
    DetailSection(
        icon = Icons.Default.Android, title = "Operating system", index = index, startOpen = false,
        summary = "${s.androidVersion} · patch ${s.securityPatch.ifBlank { "unknown" }}"
    ) {
        var more by rememberSaveable { mutableStateOf(false) }
        val os = info
        SpecRow("Android", os?.versionName ?: "${s.androidVersion} (API ${s.sdkInt})")
        SpecRow("Security patch", s.securityPatch.ifBlank { "—" })
        SpecRow("Kernel", s.kernelVersion)
        if (os == null) return@DetailSection
        SpecRow("Build", os.build)
        SpecRow("Build date", os.buildDate)
        SpecRow("Architecture", os.architecture)
        SpecRow("Instruction sets", os.instructionSets.joinToString("\n"))
        androidx.compose.material3.TextButton(onClick = { more = !more }) {
            Text(if (more) "Hide updates, security and runtime" else "Updates, security and runtime")
        }
        if (!more) return@DetailSection
        SpecRow("Fingerprint", s.buildFingerprint)

        SubHeading("Updates")
        os.initialRelease?.let { SpecRow("Initial release", it) }
        SpecRow("Project Treble", yesNo(os.treble))
        SpecRow("Project Mainline", yesNo(os.mainline))
        SpecRow("Dynamic partitions", yesNo(os.dynamicPartitions))
        SpecRow("Seamless updates", yesNo(os.seamlessUpdates))

        SubHeading("Security")
        SpecRow("Verified boot", os.verifiedBoot ?: "Not reported")
        os.avbVersion?.let { SpecRow("AVB version", it) }
        os.verity?.let { SpecRow("dm-verity", it) }
        SpecRow(
            "Bootloader",
            when (os.bootloaderLocked) { true -> "Locked"; false -> "Unlocked"; null -> "Not reported" }
        )
        SpecRow("Root (su binary)", if (os.suFound) "Found" else "Not found")

        SubHeading("Runtime")
        os.playServices?.let { SpecRow("Google Play services", it) }
        SpecRow("Java VM", os.javaVm)

        SubHeading("Environment")
        SpecRow("Language", s.localeTag)
        SpecRow("Time zone", s.timeZoneId)
        SpecRow("USB debugging", yesNo(os.usbDebugging))
        SpecRow("Developer options", yesNo(os.developerOptions))
        SpecRow("Uptime", os.uptime)
        SpecRow("Deep sleep", os.deepSleep)
    }
}
