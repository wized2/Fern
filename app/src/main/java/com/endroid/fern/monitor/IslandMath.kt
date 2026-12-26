package com.endroid.fern.monitor

import kotlin.math.roundToInt

/** What one side of the island can show. */
enum class IslandMetric { CPU, RAM, TEMP, BATTERY }

enum class IslandHeat { NORMAL, WARM, HOT }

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
}
