package com.endroid.fern.ui

import android.content.pm.PackageManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private data class Feature(val label: String, val key: String)

private val connectivity = listOf(
    Feature("Wi-Fi", PackageManager.FEATURE_WIFI),
    Feature("Wi-Fi Direct", PackageManager.FEATURE_WIFI_DIRECT),
    Feature("Bluetooth", PackageManager.FEATURE_BLUETOOTH),
    Feature("Bluetooth LE", PackageManager.FEATURE_BLUETOOTH_LE),
    Feature("NFC", PackageManager.FEATURE_NFC),
    Feature("NFC card emulation", PackageManager.FEATURE_NFC_HOST_CARD_EMULATION),
    Feature("UWB", "android.hardware.uwb"),
    Feature("GPS", PackageManager.FEATURE_LOCATION_GPS),
    Feature("Mobile network", PackageManager.FEATURE_TELEPHONY),
    Feature("USB host", PackageManager.FEATURE_USB_HOST),
    Feature("USB accessory", PackageManager.FEATURE_USB_ACCESSORY)
)

private val inputAndSecurity = listOf(
    Feature("Fingerprint", PackageManager.FEATURE_FINGERPRINT),
    Feature("Face unlock", "android.hardware.biometrics.face"),
    Feature("Infrared transmitter", PackageManager.FEATURE_CONSUMER_IR)
)

private val audio = listOf(
    Feature("Low-latency audio", PackageManager.FEATURE_AUDIO_LOW_LATENCY),
    Feature("Pro audio", PackageManager.FEATURE_AUDIO_PRO),
    Feature("MIDI", PackageManager.FEATURE_MIDI)
)

@Composable
private fun FeatureRow(label: String, present: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Icon(
            if (present) Icons.Default.Check else Icons.Default.Close,
            contentDescription = if (present) "Yes" else "No",
            tint = if (present) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(18.dp)
        )
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (present) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GroupTitle(text: String) {
    Spacer(Modifier.height(6.dp))
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface
    )
}

/** What the hardware supports, as ticks and crosses. Folded by default with the supported ones in the summary. */
@Composable
internal fun FeaturesSection(index: Int) {
    val pm = LocalContext.current.packageManager
    val has = remember {
        (connectivity + inputAndSecurity + audio).associate { f ->
            f.key to runCatching { pm.hasSystemFeature(f.key) }.getOrDefault(false)
        }
    }
    val highlights = listOf("NFC", "Bluetooth LE", "GPS", "Fingerprint", "UWB", "Infrared transmitter")
    val summary = (connectivity + inputAndSecurity)
        .filter { it.label in highlights && has[it.key] == true }
        .joinToString(", ") { it.label }
        .ifEmpty { "${has.count { it.value }} of ${has.size} supported" }
    DetailSection(
        icon = Icons.Default.Hub,
        title = "Connectivity & features",
        index = index,
        summary = summary,
        startOpen = false
    ) {
        GroupTitle("Connectivity")
        connectivity.forEach { FeatureRow(it.label, has[it.key] == true) }
        GroupTitle("Security and input")
        inputAndSecurity.forEach { FeatureRow(it.label, has[it.key] == true) }
        GroupTitle("Audio")
        audio.forEach { FeatureRow(it.label, has[it.key] == true) }
    }
}
