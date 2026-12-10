package com.endroid.fern

import com.endroid.fern.monitor.ForegroundTally
import com.endroid.fern.monitor.MetricsParse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tests for parsers moved/added in the monitor layer audit. */
class MonitorParsersTest {

    @Test
    fun procStatIgnoresGuestColumns() {
        // guest (9th) and guest_nice (10th) are already inside user/nice
        val withGuest = MetricsParse.parseProcStatLine("cpu  100 10 50 1000 20 0 0 5 900 900")!!
        val without = MetricsParse.parseProcStatLine("cpu  100 10 50 1000 20 0 0 5")!!
        assertEquals(without, withGuest)
    }

    @Test
    fun loadavgRejectsNanAndInfinity() {
        assertNull(MetricsParse.parseLoadavg("NaN 0.1 0.2"))
        assertNull(MetricsParse.parseLoadavg("0.1 Infinity 0.2"))
        assertNotNull(MetricsParse.parseLoadavg("0.10 0.20 0.30 1/200 999"))
    }

    @Test
    fun batteryPercentHandlesUnknownAndScale() {
        assertEquals(-1, MetricsParse.batteryPercent(-1, 255))
        assertEquals(50, MetricsParse.batteryPercent(127, 254))
        assertEquals(100, MetricsParse.batteryPercent(150, 100))
        assertEquals(100, MetricsParse.batteryPercent(80, 0)) // bad scale treated as 1, clamped
    }

    @Test
    fun gpuPercentFormats() {
        assertEquals(42f, MetricsParse.parseGpuPercent("42\n")!!, 0.001f)
        assertEquals(42f, MetricsParse.parseGpuPercent("42 %")!!, 0.001f)
        assertEquals(45f, MetricsParse.parseGpuPercent("45@600000000")!!, 0.001f)
        assertEquals(50f, MetricsParse.parseGpuPercent("500")!!, 0.001f)
        assertNull(MetricsParse.parseGpuPercent("-5"))
        assertNull(MetricsParse.parseGpuPercent("n/a"))
        assertNull(MetricsParse.parseGpuPercent(null))
    }

    @Test
    fun processCountSubtractsHeader() {
        assertEquals(399, MetricsParse.parseProcessCount("400\n"))
        assertEquals(0, MetricsParse.parseProcessCount("1"))
        assertEquals(0, MetricsParse.parseProcessCount("0"))
        assertEquals(0, MetricsParse.parseProcessCount("x"))
        assertEquals(0, MetricsParse.parseProcessCount(null))
    }

    @Test
    fun thermalZonesKeepSubZeroAndDropGarbage() {
        val zones = MetricsParse.parseThermalZones(
            "battery|31200\ncpu|-5000\nbad|abc\nnoval\nhuge|900000\nwhole|45\n|40000"
        )
        assertEquals(4, zones.size) // battery, cpu, whole, unnamed "zone"
        assertEquals(31.2f, zones.first { it.name == "battery" }.tempC, 0.001f)
        assertEquals(-5f, zones.first { it.name == "cpu" }.tempC, 0.001f)
        assertEquals(45f, zones.first { it.name == "whole" }.tempC, 0.001f)
        assertTrue(zones.any { it.name == "zone" })
        assertTrue(zones.zipWithNext().all { (a, b) -> a.tempC >= b.tempC })
    }

    @Test
    fun meminfoParsesKSuffixFormat() {
        val raw = """
            Total PSS by process:
                236,171K: system (pid 1630)
                150,000K: com.example.app:remote (pid 22)
                100,000K: com.example.app (pid 21)
                 90,000K: Native
        """.trimIndent()
        val m = MetricsParse.parseDumpsysMeminfo(raw)
        assertEquals(150_000L, m["com.example.app"])
        assertEquals(1, m.size)
        assertEquals(2048L, MetricsParse.parseDumpsysMeminfo("2,048 kB: com.a.b")["com.a.b"])
    }

    @Test
    fun cpuinfoSumsPerPackage() {
        val raw = "  12% 1234/com.a.b: 8% user + 4% kernel\n  3.5% 99/com.a.b:svc: 3% user\n  1% 5/system_server"
        val r = MetricsParse.parseDumpsysCpuinfo(raw)
        assertEquals("com.a.b", r[0].first)
        assertEquals(15.5f, r[0].second, 0.001f)
    }

    @Test
    fun zramFromMmStatAndSwaps() {
        assertEquals(1024L, MetricsParse.parseZramKb("1048576 300000 400000 0 0 0 0 0"))
        val swaps = "Filename Type Size Used Priority\n/dev/block/zram0 partition 4194300 120 -2"
        assertEquals(120L, MetricsParse.parseZramKb(swaps))
        assertNull(MetricsParse.parseZramKb(""))
    }

    @Test
    fun foregroundTallyClipsToWindow() {
        val t = ForegroundTally(1000, 10_000)
        t.onPause("a", 2000)            // foreground since window start: 1000
        t.onResume("a", 3000); t.onPause("a", 3500)  // 500
        t.onResume("b", 9000)           // still open at end: 1000
        t.onResume("b", 9500)           // duplicate resume ignored
        val r = t.finish()
        assertEquals(1500L, r["a"])
        assertEquals(1000L, r["b"])
    }
}
