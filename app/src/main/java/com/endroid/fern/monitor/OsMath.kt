package com.endroid.fern.monitor

import java.util.Locale

/** Pure helpers for the operating system details. No Android types, so they run in JVM tests. */
object OsMath {

    /** "Android 12 (Snow Cone)" style name for an API level; falls back to the API number. */
    fun versionName(sdk: Int): String = when (sdk) {
        26 -> "Android 8.0 (Oreo)"
        27 -> "Android 8.1 (Oreo)"
        28 -> "Android 9 (Pie)"
        29 -> "Android 10 (Quince Tart)"
        30 -> "Android 11 (Red Velvet Cake)"
        31 -> "Android 12 (Snow Cone)"
        32 -> "Android 12L (Snow Cone v2)"
        33 -> "Android 13 (Tiramisu)"
        34 -> "Android 14 (Upside Down Cake)"
        35 -> "Android 15 (Vanilla Ice Cream)"
        36 -> "Android 16 (Baklava)"
        in 1..25 -> "Android (API $sdk)"
        else -> "API $sdk"
    }

    /** Parses `getprop` output (`[key]: [value]` per line) into a map. */
    fun parseGetprop(text: String): Map<String, String> {
        val out = HashMap<String, String>()
        for (line in text.lineSequence()) {
            val t = line.trim()
            if (!t.startsWith("[")) continue
            val sep = t.indexOf("]: [")
            if (sep < 1 || !t.endsWith("]")) continue
            out[t.substring(1, sep)] = t.substring(sep + 4, t.length - 1)
        }
        return out
    }

    /** True for the usual truthy property spellings. */
    fun isTrue(value: String?): Boolean? = when (value?.trim()?.lowercase()) {
        null, "" -> null
        "true", "1", "yes", "on" -> true
        "false", "0", "no", "off" -> false
        else -> null
    }

    /** Bootloader state from the boot properties; null when the device does not say. */
    fun bootloaderLocked(props: Map<String, String>): Boolean? {
        props["ro.boot.vbmeta.device_state"]?.let {
            return when (it.lowercase()) { "locked" -> true; "unlocked" -> false; else -> null }
        }
        return isTrue(props["ro.boot.flash.locked"])
    }

    /** "Green", "Yellow", "Orange" or "Red" from `ro.boot.verifiedbootstate`. */
    fun verifiedBootState(raw: String?): String? =
        raw?.takeIf { it.isNotBlank() }?.lowercase()?.replaceFirstChar { it.uppercase() }

    /** Share of the time since boot that the device spent in deep sleep, 0 to 100. */
    fun deepSleepPercent(elapsedMs: Long, uptimeMs: Long): Int {
        if (elapsedMs <= 0L) return 0
        val asleep = (elapsedMs - uptimeMs).coerceIn(0L, elapsedMs)
        return (asleep * 100.0 / elapsedMs).toInt()
    }

    /** "7d 1h 21m" for a duration; seconds only below a minute. */
    fun duration(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val d = total / 86_400
        val h = (total % 86_400) / 3_600
        val m = (total % 3_600) / 60
        val s = total % 60
        return when {
            d > 0 -> String.format(Locale.US, "%dd %dh %dm", d, h, m)
            h > 0 -> String.format(Locale.US, "%dh %dm", h, m)
            m > 0 -> String.format(Locale.US, "%dm %ds", m, s)
            else -> "${s}s"
        }
    }

    /** "aarch64 (64-bit)" from the ABI list. */
    fun architecture(abis: List<String>): String {
        val first = abis.firstOrNull() ?: return "Unknown"
        return when {
            first.startsWith("arm64") -> "aarch64 (64-bit)"
            first.startsWith("armeabi") -> "ARM (32-bit)"
            first.startsWith("x86_64") -> "x86_64 (64-bit)"
            first.startsWith("x86") -> "x86 (32-bit)"
            else -> first
        }
    }
}
