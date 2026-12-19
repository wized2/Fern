package com.endroid.fern

import com.endroid.fern.monitor.TestMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TestMathTest {

    @Test fun gridCells() {
        assertEquals(0, TestMath.gridCell(1f, 1f, 600f, 1200f, 6, 12))
        assertEquals(5, TestMath.gridCell(599f, 1f, 600f, 1200f, 6, 12))
        assertEquals(71, TestMath.gridCell(599f, 1199f, 600f, 1200f, 6, 12))
        assertNull(TestMath.gridCell(600f, 10f, 600f, 1200f, 6, 12))
        assertNull(TestMath.gridCell(-1f, 10f, 600f, 1200f, 6, 12))
        assertNull(TestMath.gridCell(1f, 1f, 0f, 1200f, 6, 12))
    }

    @Test fun gridCellsAtSharedAndOuterEdges() {
        fun cell(x: Float, y: Float) = TestMath.gridCell(x, y, 300f, 200f, 3, 2)
        assertEquals(0, cell(0f, 0f))
        assertEquals(0, cell(99.5f, 99.5f))
        assertEquals(1, cell(100f, 99.5f))
        assertEquals(3, cell(99.5f, 100f))
        assertEquals(4, cell(100f, 100f))
        assertNull(cell(0f, -0.5f))
        assertNull(cell(0f, 200f))
    }

    @Test fun gridRowsAreRoughlySquare() {
        assertEquals(13, TestMath.gridRows(720f, 1600f, 6))
        assertEquals(1, TestMath.gridRows(0f, 100f, 6))
    }

    @Test fun toneIsStereoAndSilentOnTheOffChannel() {
        val pcm = TestMath.tonePcm(440, 100, left = true, right = false)
        assertEquals(44_100 / 10 * 2, pcm.size)
        assertTrue((0 until pcm.size step 2).any { pcm[it].toInt() != 0 })
        assertTrue((1 until pcm.size step 2).all { pcm[it].toInt() == 0 })
        assertEquals(0, pcm[0].toInt())
    }

    @Test fun rightChannelToneKeepsItsPitchAtDifferentSampleRates() {
        for (rate in listOf(8_000, 48_000)) {
            val pcm = TestMath.tonePcm(1_000, 50, left = false, right = true, sampleRate = rate)
            assertEquals(rate / 20 * 2, pcm.size)
            assertTrue((0 until pcm.size step 2).all { pcm[it].toInt() == 0 })

            // Sample one 1 kHz cycle 20 ms in, clear of both fades.
            val start = rate / 50
            val quarter = rate / 4_000
            fun right(frame: Int) = pcm[frame * 2 + 1].toInt()
            assertEquals(0, right(start))
            assertTrue(right(start + quarter) > 0)
            assertTrue(right(start + 3 * quarter) < 0)
        }
    }

    @Test fun bearings() {
        assertEquals(0f, TestMath.bearingDegrees(0f), 0.01f)
        assertEquals(90f, TestMath.bearingDegrees((Math.PI / 2).toFloat()), 0.01f)
        assertEquals(270f, TestMath.bearingDegrees((-Math.PI / 2).toFloat()), 0.01f)
    }

    @Test fun compassLabels() {
        assertEquals("N", TestMath.compassLabel(0f))
        assertEquals("N", TestMath.compassLabel(359f))
        assertEquals("E", TestMath.compassLabel(90f))
        assertEquals("SW", TestMath.compassLabel(225f))
    }

    @Test fun proximity() {
        assertTrue(TestMath.isNear(0f, 5f))
        assertFalse(TestMath.isNear(5f, 5f))
        assertTrue(TestMath.isNear(3f, 8f))
        assertFalse(TestMath.isNear(8f, 8f))
    }

    @Test fun summary() {
        assertNull(TestMath.summary(0, 0, 10))
        assertEquals("3 of 10 passed", TestMath.summary(3, 0, 10))
        assertEquals("3 passed, 1 failed", TestMath.summary(3, 1, 10))
    }
}
