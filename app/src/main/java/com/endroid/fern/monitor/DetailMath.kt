package com.endroid.fern.monitor

/**
 * Pure helpers behind the metric detail sheets (battery, storage, RAM, network).
 * No Android types, so they are unit tested on the JVM.
 */
object DetailMath {

    /** Parses `/proc/meminfo` text into name -> kB. Lines that do not parse are skipped. */
    fun parseMeminfo(text: String): Map<String, Long> {
        val out = HashMap<String, Long>()
        for (line in text.lineSequence()) {
            val i = line.indexOf(':')
            if (i <= 0) continue
            val num = line.substring(i + 1).trim().substringBefore(' ').toLongOrNull() ?: continue
            out[line.substring(0, i).trim()] = num
        }
        return out
    }

    /** Filesystem type of [mountPoint] from `/proc/mounts` text, or null when it is not listed. */
    fun fsTypeFor(mounts: String, mountPoint: String): String? {
        for (line in mounts.lineSequence()) {
            val parts = line.split(' ')
            if (parts.size >= 3 && parts[1] == mountPoint) return parts[2]
        }
        return null
    }

    /**
     * Wi-Fi name as shown to people: quotes removed, and null when Android is hiding it
     * (no location permission, location switched off) or reports nothing useful.
     */
    fun cleanSsid(raw: String?): String? {
        val s = raw?.trim()?.removeSurrounding("\"") ?: return null
        if (s.isBlank() || s.equals("<unknown ssid>", ignoreCase = true) || s == "0x") return null
        return s
    }

    fun wifiBand(freqMhz: Int?): String? = when (freqMhz) {
        null -> null
        in 2400..2500 -> "2.4 GHz"
        in 4900..5924 -> "5 GHz"
        in 5925..7125 -> "6 GHz"
        else -> null
    }

    /** Plain-language signal quality from RSSI in dBm. */
    fun signalLabel(rssiDbm: Int): String = when {
        rssiDbm >= -50 -> "Excellent"
        rssiDbm >= -60 -> "Good"
        rssiDbm >= -70 -> "Fair"
        else -> "Weak"
    }

    /** Marketing name for a `WifiInfo.getWifiStandard()` code (Android 11+); null when unknown. */
    fun wifiStandard(code: Int, freqMhz: Int?): String? = when (code) {
        1 -> "Legacy (802.11a/b/g)"
        4 -> "Wi‑Fi 4"
        5 -> "Wi‑Fi 5"
        6 -> if (freqMhz != null && freqMhz in 5925..7125) "Wi‑Fi 6E" else "Wi‑Fi 6"
        7 -> "WiGig"
        8 -> "Wi‑Fi 7"
        else -> null
    }

    /** Cellular generation from a `TelephonyManager` network-type constant; null for unknown (0). */
    fun cellGeneration(type: Int): String? = when (type) {
        1, 2, 4, 7, 11, 16 -> "2G"
        3, 5, 6, 8, 9, 10, 12, 14, 15, 17 -> "3G"
        13 -> "4G (LTE)"
        18 -> "Wi‑Fi calling"
        20 -> "5G"
        else -> null
    }

    /** Charger type from the `BatteryManager.EXTRA_PLUGGED` bit mask; null when unplugged. */
    fun pluggedSource(mask: Int): String? {
        val parts = buildList {
            if ((mask and 1) != 0) add("AC")
            if ((mask and 2) != 0) add("USB")
            if ((mask and 4) != 0) add("Wireless")
            if ((mask and 8) != 0) add("Dock")
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" + ")
    }

    fun batteryStatus(code: Int): String = when (code) {
        2 -> "Charging"
        3 -> "Discharging"
        4 -> "Not charging"
        5 -> "Full"
        else -> "Unknown"
    }
}
