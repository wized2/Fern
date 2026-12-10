package com.endroid.fern.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.SignalWifiOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.ui.graphics.vector.ImageVector

internal fun networkIcon(label: String): ImageVector = when {
    label == "Offline" -> Icons.Default.SignalWifiOff
    label.startsWith("Wi") -> Icons.Default.Wifi
    label == "Mobile" -> Icons.Default.SignalCellularAlt
    else -> Icons.Default.Public
}
