package com.endroid.fern

import com.endroid.fern.monitor.AlertKind
import com.endroid.fern.monitor.AlertLimits
import com.endroid.fern.monitor.AlertLogCodec
import com.endroid.fern.monitor.AlertLogEntry
import com.endroid.fern.monitor.AlertRules
import com.endroid.fern.monitor.TrendMetric
import com.endroid.fern.monitor.TrendPoint
import com.endroid.fern.monitor.TrendRange
import com.endroid.fern.monitor.Trends
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TrendsTest {
    private val min = 60_000L
    private fun pt(t: Long, battery: Int, charging: Boolean = false, cpu: Float = -1f, ram: Float = 50f, temp: Float = 30f) =
        TrendPoint(t, cpu, ram, battery, temp, charging)

    @Test
    fun encodeDecodeRoundTrips() {
        val p = TrendPoint(1_700_000_000_000L, 12.5f, 61.2f, 80, 31.4f, true)
        assertEquals(p, Trends.decode(Trends.encode(p)))
    }

    @Test
    fun decodeRejectsGarbage() {
        assertNull(Trends.decode(""))
        assertNull(Trends.decode("a,b,c"))
        assertNull(Trends.decode("0,1,2,3,4,5"))
        assertNull(Trends.decode("5,x,2,3,4,5"))
    }

    @Test
    fun parseDropsOldCorruptAndSorts() {
        val now = 10L * 24 * 3_600_000L
        val text = listOf(
            Trends.encode(pt(now - 5 * min, 50)),
            "garbage",
            Trends.encode(pt(now - 30 * min, 60)),
            Trends.encode(pt(now - 8L * 24 * 3_600_000L, 90)),
        ).joinToString("\n")
        val out = Trends.parse(text, now)
        assertEquals(listOf(60, 50), out.map { it.battery })
    }

    @Test
    fun recordsAtMostOncePerMinute() {
        assertTrue(Trends.shouldRecord(0L, 1000L))
        assertFalse(Trends.shouldRecord(1000L, 1000L + 30_000L))
        assertTrue(Trends.shouldRecord(1000L, 1000L + Trends.MIN_GAP_MS))
        assertTrue(Trends.shouldRecord(5000L, 1000L)) // clock went backwards
    }

    @Test
    fun statsIgnoreUnknownReadings() {
        val pts = listOf(pt(1, 50, cpu = 10f), pt(2, 50, cpu = -1f), pt(3, 50, cpu = 30f))
        val s = Trends.stats(pts, TrendMetric.CPU)!!
        assertEquals(10f, s.min, 0.01f)
        assertEquals(20f, s.avg, 0.01f)
        assertEquals(30f, s.max, 0.01f)
        assertEquals(2, s.count)
        assertNull(Trends.stats(listOf(pt(1, 50)), TrendMetric.CPU))
    }

    @Test
    fun seriesLeavesGapsAndAveragesBuckets() {
        val now = 100L * 60 * min
        val range = TrendRange.H1
        val pts = listOf(pt(now - 59 * min, 10), pt(now - 59 * min + 1000, 20), pt(now - 1000, 80))
        val s = Trends.series(pts, TrendMetric.BATTERY, range, now, buckets = 6)
        assertEquals(6, s.size)
        assertEquals(15f, s[0]!!, 0.01f)
        assertNull(s[2])
        assertEquals(80f, s[5]!!, 0.01f)
    }

    @Test
    fun drainIgnoresChargingAndGaps() {
        val base = 1_000_000_000L
        val pts = listOf(
            pt(base, 90),
            pt(base + 20 * min, 88),
            pt(base + 40 * min, 86),
            pt(base + 60 * min, 84),
            pt(base + 200 * min, 50), // 140 min gap: ignored
            pt(base + 220 * min, 60, charging = true),
        )
        assertEquals(6f, Trends.drainPerHour(pts)!!, 0.01f)
        assertNull(Trends.drainPerHour(pts.take(2)))
    }

    @Test
    fun remainingLabelFormats() {
        assertEquals("5h 0m", Trends.remainingLabel(50, 10f))
        assertEquals("30m", Trends.remainingLabel(5, 10f))
        assertNull(Trends.remainingLabel(50, null))
        assertNull(Trends.remainingLabel(50, 0.1f))
        assertNull(Trends.remainingLabel(-1, 10f))
    }

    private val limits = AlertLimits(cpu = 90, ram = 85, tempC = 45, batteryLow = 15)

    @Test
    fun alertRulesPickTheRightKind() {
        fun ev(cpu: Float = 10f, ram: Float = 10f, temp: Float? = 30f, bat: Int = 80, ch: Boolean = false, low: Boolean = false) =
            AlertRules.evaluate(cpu, ram, temp, bat, ch, low, limits)
        assertNull(ev())
        assertEquals(AlertKind.CPU, ev(cpu = 95f)!!.kind)
        assertEquals(AlertKind.RAM, ev(ram = 90f)!!.kind)
        assertEquals(AlertKind.TEMP, ev(temp = 46f, cpu = 99f)!!.kind)
        assertEquals(AlertKind.BATTERY_LOW, ev(bat = 10)!!.kind)
        assertNull(ev(bat = 10, ch = true))
        assertNull(ev(bat = -1))
        assertEquals(AlertKind.LOW_MEMORY, ev(low = true)!!.kind)
    }

    @Test
    fun disabledLimitsNeverFire() {
        val off = AlertLimits(0, 0, 0, 0)
        assertNull(AlertRules.evaluate(100f, 100f, 80f, 1, false, false, off))
    }

    @Test
    fun cooldownIsPerKind() {
        val t = 1_000_000L
        assertFalse(AlertRules.cooldownOk(t, t + 60_000L))
        assertTrue(AlertRules.cooldownOk(t, t + AlertRules.COOLDOWN_MS))
        assertTrue(AlertRules.cooldownOk(0L, t))
        assertTrue(AlertRules.cooldownOk(t + 5000L, t)) // clock went backwards
    }

    @Test
    fun evaluateAllReturnsEveryAlertInPriorityOrder() {
        val all = AlertRules.evaluateAll(95f, 90f, 46f, 10, false, true, limits)
        assertEquals(
            listOf(AlertKind.TEMP, AlertKind.CPU, AlertKind.RAM, AlertKind.BATTERY_LOW, AlertKind.LOW_MEMORY),
            all.map { it.kind }
        )
        assertTrue(AlertRules.evaluateAll(10f, 10f, 30f, 80, false, false, limits).isEmpty())
    }

    @Test
    fun chargeSessionsGroupAndFilter() {
        val b = 1_000_000_000L
        val pts = listOf(
            pt(b, 20, charging = true, temp = 30f),
            pt(b + 20 * min, 40, charging = true, temp = 34f),
            pt(b + 40 * min, 60, charging = true, temp = 32f),
            pt(b + 50 * min, 58), // unplugged
            pt(b + 100 * min, 50, charging = true), // lone point: too short
            pt(b + 300 * min, 30, charging = true),
            pt(b + 330 * min, 50, charging = true),
        )
        val s = Trends.chargeSessions(pts)
        assertEquals(2, s.size)
        assertEquals(30, s[0].startPct)
        assertEquals(50, s[0].endPct)
        assertEquals(20, s[1].startPct)
        assertEquals(60, s[1].endPct)
        assertEquals(32f, s[1].avgTempC!!, 0.01f)
    }

    @Test
    fun csvExportHasHeaderAndEmptyUnknowns() {
        val csv = Trends.toCsv(listOf(pt(2000L, 50, cpu = -1f), pt(1000L, 60, charging = true, cpu = 12f)))
        val lines = csv.trim().lines()
        assertEquals("epoch_ms,cpu_percent,ram_percent,battery_percent,battery_temp_c,charging", lines[0])
        assertEquals("1000,12.0,50.0,60,30.0,1", lines[1])
        assertEquals("2000,,50.0,50,30.0,0", lines[2])
    }

    @Test
    fun bucketsKeepBackgroundSamplesReadable() {
        assertEquals(12, Trends.bucketsFor(TrendRange.H1))
        assertTrue(TrendRange.H1.ms / Trends.bucketsFor(TrendRange.H1) >= 5 * min)
    }

    @Test
    fun alertLogCodecRoundTripsAndSanitises() {
        val e = AlertLogEntry(123L, AlertKind.TEMP, "hot | very\nhot")
        val d = AlertLogCodec.decode(AlertLogCodec.encode(e))!!
        assertEquals(AlertKind.TEMP, d.kind)
        assertEquals("hot / very hot", d.message)
        assertNull(AlertLogCodec.decode("1|NOPE|x"))
        val list = AlertLogCodec.parse("1|CPU|a\n3|RAM|b\nbad\n2|CPU|c")
        assertEquals(listOf(3L, 2L, 1L), list.map { it.t })
        assertNotNull(list.firstOrNull())
    }
}

class TrendsAnalyticsTest {
    private val min = 60_000L
    private val hour = 3_600_000L
    private fun pt(t: Long, ram: Float = 50f, battery: Int = 50, charging: Boolean = false) =
        TrendPoint(t, -1f, ram, battery, 30f, charging)

    @Test
    fun extremesReportValueAndTime() {
        val pts = listOf(pt(3 * min, ram = 40f), pt(1 * min, ram = 70f), pt(2 * min, ram = 20f))
        val (lo, hi) = Trends.extremes(pts, TrendMetric.RAM)!!
        assertEquals(20f, lo.value, 0f)
        assertEquals(2 * min, lo.t)
        assertEquals(70f, hi.value, 0f)
        assertEquals(1 * min, hi.t)
    }

    @Test
    fun extremesNullWithoutReadings() {
        assertNull(Trends.extremes(emptyList(), TrendMetric.RAM))
        assertNull(Trends.extremes(listOf(pt(1, ram = -1f)), TrendMetric.RAM))
    }

    @Test
    fun extremesTieKeepsEarliest() {
        val pts = listOf(pt(5 * min, ram = 60f), pt(9 * min, ram = 60f))
        val (lo, hi) = Trends.extremes(pts, TrendMetric.RAM)!!
        assertEquals(5 * min, lo.t)
        assertEquals(5 * min, hi.t)
    }

    @Test
    fun deltaComparesWithThePreviousWindow() {
        val now = 10 * hour
        val prev = (0 until 6).map { pt(now - 90 * min - it * 5 * min, ram = 40f) }
        val cur = (0 until 6).map { pt(now - 10 * min - it * 5 * min, ram = 55f) }
        val d = Trends.deltaVsPrevious(prev + cur, TrendMetric.RAM, TrendRange.H1, now)!!
        assertEquals(15f, d, 0.001f)
    }

    @Test
    fun deltaNeedsEnoughSamplesInBothWindows() {
        val now = 10 * hour
        val cur = (0 until 6).map { pt(now - 10 * min - it * 5 * min, ram = 55f) }
        assertNull(Trends.deltaVsPrevious(cur, TrendMetric.RAM, TrendRange.H1, now))
        val prevFew = (0 until 2).map { pt(now - 90 * min - it * 5 * min, ram = 40f) }
        assertNull(Trends.deltaVsPrevious(cur + prevFew, TrendMetric.RAM, TrendRange.H1, now))
    }

    @Test
    fun hourlyAveragesBucketByHour() {
        val pts = listOf(pt(0L, ram = 20f), pt(1L, ram = 40f), pt(2 * hour, ram = 90f))
        val h = Trends.hourlyAverages(pts, TrendMetric.RAM) { t -> (t / hour).toInt() }
        assertEquals(24, h.size)
        assertEquals(30f, h[0]!!, 0.001f)
        assertEquals(90f, h[2]!!, 0.001f)
        assertNull(h[1])
        assertEquals(2, Trends.peakIndex(h))
    }

    @Test
    fun peakIndexOfEmptyIsMinusOne() {
        assertEquals(-1, Trends.peakIndex(List(24) { null }))
        assertEquals(-1, Trends.peakIndex(emptyList()))
    }

    @Test
    fun chargeSessionRate() {
        val s = Trends.ChargeSession(0L, 30 * min, 20, 35, null)
        assertEquals(15, s.gainedPct)
        assertEquals(30f, s.ratePerHour()!!, 0.001f)
        assertNull(Trends.ChargeSession(0L, 5 * min, 20, 22, null).ratePerHour())
        assertEquals(0, Trends.ChargeSession(0L, 30 * min, 50, 40, null).gainedPct)
    }
}
