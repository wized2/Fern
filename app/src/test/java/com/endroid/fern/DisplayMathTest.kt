package com.endroid.fern

import com.endroid.fern.monitor.DisplayMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DisplayMathTest {

    @Test fun diagonal() {
        assertEquals(6.52f, DisplayMath.diagonalInches(720, 1600, 269f, 269f)!!, 0.15f)
        assertNull(DisplayMath.diagonalInches(0, 1600, 269f, 269f))
        assertNull(DisplayMath.diagonalInches(720, 1600, 0f, 269f))
    }

    @Test fun sizeLabel() {
        assertEquals("6.52 in / 166 mm", DisplayMath.sizeLabel(6.52f))
    }

    @Test fun refreshRates() {
        assertEquals("120 Hz, 90 Hz, 60 Hz", DisplayMath.refreshRates(listOf(60f, 90.0001f, 120f, 60f)))
        assertEquals("", DisplayMath.refreshRates(emptyList()))
    }

    @Test fun aspect() {
        assertEquals("20:9", DisplayMath.aspect(720, 1600))
        assertEquals("16:9", DisplayMath.aspect(1080, 1920))
        assertNull(DisplayMath.aspect(0, 100))
    }
}
