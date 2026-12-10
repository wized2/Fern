package com.endroid.fern.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.endroid.fern.monitor.SystemSnapshot

internal fun networkIcon(label: String): ImageVector = when {
    label == "Offline" -> Icons.Default.SignalWifiOff
    label.startsWith("Wi") -> Icons.Default.Wifi
    label == "Mobile" -> Icons.Default.SignalCellularAlt
    else -> Icons.Default.Public
}

/** Home card for the active connection: type, Wi-Fi name or carrier, and live speed. Opens the network details. */
@Composable
internal fun NetworkCard(s: SystemSnapshot, onClick: () -> Unit) {
    val offline = s.networkLabel == "Offline"
    val detail = buildString {
        append(s.networkLabel)
        s.networkName?.let { append(" · "); append(it) }
        if (!offline) {
            append(" · ")
            append(formatRate(s.networkKBps))
        }
    }
    TapCard(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Network $detail" }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    networkIcon(s.networkLabel),
                    contentDescription = null,
                    tint = if (offline) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(
                    "Network",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                DetailChevron()
            }
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
