package com.endroid.fern.monitor

import kotlin.math.roundToInt

/** What one side of the island can show. */
enum class IslandMetric { CPU, RAM, TEMP, BATTERY }

enum class IslandHeat { NORMAL, WARM, HOT }

/** Camera cutout in screen pixels. */
data class IslandCutout(val left: Int, val top: Int, val right: Int, val bottom: Int)

/** Where the pill goes. [cameraGap] is the width to keep clear in the middle (0: none). */
data class IslandPlace(val x: Int, val y: Int, val width: Int, val cameraGap: Int)

/** Pure helpers for the floating island. */
object IslandMath {

    const val WARM_C = 40f
    const val HOT_C = 45f

    /** Battery heat for the pill colour. 40 °C matches where the temperature details say "Overheating". */
    fun heat(tempC: Float?): IslandHeat = when {
        tempC == null -> IslandHeat.NORMAL
        tempC >= HOT_C -> IslandHeat.HOT
        tempC >= WARM_C -> IslandHeat.WARM
        else -> IslandHeat.NORMAL
    }

    fun metric(name: String?, fallback: IslandMetric): IslandMetric =
        IslandMetric.values().firstOrNull { it.name == name } ?: fallback

    /** New (left, right) after picking [chosen] for one side. The sides never match: they swap instead. */
    fun choose(
        left: IslandMetric,
        right: IslandMetric,
        forLeft: Boolean,
        chosen: IslandMetric,
    ): Pair<IslandMetric, IslandMetric> =
        if (forLeft) {
            chosen to (if (chosen == right) left else right)
        } else {
            (if (chosen == left) right else left) to chosen
        }

    /**
     * Text for one side. [value] is a percentage, or degrees Celsius for [IslandMetric.TEMP].
     * [estimate] marks a CPU figure that is not measured load.
     */
    fun text(
        metric: IslandMetric,
        value: Float?,
        fahrenheit: Boolean,
        labels: Boolean,
        estimate: Boolean = false,
    ): String {
        val number = when {
            value == null -> "—"
            metric == IslandMetric.TEMP -> TempFormat.format(value, fahrenheit, decimals = 0)
            else -> (if (estimate) "~" else "") + "${value.roundToInt()}%"
        }
        if (!labels) return number
        val label = when (metric) {
            IslandMetric.CPU -> "CPU"
            IslandMetric.RAM -> "RAM"
            IslandMetric.TEMP -> "Temp"
            IslandMetric.BATTERY -> "Bat"
        }
        return "$label $number"
    }

    /**
     * Centres the pill on a middle camera, keeping [sideRoom] for text on both sides of it.
     * For a corner camera only the height follows it. [nudgeX] and [nudgeY] are the user's
     * fine-tuning; [manualX] is used when there is no horizontal centring to do.
     */
    fun aroundCutout(
        screenWidth: Int,
        width: Int,
        height: Int,
        cutout: IslandCutout,
        sideRoom: Int,
        manualX: Int,
        nudgeX: Int,
        nudgeY: Int,
    ): IslandPlace {
        val cameraWidth = cutout.right - cutout.left
        val centerX = (cutout.left + cutout.right) / 2
        val y = ((cutout.top + cutout.bottom) / 2 - height / 2 + nudgeY).coerceAtLeast(0)
        val middle = centerX in screenWidth / 3..screenWidth * 2 / 3
        if (!middle) return IslandPlace(manualX, y, width, 0)
        val wide = maxOf(width, cameraWidth + 2 * sideRoom).coerceAtMost(screenWidth)
        val x = (centerX - wide / 2 + nudgeX).coerceIn(0, screenWidth - wide)
        return IslandPlace(x, y, wide, cameraWidth)
    }
}
