package com.endroid.fern.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

internal fun formatMb(mb: Long): String {
    return if (mb >= 1024) String.format("%.2f GB", mb / 1024.0) else "$mb MB"
}

internal fun formatRate(kbps: Float): String {
    return when {
        kbps >= 1024f * 1024f -> String.format("%.2f GB/s", kbps / (1024f * 1024f))
        kbps >= 1024f -> String.format("%.1f MB/s", kbps / 1024f)
        kbps >= 1f -> String.format("%.0f KB/s", kbps)
        else -> String.format("%.1f KB/s", kbps)
    }
}

internal fun formatMhz(mhz: Int): String {
    return if (mhz >= 1000) String.format("%.2f GHz", mhz / 1000.0) else "$mhz MHz"
}

internal fun relativeTime(deltaMs: Long): String {
    val s = (deltaMs / 1000).coerceAtLeast(0)
    return when {
        s < 60 -> "${s}s"
        s < 3600 -> "${s / 60} min"
        s < 86400 -> String.format("%.1f h", s / 3600.0)
        else -> "${s / 86400} d"
    }
}

internal fun formatMinutes(minutes: Int): String {
    val m = minutes.coerceAtLeast(0)
    return if (m < 60) "$m min" else "${m / 60} h ${m % 60} min"
}

internal fun formatDuration(ms: Long): String {
    val s = (ms / 1000).coerceAtLeast(0)
    return when {
        s < 60 -> "${s}s"
        s < 3600 -> "${s / 60} min"
        else -> String.format("%.1f h", s / 3600.0)
    }
}
