package com.endroid.fern.monitor

import java.util.Locale
import kotlin.math.hypot
import kotlin.math.roundToInt

/** Pure display helpers. No Android types, so they run in JVM tests. */
object DisplayMath {

    /** Screen diagonal in inches from the pixel size and the physical pixel density; null when unknown. */
    fun diagonalInches(widthPx: Int, heightPx: Int, xdpi: Float, ydpi: Float): Float? {
        if (widthPx <= 0 || heightPx <= 0 || xdpi <= 0f || ydpi <= 0f) return null
        return hypot(widthPx / xdpi, heightPx / ydpi)
    }

    /** "6.52 in / 166 mm". */
    fun sizeLabel(inches: Float): String =
        String.format(Locale.US, "%.2f in / %d mm", inches, (inches * 25.4f).roundToInt())

    /** Distinct refresh rates, highest first, as "120 Hz, 90 Hz, 60 Hz". */
    fun refreshRates(rates: List<Float>): String =
        rates.map { it.roundToInt() }.filter { it > 0 }.distinct().sortedDescending().joinToString(", ") { "$it Hz" }

    /** Aspect ratio as the nearest simple ratio, e.g. 20:9. */
    fun aspect(widthPx: Int, heightPx: Int): String? {
        if (widthPx <= 0 || heightPx <= 0) return null
        val long = maxOf(widthPx, heightPx).toFloat()
        val short = minOf(widthPx, heightPx).toFloat()
        val ratio = long / short
        val known = listOf(4f / 3f to "4:3", 3f / 2f to "3:2", 16f / 10f to "16:10", 16f / 9f to "16:9",
            18f / 9f to "18:9", 19f / 9f to "19:9", 19.5f / 9f to "19.5:9", 20f / 9f to "20:9", 21f / 9f to "21:9")
        val best = known.minByOrNull { kotlin.math.abs(it.first - ratio) }!!
        return if (kotlin.math.abs(best.first - ratio) < 0.04f) best.second else String.format(Locale.US, "%.2f:1", ratio)
    }
}
