package com.endroid.fern.monitor

/**
 * Pure parsing of kernel/sys text formats. No Android APIs — unit-testable.
 */
object MetricsParse {

    /**
     * Minutes until the battery is empty (discharging) or full (charging), from the charge counter
     * (µAh), level (%), and instantaneous current (µA, sign ignored because OEMs disagree).
     * Null when the inputs are missing, implausible, or too noisy to trust.
     */
    fun batteryTimeEstimateMinutes(chargeUah: Long?, percent: Int, currentUa: Int?, charging: Boolean): Int? {
        if (chargeUah == null || currentUa == null) return null
        if (percent !in 1..100) return null
        // 100 mAh to 20 Ah: anything else is a unit mix-up (mAh or nAh reported as µAh)
        if (chargeUah < 100_000L || chargeUah > 20_000_000L) return null
        val draw = if (currentUa < 0) -currentUa.toLong() else currentUa.toLong()
        if (draw < 20_000L) return null // under 20 mA the reading is mostly noise
        val remainingUah = if (charging) chargeUah * 100L / percent - chargeUah else chargeUah
        if (remainingUah <= 0L) return 0
        val minutes = remainingUah * 60L / draw
        return if (minutes > 99L * 60L) null else minutes.toInt()
    }

    private val PACKAGE_NAME = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")
    private val WHITESPACE = Regex("\\s+")
    private val MEM_TOTAL = Regex("""MemTotal:\s+(\d+)""")
    private val MEM_AVAILABLE = Regex("""MemAvailable:\s+(\d+)""")
    private val CPUINFO_LINE =
        Regex("""^\s*([\d.]+)%\s+(?:\d+/)?([a-zA-Z][a-zA-Z0-9_]*(?:\.[a-zA-Z0-9_]+){1,})""")
    private val TOP_NAME = Regex("[a-zA-Z0-9._:]+")
    private val MEMINFO_LINE = Regex("""([\d,]+)\s*kb?:\s*([a-zA-Z0-9._:]+)""", RegexOption.IGNORE_CASE)
    private val LEADING_NUMBER = Regex("""^\s*(\d+(?:\.\d+)?)""")

    /**
     * True only for a well-formed Android package name (letters, digits, underscore, at least
     * one dot, max 255 chars). Anything else must never reach a shell command line.
     */
    fun isValidPackageName(name: String?): Boolean =
        name != null && name.length <= 255 && PACKAGE_NAME.matches(name)

    /**
     * Parse the aggregate `cpu ` line from /proc/stat.
     * @return idle (idle+iowait) to total jiffies, or null if not usable
     */
    fun parseProcStatLine(line: String?): Pair<Long, Long>? {
        if (line.isNullOrBlank()) return null
        val trimmed = line.trim()
        if (!trimmed.startsWith("cpu")) return null
        // Reject per-core lines: cpu0, cpu12, …
        if (trimmed.length > 3 && trimmed[3].isDigit()) return null
        // Only user..steal (8 fields): guest and guest_nice are already counted in user/nice.
        val parts = trimmed.split(WHITESPACE).drop(1).mapNotNull { it.toLongOrNull() }.take(8)
        if (parts.size < 4) return null
        val idle = parts[3] + parts.getOrElse(4) { 0L }
        val total = parts.sum()
        if (total <= 0L) return null
        return idle to total
    }

    /** MemTotal / MemAvailable in kB from /proc/meminfo text. */
    fun parseMeminfoKb(text: String): Pair<Long, Long>? {
        val total = MEM_TOTAL.find(text)?.groupValues?.get(1)?.toLongOrNull()
        val avail = MEM_AVAILABLE.find(text)?.groupValues?.get(1)?.toLongOrNull()
        if (total == null || avail == null || total <= 0L) return null
        return total to avail
    }

    /** loadavg 1/5/15 from first three fields of /proc/loadavg. */
    fun parseLoadavg(line: String?): FloatArray? {
        if (line.isNullOrBlank()) return null
        val p = line.trim().split(WHITESPACE)
        if (p.size < 3) return null
        val a = p[0].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
        val b = p[1].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
        val c = p[2].toFloatOrNull()?.takeIf { it.isFinite() } ?: return null
        return floatArrayOf(a, b, c)
    }

    /**
     * CPU usage percent from two successive (idle, total) samples.
     * @return null if samples are unusable or total did not advance
     */
    fun cpuPercentFromDelta(idle1: Long, total1: Long, idle2: Long, total2: Long): Float? {
        val dTotal = total2 - total1
        val dIdle = idle2 - idle1
        if (dTotal <= 0L) return null
        val busy = (dTotal - dIdle).coerceAtLeast(0L)
        return (busy.toDouble() / dTotal.toDouble() * 100.0).toFloat().coerceIn(0f, 100f)
    }

    /** Battery percent from EXTRA_LEVEL/EXTRA_SCALE; -1 when the level is unknown. */
    fun batteryPercent(level: Int, scale: Int): Int {
        if (level < 0) return -1
        return (level.toLong() * 100 / scale.coerceAtLeast(1)).toInt().coerceIn(0, 100)
    }

    /**
     * GPU load from a sysfs file: accepts "42", "42 %", "42@600000000" (load@freq).
     * Values above 100 are assumed to be per-mille. Null when unparseable or negative.
     */
    fun parseGpuPercent(raw: String?): Float? {
        val n = LEADING_NUMBER.find(raw ?: return null)?.groupValues?.get(1)?.toFloatOrNull() ?: return null
        return if (n > 100f) (n / 10f).coerceIn(0f, 100f) else n
    }

    /** Output of `ps -A | wc -l`: the count includes the header line. */
    fun parseProcessCount(raw: String?): Int {
        val n = raw?.trim()?.toIntOrNull() ?: return 0
        return (n - 1).coerceAtLeast(0)
    }

    /**
     * Lines of "type|temp" from thermal_zone sysfs. Temp is milli-degrees on most kernels,
     * whole degrees on a few; negative values are valid (cold). Out-of-range readings are dropped.
     */
    fun parseThermalZones(raw: String?): List<ThermalZone> {
        if (raw.isNullOrBlank()) return emptyList()
        val list = ArrayList<ThermalZone>(16)
        for (line in raw.lineSequence()) {
            val parts = line.split('|', limit = 2)
            if (parts.size < 2) continue
            val v = parts[1].trim().toLongOrNull() ?: continue
            val c = if (kotlin.math.abs(v) > 200) v / 1000f else v.toFloat()
            if (c < -50f || c > 120f) continue
            list.add(ThermalZone(parts[0].trim().ifEmpty { "zone" }, c))
        }
        return list.sortedByDescending { it.tempC }.take(12)
    }

    /** "12% 1234/com.pkg:svc" or "12% com.pkg" lines of `dumpsys cpuinfo`, summed per package. */
    fun parseDumpsysCpuinfo(raw: String?): List<Pair<String, Float>> {
        if (raw.isNullOrBlank()) return emptyList()
        val acc = LinkedHashMap<String, Float>()
        for (line in raw.lineSequence()) {
            val m = CPUINFO_LINE.find(line.trim()) ?: continue
            val pct = m.groupValues[1].toFloatOrNull() ?: continue
            val name = m.groupValues[2].substringBefore(':')
            if (!name.contains('.')) continue
            acc[name] = (acc[name] ?: 0f) + pct
        }
        return acc.entries.sortedByDescending { it.value }.take(30).map { it.key to it.value }
    }

    fun parseTopCpu(raw: String?): List<Pair<String, Float>> {
        if (raw.isNullOrBlank()) return emptyList()
        val acc = LinkedHashMap<String, Float>()
        for (line in raw.lineSequence()) {
            val parts = line.trim().split(WHITESPACE)
            if (parts.size < 9) continue
            val pkg = parts.lastOrNull { it.contains('.') && TOP_NAME.matches(it) } ?: continue
            val pct = parts.getOrNull(8)?.replace("%", "")?.toFloatOrNull()
                ?: parts.getOrNull(7)?.toFloatOrNull() ?: continue
            if (pct <= 0f) continue
            val name = pkg.substringBefore(':')
            if (!name.contains('.')) continue
            acc[name] = (acc[name] ?: 0f) + pct
        }
        return acc.entries.sortedByDescending { it.value }.take(30).map { it.key to it.value }
    }

    /** `dumpsys meminfo -s` lines like "123,456K: com.pkg (pid 12)" (older builds print "kB:"). */
    fun parseDumpsysMeminfo(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val map = HashMap<String, Long>()
        for (line in raw.lineSequence()) {
            val m = MEMINFO_LINE.find(line) ?: continue
            val kb = m.groupValues[1].replace(",", "").toLongOrNull() ?: continue
            val pkg = m.groupValues[2].substringBefore(':')
            if (!pkg.contains('.')) continue
            map[pkg] = maxOf(map[pkg] ?: 0L, kb)
        }
        return map
    }

    /** `ps -A -o NAME,RSS` rows, max RSS per package. */
    fun parsePsRss(raw: String?): Map<String, Long> {
        if (raw.isNullOrBlank()) return emptyMap()
        val map = HashMap<String, Long>()
        for (line in raw.lineSequence()) {
            val parts = line.trim().split(WHITESPACE)
            if (parts.size < 2) continue
            val name = parts[0].substringBefore(':')
            val rss = parts.lastOrNull()?.toLongOrNull() ?: continue
            if (!name.contains('.')) continue
            map[name] = maxOf(map[name] ?: 0L, rss)
        }
        return map
    }

    /** zram size in KB from `/sys/block/zram0/mm_stat` (bytes) or the zram row of `/proc/swaps`. */
    fun parseZramKb(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val first = raw.lineSequence().firstOrNull()?.trim() ?: return null
        val nums = first.split(WHITESPACE).mapNotNull { it.toLongOrNull() }
        if (nums.isNotEmpty() && !first.contains("Filename")) return nums[0] / 1024L
        for (line in raw.lineSequence().drop(1)) {
            val p = line.trim().split(WHITESPACE)
            if (p.size >= 4 && p[0].contains("zram")) return p[3].toLongOrNull()
        }
        return null
    }
}
