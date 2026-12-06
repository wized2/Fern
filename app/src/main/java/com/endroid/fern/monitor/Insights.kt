package com.endroid.fern.monitor

import java.util.Locale

/** How much an insight matters. Ordered: a higher ordinal is more important. */
enum class InsightLevel { Good, Info, Warn, Alert }

/** One plain-language observation about the phone. */
data class Insight(val level: InsightLevel, val title: String, val detail: String)

/** What the Home screen shows: one mood for the whole phone plus the few things worth a look. */
data class Pulse(val level: InsightLevel, val headline: String, val insights: List<Insight>)

/** Plain readings the rules need. Negative [tempC] / [cpuPercent] mean unknown. */
data class InsightInputs(
    val ramPercent: Float,
    val storagePercent: Float,
    val batteryPercent: Int,
    val charging: Boolean,
    val tempC: Float?,
    val thermalLabel: String,
    val batteryHealth: String,
    val lowMemory: Boolean,
    val uptimeHours: Float,
    val avgCpu: Float,
    val avgRam: Float,
    /** Charge cycles, when the device reports them. */
    val cycleCount: Int? = null,
)

/**
 * Turns raw readings into a few kind, specific sentences ("Storage is almost full") instead of numbers.
 * Pure Kotlin: no Android types, so it is unit tested on the JVM.
 */
object Insights {
    /** Greeting for the hour of day (0..23). */
    fun greeting(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Hello, night owl"
    }

    fun headline(level: InsightLevel): String = when (level) {
        InsightLevel.Good -> "Your phone is feeling great"
        InsightLevel.Info -> "Doing fine, a couple of notes"
        InsightLevel.Warn -> "Could use a little care"
        InsightLevel.Alert -> "Needs your attention"
    }

    private fun defaultTemp(c: Float) = String.format(Locale.US, "%.0f°C", c)

    /**
     * Every observation that applies, most important first. [fmtTemp] formats a Celsius value in the
     * user's unit. When nothing applies the list holds a single reassuring [InsightLevel.Good] entry.
     */
    fun evaluate(i: InsightInputs, fmtTemp: (Float) -> String = ::defaultTemp): Pulse {
        val out = ArrayList<Insight>(6)
        val thermal = i.thermalLabel.trim().lowercase(Locale.US)
        val health = i.batteryHealth.trim().lowercase(Locale.US)
        val temp = i.tempC

        val thermalCritical = thermal == "severe" || thermal == "critical" || thermal == "emergency" || thermal == "shutdown"
        if (thermalCritical) {
            out += Insight(InsightLevel.Alert, "Running very hot", "Android is slowing things down to cool off. Let it rest and close heavy apps.")
        }
        if (temp != null && temp >= 45f) {
            out += Insight(InsightLevel.Alert, "Battery is hot (${fmtTemp(temp)})", "Unplug the charger and take off the case until it cools down.")
        } else if (temp != null && temp >= 40f && !thermalCritical) {
            out += Insight(InsightLevel.Warn, "Running warm (${fmtTemp(temp)})", "Heavy use or charging in the sun does this. It should settle on its own.")
        } else if (!thermalCritical && thermal == "moderate") {
            out += Insight(InsightLevel.Warn, "Getting warm", "Android is starting to ease off performance to stay cool.")
        }
        if (health == "overheat" || health == "dead" || health == "over voltage" || health == "failed") {
            out += Insight(InsightLevel.Alert, "Battery health: ${i.batteryHealth}", "The battery reports a problem. If it keeps happening, have it checked.")
        }
        if (i.lowMemory) {
            out += Insight(InsightLevel.Warn, "Memory is tight", "Android is short on memory. Closing apps you are not using will help.")
        } else if (i.ramPercent >= 90f) {
            out += Insight(InsightLevel.Warn, "Memory is under pressure", String.format(Locale.US, "%.0f%% of RAM is in use. Closing a few apps will free some.", i.ramPercent))
        }
        if (i.storagePercent >= 95f) {
            out += Insight(InsightLevel.Alert, "Storage is nearly full", "Free some space so Android and your apps keep running smoothly.")
        } else if (i.storagePercent >= 90f) {
            out += Insight(InsightLevel.Warn, "Storage is almost full", "Only ${100 - i.storagePercent.toInt()}% is left. Clearing old downloads and videos is the quickest win.")
        } else if (i.storagePercent >= 80f) {
            out += Insight(InsightLevel.Info, "Storage is filling up", String.format(Locale.US, "%.0f%% used. Worth a tidy-up soon.", i.storagePercent))
        }
        if (!i.charging && i.batteryPercent in 0..15) {
            out += Insight(InsightLevel.Warn, "Battery is low (${i.batteryPercent}%)", "A charger would be a good idea soon.")
        }
        if (health == "cold" || (temp != null && temp <= 3f && temp > -50f)) {
            out += Insight(InsightLevel.Info, "Battery is cold", "Cold batteries drain faster. It will recover as the phone warms up.")
        }
        if (i.avgCpu >= 65f) {
            out += Insight(InsightLevel.Info, "Busy session", String.format(Locale.US, "The CPU has averaged %.0f%% lately, so battery will drain faster.", i.avgCpu))
        }
        if (i.charging && i.batteryPercent >= 95) {
            out += Insight(InsightLevel.Info, "Almost full", "You can unplug now. Staying at 100% on the charger wears the battery faster.")
        }
        val cycles = i.cycleCount
        if (cycles != null && cycles >= 800) {
            out += Insight(InsightLevel.Info, "Battery has done $cycles cycles", "Batteries slowly lose capacity after about 500 to 1000 cycles. Charging gently slows that down.")
        }
        if (i.uptimeHours >= 14f * 24f) {
            val days = (i.uptimeHours / 24f).toInt()
            out += Insight(InsightLevel.Info, "Up for $days days", "A restart now and then keeps a phone feeling fresh.")
        }

        if (out.isEmpty()) {
            out += Insight(InsightLevel.Good, "Everything looks healthy", "Cool, calm and plenty of room to breathe.")
        }
        val sorted = out.sortedByDescending { it.level.ordinal }
        return Pulse(sorted.first().level, headline(sorted.first().level), sorted)
    }
}
