package com.endroid.fern.widget

import kotlin.math.sqrt

/** Pure layout decisions for the widgets, kept free of Android types so they run in JVM tests. */
internal enum class WidgetStyle { Pill, Tile, BatteryTile, Overview }

internal object WidgetMath {
    const val MAX_BITMAP_PIXELS = 900_000

    /** Pill when short and wide, tile when taller or squarer. Battery gets its own tile with a battery shape. */
    fun styleFor(battery: Boolean, wDp: Int, hDp: Int): WidgetStyle {
        val pill = hDp < 92 || wDp >= 2.6f * hDp
        return when {
            pill -> WidgetStyle.Pill
            battery -> WidgetStyle.BatteryTile
            else -> WidgetStyle.Tile
        }
    }

    /** How many rows the overview widget shows, one to three. */
    fun overviewRows(hDp: Int): Int = ((hDp - 12) / 50).coerceIn(1, 3)

    /** Shrink factor so the bitmap stays under the RemoteViews memory limit. 1 means no shrink. */
    fun bitmapScale(wPx: Int, hPx: Int, maxPixels: Int = MAX_BITMAP_PIXELS): Float {
        val px = wPx.toLong() * hPx
        return if (px <= maxPixels) 1f else sqrt(maxPixels.toFloat() / px)
    }

    /** Width of a usage capsule: never narrower than it is tall, never wider than the track. */
    fun capsuleWidth(innerW: Float, innerH: Float, percent: Int): Float {
        if (percent <= 0) return 0f
        return (innerW * percent / 100f).coerceAtLeast(innerH).coerceAtMost(innerW)
    }

    /** Largest text size from [base] down to [min] at which [measure] fits in [maxWidth]. */
    fun fitTextSize(base: Float, min: Float, maxWidth: Float, measure: (Float) -> Float): Float {
        var size = base
        while (size > min && measure(size) > maxWidth) size *= 0.94f
        return size.coerceAtLeast(min)
    }
}
