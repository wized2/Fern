package com.endroid.fern.monitor

import java.util.Locale

/**
 * One persisted history sample. [cpu] is -1 when the sample came from the background job
 * (CPU needs two readings in one process, so only foreground samples carry it).
 */
data class TrendPoint(
    val t: Long,
    val cpu: Float,
    val ram: Float,
    val battery: Int,
    val tempC: Float,
    val charging: Boolean,
)

data class TrendStats(val min: Float, val avg: Float, val max: Float, val count: Int)

enum class TrendRange(val label: String, val ms: Long) {
    H1("1 h", 3_600_000L),
    H6("6 h", 6 * 3_600_000L),
    H24("24 h", 24 * 3_600_000L),
    D7("7 d", 7 * 24 * 3_600_000L),
}

enum class TrendMetric(val label: String, val unit: String) {
    BATTERY("Battery", "%"),
    RAM("RAM", "%"),
    CPU("CPU", "%"),
    TEMP("Battery temp", "°C"),
}

/** Pure helpers behind the Trends screen and the on-disk history; unit-tested on the JVM. */
object Trends {
    /** History older than this is dropped on load. */
    const val MAX_AGE_MS: Long = 7L * 24 * 3_600_000L

    /** Foreground sampling can run every 0.5 s; we only persist one point per this gap. */
    const val MIN_GAP_MS: Long = 60_000L

    /** Hard cap so a clock glitch can never grow the file without bound. */
    const val MAX_POINTS: Int = 12_000

    fun shouldRecord(lastT: Long, now: Long): Boolean = lastT <= 0L || now - lastT >= MIN_GAP_MS || now < lastT

    fun encode(p: TrendPoint): String =
        String.format(Locale.US, "%d,%.1f,%.1f,%d,%.1f,%d", p.t, p.cpu, p.ram, p.battery, p.tempC, if (p.charging) 1 else 0)

    fun decode(line: String): TrendPoint? {
        val f = line.trim().split(',')
        if (f.size < 6) return null
        return try {
            val t = f[0].toLong()
            if (t <= 0L) return null
            TrendPoint(t, f[1].toFloat(), f[2].toFloat(), f[3].toInt(), f[4].toFloat(), f[5] == "1")
        } catch (_: NumberFormatException) {
            null
        }
    }

    /** Parses a whole file, skipping corrupt lines, dropping old points, sorted and capped. */
    fun parse(text: String, now: Long): List<TrendPoint> =
        text.lineSequence()
            .mapNotNull { decode(it) }
            .filter { now - it.t <= MAX_AGE_MS && it.t <= now + 3_600_000L }
            .sortedBy { it.t }
            .toList()
            .takeLast(MAX_POINTS)

    fun window(points: List<TrendPoint>, range: TrendRange, now: Long): List<TrendPoint> =
        points.filter { now - it.t <= range.ms }

    /** Value of [metric] for a point, or null when this point has no reading for it. */
    fun value(p: TrendPoint, metric: TrendMetric): Float? = when (metric) {
        TrendMetric.BATTERY -> if (p.battery >= 0) p.battery.toFloat() else null
        TrendMetric.RAM -> if (p.ram >= 0f) p.ram else null
        TrendMetric.CPU -> if (p.cpu >= 0f) p.cpu else null
        TrendMetric.TEMP -> if (p.tempC > -50f && p.tempC < 150f) p.tempC else null
    }

    fun stats(points: List<TrendPoint>, metric: TrendMetric): TrendStats? {
        val v = points.mapNotNull { value(it, metric) }
        if (v.isEmpty()) return null
        return TrendStats(v.min(), v.average().toFloat(), v.max(), v.size)
    }

    /**
     * Averages [metric] into at most [buckets] equal time slices across [range] ending at [now].
     * Empty slices are null so the chart can show gaps honestly instead of inventing data.
     */
    fun series(points: List<TrendPoint>, metric: TrendMetric, range: TrendRange, now: Long, buckets: Int = 48): List<Float?> {
        val n = buckets.coerceAtLeast(1)
        val sums = FloatArray(n)
        val counts = IntArray(n)
        val start = now - range.ms
        for (p in points) {
            if (p.t < start || p.t > now) continue
            val v = value(p, metric) ?: continue
            val idx = (((p.t - start).toDouble() / range.ms) * n).toInt().coerceIn(0, n - 1)
            sums[idx] += v
            counts[idx]++
        }
        return List(n) { if (counts[it] == 0) null else sums[it] / counts[it] }
    }

    /**
     * Average battery drain in %/hour over the discharging stretch of [points] (charging points ignored,
     * gaps over 30 min split the stretch). Null when there is not enough discharge data to say.
     */
    fun drainPerHour(points: List<TrendPoint>): Float? {
        var lostPct = 0f
        var hours = 0.0
        var prev: TrendPoint? = null
        for (p in points.sortedBy { it.t }) {
            val q = prev
            if (q != null && !p.charging && !q.charging && p.battery >= 0 && q.battery >= 0 && p.t - q.t <= 30 * 60_000L) {
                val drop = (q.battery - p.battery).coerceAtLeast(0)
                lostPct += drop
                hours += (p.t - q.t) / 3_600_000.0
            }
            prev = p
        }
        if (hours < 0.5) return null
        return (lostPct / hours).toFloat()
    }

    /** Whole saved history as CSV (unknown readings left empty). */
    fun toCsv(points: List<TrendPoint>): String {
        val sb = StringBuilder("epoch_ms,cpu_percent,ram_percent,battery_percent,battery_temp_c,charging\n")
        for (p in points.sortedBy { it.t }) {
            sb.append(p.t).append(',')
                .append(value(p, TrendMetric.CPU)?.let { String.format(Locale.US, "%.1f", it) } ?: "").append(',')
                .append(value(p, TrendMetric.RAM)?.let { String.format(Locale.US, "%.1f", it) } ?: "").append(',')
                .append(value(p, TrendMetric.BATTERY)?.let { it.toInt().toString() } ?: "").append(',')
                .append(value(p, TrendMetric.TEMP)?.let { String.format(Locale.US, "%.1f", it) } ?: "").append(',')
                .append(if (p.charging) 1 else 0).append('\n')
        }
        return sb.toString()
    }

    data class ChargeSession(val startT: Long, val endT: Long, val startPct: Int, val endPct: Int, val avgTempC: Float?) {
        /** Percentage points gained over the session (never negative). */
        val gainedPct: Int get() = (endPct - startPct).coerceAtLeast(0)

        /** Charging speed in %/hour, or null for sessions too short to say anything honest. */
        fun ratePerHour(): Float? {
            val hours = (endT - startT) / 3_600_000.0
            if (hours < 10.0 / 60.0) return null
            return (gainedPct / hours).toFloat()
        }
    }

    /** A reading together with the time it was taken. */
    data class Extreme(val value: Float, val t: Long)

    /** Lowest and highest reading of [metric] (earliest one wins a tie), or null when there are none. */
    fun extremes(points: List<TrendPoint>, metric: TrendMetric): Pair<Extreme, Extreme>? {
        var lo: Extreme? = null
        var hi: Extreme? = null
        for (p in points.sortedBy { it.t }) {
            val v = value(p, metric) ?: continue
            if (lo == null || v < lo.value) lo = Extreme(v, p.t)
            if (hi == null || v > hi.value) hi = Extreme(v, p.t)
        }
        val l = lo ?: return null
        val h = hi ?: return null
        return l to h
    }

    /**
     * Average of [metric] over the last [range] minus the average over the [range] before that.
     * Null unless both windows hold at least [minSamples] readings.
     */
    fun deltaVsPrevious(
        points: List<TrendPoint>,
        metric: TrendMetric,
        range: TrendRange,
        now: Long,
        minSamples: Int = 5,
    ): Float? {
        var curSum = 0.0
        var curN = 0
        var prevSum = 0.0
        var prevN = 0
        for (p in points) {
            val v = value(p, metric) ?: continue
            val age = now - p.t
            if (age < 0) continue
            if (age <= range.ms) {
                curSum += v; curN++
            } else if (age <= 2 * range.ms) {
                prevSum += v; prevN++
            }
        }
        if (curN < minSamples || prevN < minSamples) return null
        return (curSum / curN - prevSum / prevN).toFloat()
    }

    /** Average of [metric] for each hour of the day (24 slots, null where nothing was recorded). */
    fun hourlyAverages(points: List<TrendPoint>, metric: TrendMetric, hourOf: (Long) -> Int): List<Float?> {
        val sums = DoubleArray(24)
        val counts = IntArray(24)
        for (p in points) {
            val v = value(p, metric) ?: continue
            val h = hourOf(p.t).coerceIn(0, 23)
            sums[h] += v
            counts[h]++
        }
        return List(24) { if (counts[it] == 0) null else (sums[it] / counts[it]).toFloat() }
    }

    /** Index of the largest non-null entry, or -1. */
    fun peakIndex(values: List<Float?>): Int {
        var best = -1
        var bestV = Float.NEGATIVE_INFINITY
        values.forEachIndexed { i, v -> if (v != null && v > bestV) { bestV = v; best = i } }
        return best
    }

    /**
     * Groups consecutive charging points (gaps over 30 min split sessions) into sessions of at least
     * [minMs]. Newest first. Sessions that are still running are included.
     */
    fun chargeSessions(points: List<TrendPoint>, minMs: Long = 5 * 60_000L): List<ChargeSession> {
        val out = ArrayList<ChargeSession>()
        var cur = ArrayList<TrendPoint>()
        fun flush() {
            if (cur.size >= 2 && cur.last().t - cur.first().t >= minMs) {
                val temps = cur.mapNotNull { value(it, TrendMetric.TEMP) }
                out += ChargeSession(
                    cur.first().t, cur.last().t,
                    cur.first().battery, cur.last().battery,
                    if (temps.isEmpty()) null else temps.average().toFloat()
                )
            }
            cur = ArrayList()
        }
        for (p in points.sortedBy { it.t }) {
            if (!p.charging || p.battery < 0) {
                flush()
            } else {
                if (cur.isNotEmpty() && p.t - cur.last().t > 30 * 60_000L) flush()
                cur.add(p)
            }
        }
        flush()
        return out.sortedByDescending { it.startT }
    }

    /** Bucket count that keeps buckets wide enough for 15-minute background samples to connect. */
    fun bucketsFor(range: TrendRange): Int = when (range) {
        TrendRange.H1 -> 12
        TrendRange.H6 -> 36
        TrendRange.H24 -> 48
        TrendRange.D7 -> 56
    }

    /** "5h 20m", "45m", or null when [percent] or [drainPerHour] cannot give a sensible answer. */
    fun remainingLabel(percent: Int, drainPerHour: Float?): String? {
        if (percent < 0 || drainPerHour == null || drainPerHour < 0.3f) return null
        val mins = (percent / drainPerHour * 60f).toInt()
        if (mins <= 0 || mins > 7 * 24 * 60) return null
        val h = mins / 60
        val m = mins % 60
        return if (h > 0) "${h}h ${m}m" else "${m}m"
    }
}

/** What tripped an alert; [id] is stable so notifications can be replaced per kind. */
enum class AlertKind(val id: Int, val title: String, val cooldownMs: Long = AlertRules.COOLDOWN_MS) {
    CPU(9101, "High CPU"),
    RAM(9102, "High memory"),
    TEMP(9103, "Battery is hot"),
    LOW_MEMORY(9104, "Low memory"),
    BATTERY_LOW(9105, "Battery low"),
    /** Reminder while charging: unplugging around 80% is gentler on the battery. */
    CHARGE_LIMIT(9106, "Time to unplug", 30L * 60_000L),
}

data class AlertEvent(val kind: AlertKind, val message: String)

data class AlertLimits(val cpu: Int, val ram: Int, val tempC: Int, val batteryLow: Int, val chargeLimit: Int = 0)

/** Pure alert decision shared by the foreground app and the background sampler. */
object AlertRules {
    /** Every alert that applies to these readings, most important first. Negative readings mean unknown. */
    fun evaluateAll(
        cpu: Float,
        ram: Float,
        tempC: Float?,
        battery: Int,
        charging: Boolean,
        lowMemory: Boolean,
        limits: AlertLimits,
    ): List<AlertEvent> {
        val out = ArrayList<AlertEvent>(2)
        if (limits.tempC > 0 && tempC != null && tempC >= limits.tempC) {
            out += AlertEvent(AlertKind.TEMP, String.format(Locale.US, "Battery is %.1f°C (alert at %d°C)", tempC, limits.tempC))
        }
        if (limits.cpu > 0 && cpu >= limits.cpu) {
            out += AlertEvent(AlertKind.CPU, String.format(Locale.US, "CPU at %.0f%% (alert at %d%%)", cpu, limits.cpu))
        }
        if (limits.ram > 0 && ram >= limits.ram) {
            out += AlertEvent(AlertKind.RAM, String.format(Locale.US, "RAM at %.0f%% (alert at %d%%)", ram, limits.ram))
        }
        if (limits.batteryLow > 0 && !charging && battery in 0..limits.batteryLow) {
            out += AlertEvent(AlertKind.BATTERY_LOW, "Battery at $battery% (alert at ${limits.batteryLow}%)")
        }
        if (limits.chargeLimit > 0 && charging && battery >= limits.chargeLimit) {
            out += AlertEvent(AlertKind.CHARGE_LIMIT, "Battery reached $battery%. Unplug now to be gentle on it (reminder at ${limits.chargeLimit}%)")
        }
        if (lowMemory) out += AlertEvent(AlertKind.LOW_MEMORY, "Android reports low memory")
        return out
    }

    /** The single most important alert, or null. */
    fun evaluate(
        cpu: Float,
        ram: Float,
        tempC: Float?,
        battery: Int,
        charging: Boolean,
        lowMemory: Boolean,
        limits: AlertLimits,
    ): AlertEvent? = evaluateAll(cpu, ram, tempC, battery, charging, lowMemory, limits).firstOrNull()

    const val COOLDOWN_MS: Long = 10L * 60_000L

    /** Each kind has its own cooldown, so two alerts flipping back and forth cannot spam. */
    fun cooldownOk(lastAt: Long, now: Long, cooldownMs: Long = COOLDOWN_MS): Boolean =
        lastAt <= 0L || now < lastAt || now - lastAt >= cooldownMs
}

data class AlertLogEntry(val t: Long, val kind: AlertKind, val message: String)

object AlertLogCodec {
    const val MAX_ENTRIES = 60

    fun encode(e: AlertLogEntry): String = "${e.t}|${e.kind.name}|${e.message.replace('\n', ' ').replace('|', '/')}"

    fun decode(line: String): AlertLogEntry? {
        val parts = line.split('|', limit = 3)
        if (parts.size < 3) return null
        val t = parts[0].toLongOrNull() ?: return null
        val kind = AlertKind.values().firstOrNull { it.name == parts[1] } ?: return null
        return AlertLogEntry(t, kind, parts[2])
    }

    /** Newest first, capped. */
    fun parse(text: String): List<AlertLogEntry> =
        text.lineSequence().mapNotNull { decode(it) }.toList().sortedByDescending { it.t }.take(MAX_ENTRIES)
}
