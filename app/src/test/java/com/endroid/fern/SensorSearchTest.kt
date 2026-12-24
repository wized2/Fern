package com.endroid.fern

import com.endroid.fern.monitor.SensorMath
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorSearchTest {
    @Test
    fun blankQueryMatchesEverything() {
        assertTrue(SensorMath.matches("  ", "Accelerometer"))
    }

    @Test
    fun matchesAnyFieldIgnoringCase() {
        assertTrue(SensorMath.matches("accel", "Accelerometer", "LSM6DSO", "STMicro"))
        assertTrue(SensorMath.matches("stmicro", "Accelerometer", "LSM6DSO", "STMicro"))
        assertFalse(SensorMath.matches("light", "Accelerometer", "LSM6DSO", null))
    }
}
