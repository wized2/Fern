package com.endroid.fern

import com.endroid.fern.monitor.AlertKind
import com.endroid.fern.monitor.AlertLimits
import com.endroid.fern.monitor.AlertLogCodec
import com.endroid.fern.monitor.AlertLogEntry
import com.endroid.fern.monitor.AlertRules
import com.endroid.fern.monitor.InsightInputs
import com.endroid.fern.monitor.InsightLevel
import com.endroid.fern.monitor.Insights
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InsightsTest {
    private fun base() = InsightInputs(
        ramPercent = 50f, storagePercent = 40f, batteryPercent = 60, charging = false, tempC = 30f,
        thermalLabel = "None", batteryHealth = "Good", lowMemory = false, uptimeHours = 24f, avgCpu = 20f, avgRam = 40f,
    )

    @Test
    fun greetingFollowsTheHour() {
        assertEquals("Good morning", Insights.greeting(5))
        assertEquals("Good morning", Insights.greeting(8))
        assertEquals("Good afternoon", Insights.greeting(13))
        assertEquals("Good evening", Insights.greeting(17))
        assertEquals("Good evening", Insights.greeting(21))
        assertEquals("Hello, night owl", Insights.greeting(23))
        assertEquals("Hello, night owl", Insights.greeting(2))
    }

    @Test
    fun calmPhoneGetsOneReassuringInsight() {
        val p = Insights.evaluate(base())
        assertEquals(InsightLevel.Good, p.level)
        assertEquals(1, p.insights.size)
        assertEquals("Your phone is feeling great", p.headline)
    }

    @Test
    fun mostImportantInsightComesFirstAndSetsTheMood() {
        val p = Insights.evaluate(base().copy(tempC = 46f, storagePercent = 93f))
        assertEquals(InsightLevel.Alert, p.level)
        assertTrue(p.insights.first().title.startsWith("Battery is hot"))
        assertEquals(2, p.insights.size)
        assertEquals(InsightLevel.Warn, p.insights[1].level)
    }

    @Test
    fun warmBatteryIsAWarningNotAnAlert() {
        val p = Insights.evaluate(base().copy(tempC = 41f))
        assertEquals(InsightLevel.Warn, p.level)
        assertTrue(p.insights.first().title.startsWith("Running warm"))
    }

    @Test
    fun severeThrottlingDoesNotDuplicateTheWarmWarning() {
        val p = Insights.evaluate(base().copy(thermalLabel = "Severe", tempC = 41f))
        assertEquals(1, p.insights.count { it.title.startsWith("Running") })
        assertEquals(InsightLevel.Alert, p.level)
    }

    @Test
    fun lowBatteryOnlyMattersWhenUnplugged() {
        assertTrue(Insights.evaluate(base().copy(batteryPercent = 10)).insights.first().title.startsWith("Battery is low"))
        assertEquals(InsightLevel.Good, Insights.evaluate(base().copy(batteryPercent = 10, charging = true)).level)
        assertEquals(InsightLevel.Good, Insights.evaluate(base().copy(batteryPercent = -1)).level)
    }

    @Test
    fun storageEscalatesWithHowFullItIs() {
        assertEquals(InsightLevel.Info, Insights.evaluate(base().copy(storagePercent = 85f)).level)
        assertEquals(InsightLevel.Warn, Insights.evaluate(base().copy(storagePercent = 91f)).level)
        assertEquals(InsightLevel.Alert, Insights.evaluate(base().copy(storagePercent = 97f)).level)
        assertTrue(Insights.evaluate(base().copy(storagePercent = 91.4f)).insights.first().detail.contains("9%"))
    }

    @Test
    fun memoryPressureIsReportedOnce() {
        val p = Insights.evaluate(base().copy(lowMemory = true, ramPercent = 95f))
        assertEquals(1, p.insights.count { it.title.startsWith("Memory") })
        assertEquals("Memory is under pressure", Insights.evaluate(base().copy(ramPercent = 91f)).insights.first().title)
    }

    @Test
    fun gentleNotesForLongUptimeFullChargeAndCycles() {
        assertEquals("Up for 15 days", Insights.evaluate(base().copy(uptimeHours = 15 * 24f)).insights.first().title)
        assertEquals("Almost full", Insights.evaluate(base().copy(charging = true, batteryPercent = 97)).insights.first().title)
        assertTrue(Insights.evaluate(base().copy(cycleCount = 900)).insights.first().title.contains("900"))
        assertEquals(InsightLevel.Good, Insights.evaluate(base().copy(cycleCount = 120)).level)
    }

    @Test
    fun batteryHealthProblemsAndColdAreReported() {
        assertEquals(InsightLevel.Alert, Insights.evaluate(base().copy(batteryHealth = "Dead")).level)
        assertEquals("Battery is cold", Insights.evaluate(base().copy(tempC = 2f)).insights.first().title)
        assertEquals(InsightLevel.Good, Insights.evaluate(base().copy(tempC = null)).level)
    }

    @Test
    fun temperatureUsesTheCallersUnit() {
        val p = Insights.evaluate(base().copy(tempC = 46f)) { c -> "%.0f°F".format(c * 9 / 5 + 32) }
        assertTrue(p.insights.first().title.contains("115°F"))
    }

    @Test
    fun chargeLimitRemindsOnlyWhileChargingAtOrAboveTheLimit() {
        val lim = AlertLimits(0, 0, 0, 0, chargeLimit = 80)
        assertTrue(AlertRules.evaluateAll(10f, 10f, 30f, 81, true, false, lim).any { it.kind == AlertKind.CHARGE_LIMIT })
        assertTrue(AlertRules.evaluateAll(10f, 10f, 30f, 80, true, false, lim).any { it.kind == AlertKind.CHARGE_LIMIT })
        assertFalse(AlertRules.evaluateAll(10f, 10f, 30f, 79, true, false, lim).any { it.kind == AlertKind.CHARGE_LIMIT })
        assertFalse(AlertRules.evaluateAll(10f, 10f, 30f, 90, false, false, lim).any { it.kind == AlertKind.CHARGE_LIMIT })
        assertTrue(AlertRules.evaluateAll(10f, 10f, 30f, 99, true, false, AlertLimits(0, 0, 0, 0)).isEmpty())
    }

    @Test
    fun chargeReminderHasALongerCooldownThanOtherAlerts() {
        val start = 1_000L
        val twentyMin = start + 20 * 60_000L
        assertFalse(AlertRules.cooldownOk(start, twentyMin, AlertKind.CHARGE_LIMIT.cooldownMs))
        assertTrue(AlertRules.cooldownOk(start, twentyMin, AlertKind.CPU.cooldownMs))
        assertTrue(AlertRules.cooldownOk(start, start + 31 * 60_000L, AlertKind.CHARGE_LIMIT.cooldownMs))
    }

    @Test
    fun chargeLimitSurvivesTheAlertLog() {
        val e = AlertLogEntry(5L, AlertKind.CHARGE_LIMIT, "Battery reached 80%")
        assertEquals(e, AlertLogCodec.decode(AlertLogCodec.encode(e)))
    }
}
