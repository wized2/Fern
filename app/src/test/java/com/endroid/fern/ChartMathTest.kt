package com.endroid.fern

import com.endroid.fern.monitor.ChartMath
import com.endroid.fern.monitor.TrendDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChartMathTest {
    @Test fun niceCeilRoundsUpToOneTwoFive() {
        assertEquals(1f, ChartMath.niceCeil(0f), 0f)
        assertEquals(1f, ChartMath.niceCeil(-4f), 0f)
        assertEquals(1f, ChartMath.niceCeil(0.7f), 0f)
        assertEquals(2f, ChartMath.niceCeil(1.4f), 0f)
        assertEquals(5f, ChartMath.niceCeil(3.2f), 0f)
        assertEquals(10f, ChartMath.niceCeil(7f), 0f)
        assertEquals(500f, ChartMath.niceCeil(312f), 0f)
        assertEquals(1000f, ChartMath.niceCeil(1000f), 0f)
        assertEquals(1f, ChartMath.niceCeil(Float.NaN), 0f)
    }

    @Test fun percentCeilKeepsHeadroomWithinBounds() {
        assertEquals(20f, ChartMath.percentCeil(0f), 0f)
        assertEquals(20f, ChartMath.percentCeil(10f), 0f)
        assertEquals(40f, ChartMath.percentCeil(30f), 0f)
        assertEquals(100f, ChartMath.percentCeil(95f), 0f)
        assertEquals(100f, ChartMath.percentCeil(100f), 0f)
    }

    @Test fun indexAtMapsPositionToSample() {
        assertEquals(0, ChartMath.indexAt(0f, 100f, 11))
        assertEquals(5, ChartMath.indexAt(50f, 100f, 11))
        assertEquals(10, ChartMath.indexAt(100f, 100f, 11))
        assertEquals(10, ChartMath.indexAt(500f, 100f, 11))
        assertEquals(0, ChartMath.indexAt(-30f, 100f, 11))
        assertEquals(0, ChartMath.indexAt(50f, 100f, 1))
        assertEquals(0, ChartMath.indexAt(50f, 0f, 11))
    }

    @Test fun directionComparesThirds() {
        assertEquals(TrendDirection.Rising, ChartMath.direction(listOf(10f, 10f, 20f, 30f, 50f, 60f), 3f))
        assertEquals(TrendDirection.Falling, ChartMath.direction(listOf(60f, 50f, 30f, 20f, 10f, 10f), 3f))
        assertEquals(TrendDirection.Steady, ChartMath.direction(listOf(40f, 41f, 40f, 39f, 40f, 41f), 3f))
        assertEquals(TrendDirection.Steady, ChartMath.direction(listOf(1f, 100f, 1f), 3f))
    }

    @Test fun summarizeAndEmpty() {
        assertNull(ChartMath.summarize(emptyList()))
        val s = ChartMath.summarize(listOf(10f, 20f, 60f))!!
        assertEquals(10f, s.min, 0f)
        assertEquals(30f, s.avg, 0.001f)
        assertEquals(60f, s.max, 0f)
    }

    @Test fun windowAndAgeLabels() {
        assertEquals(0L, ChartMath.windowSeconds(0, 1500))
        assertEquals(0L, ChartMath.windowSeconds(1, 1500))
        assertEquals(72L, ChartMath.windowSeconds(49, 1500))
        assertEquals("Collecting…", ChartMath.windowLabel(0))
        assertEquals("last 45 s", ChartMath.windowLabel(45))
        assertEquals("last 2 min", ChartMath.windowLabel(100))
        assertEquals("last 1 h", ChartMath.windowLabel(3600))
        assertEquals("last 1 h 5 min", ChartMath.windowLabel(3900))
        assertEquals("now", ChartMath.ageLabel(0))
        assertEquals("12 s ago", ChartMath.ageLabel(12))
        assertEquals("3 min ago", ChartMath.ageLabel(180))
    }

    @Test fun formatRateUnits() {
        assertEquals("0.0 KB/s", ChartMath.formatRate(0f))
        assertEquals("0.0 KB/s", ChartMath.formatRate(-5f))
        assertEquals("4.5 KB/s", ChartMath.formatRate(4.5f))
        assertEquals("850 KB/s", ChartMath.formatRate(850f))
        assertEquals("1.5 MB/s", ChartMath.formatRate(1536f))
        assertEquals("2.0 GB/s", ChartMath.formatRate(2f * 1024f * 1024f))
    }

    @Test fun steadyBandScalesForThroughput() {
        assertEquals(3f, ChartMath.steadyBand(true, 80f), 0f)
        assertEquals(10f, ChartMath.steadyBand(false, 20f), 0f)
        assertEquals(150f, ChartMath.steadyBand(false, 1000f), 0.001f)
    }
}
