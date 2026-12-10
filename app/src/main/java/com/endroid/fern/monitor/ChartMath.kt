package com.endroid.fern.monitor

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class TrendDirection { Rising, Falling, Steady }

data class ValueSummary(val min: Float, val avg: Float, val max: Float)

/** Pure helpers behind the Home trends chart. No Android types, so they are unit tested on the JVM. */
object ChartMath {
    /** Smallest "nice" number (1, 2, 5 or 10 times a power of ten) that is at least [v]; 1 for anything non-positive. */
    fun niceCeil(v: Float): Float {
        if (!v.isFinite() || v <= 0f) return 1f
        val exp = 10.0.pow(kotlin.math.floor(log10(v.toDouble())))
        val f = v / exp
        val nice = when {
            f <= 1.0 -> 1.0
            f <= 2.0 -> 2.0
            f <= 5.0 -> 5.0
            else -> 10.0
        }
        return (nice * exp).toFloat()
    }

    /** Axis top for a 0–100 metric: peak plus headroom, rounded up to a multiple of 10, kept within 20..100. */
    fun percentCeil(peak: Float): Float {
        if (!peak.isFinite()) return 100f
        return (ceil(peak * 1.2f / 10f) * 10f).coerceIn(20f, 100f)
    }

    /** Index of the sample under horizontal position [x] of a chart [width] wide with [n] samples. */
    fun indexAt(x: Float, width: Float, n: Int): Int {
        if (n <= 1 || width <= 0f) return 0
        val frac = (x / width).coerceIn(0f, 1f)
        return (frac * (n - 1)).roundToInt().coerceIn(0, n - 1)
    }

    /**
     * Whether the series is climbing or falling: the mean of the last third against the mean of the first third.
     * Needs at least 6 samples; differences within [band] count as steady.
     */
    fun direction(values: List<Float>, band: Float): TrendDirection {
        if (values.size < 6) return TrendDirection.Steady
        val third = values.size / 3
        val early = values.subList(0, third).average()
        val late = values.subList(values.size - third, values.size).average()
        val d = late - early
        return when {
            d > band -> TrendDirection.Rising
            d < -band -> TrendDirection.Falling
            else -> TrendDirection.Steady
        }
    }

    fun summarize(values: List<Float>): ValueSummary? {
        if (values.isEmpty()) return null
        return ValueSummary(values.min(), values.average().toFloat(), values.max())
    }

    /** Seconds of history covered by [count] samples taken [intervalMs] apart. */
    fun windowSeconds(count: Int, intervalMs: Int): Long =
        (max(count - 1, 0).toLong() * max(intervalMs, 0)) / 1000L

    /** "last 45 s", "last 2 min", "last 1 h 5 min". */
    fun windowLabel(seconds: Long): String = when {
        seconds < 2 -> "Collecting…"
        seconds < 90 -> "last $seconds s"
        seconds < 3600 -> "last ${(seconds + 30) / 60} min"
        else -> {
            val m = (seconds / 60) % 60
            if (m == 0L) "last ${seconds / 3600} h" else "last ${seconds / 3600} h $m min"
        }
    }

    /** "now", "12 s ago", "2 min ago". */
    fun ageLabel(secondsAgo: Long): String = when {
        secondsAgo <= 0 -> "now"
        secondsAgo < 90 -> "$secondsAgo s ago"
        else -> "${(secondsAgo + 30) / 60} min ago"
    }

    /** Throughput as "850 KB/s" or "1.2 MB/s". */
    fun formatRate(kbps: Float): String {
        val v = if (kbps.isFinite()) max(kbps, 0f) else 0f
        return when {
            v >= 1024f * 1024f -> String.format(Locale.US, "%.1f GB/s", v / (1024f * 1024f))
            v >= 1024f -> String.format(Locale.US, "%.1f MB/s", v / 1024f)
            v >= 100f -> String.format(Locale.US, "%.0f KB/s", v)
            v >= 10f -> String.format(Locale.US, "%.0f KB/s", v)
            else -> String.format(Locale.US, "%.1f KB/s", v)
        }
    }

    /** Steady band for [direction]: a few points for percentages, 15% of the peak (at least 10 KB/s) for throughput. */
    fun steadyBand(isPercent: Boolean, peak: Float): Float =
        if (isPercent) 3f else max(10f, min(abs(peak), 1e9f) * 0.15f)
}
