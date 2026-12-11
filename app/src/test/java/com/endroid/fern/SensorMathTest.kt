package com.endroid.fern

import android.hardware.Sensor
import com.endroid.fern.monitor.SensorMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorMathTest {

    @Test fun unitsFollowTheSensorType() {
        assertEquals("m/s²", SensorMath.unit(Sensor.TYPE_ACCELEROMETER))
        assertEquals("rad/s", SensorMath.unit(Sensor.TYPE_GYROSCOPE))
        assertEquals("µT", SensorMath.unit(Sensor.TYPE_MAGNETIC_FIELD))
        assertEquals("lx", SensorMath.unit(Sensor.TYPE_LIGHT))
        assertEquals("", SensorMath.unit(Sensor.TYPE_SIGNIFICANT_MOTION))
    }

    @Test fun axisNames() {
        assertEquals(emptyList<String>(), SensorMath.axisNames(0))
        assertEquals(listOf("value"), SensorMath.axisNames(1))
        assertEquals(listOf("x", "y"), SensorMath.axisNames(2))
        assertEquals(listOf("x", "y", "z"), SensorMath.axisNames(3))
        assertEquals(listOf("x", "y", "z"), SensorMath.axisNames(5))
    }

    @Test fun plottedValuesNeverExceedThree() {
        assertEquals(3, SensorMath.plottedValues(Sensor.TYPE_ACCELEROMETER, 3))
        assertEquals(3, SensorMath.plottedValues(Sensor.TYPE_ROTATION_VECTOR, 5))
        assertEquals(1, SensorMath.plottedValues(Sensor.TYPE_LIGHT, 1))
        assertEquals(0, SensorMath.plottedValues(Sensor.TYPE_LIGHT, 0))
    }

    @Test fun chartRangeHoldsAllValuesAndIsNeverFlat() {
        val (lo, hi) = SensorMath.chartRange(listOf(-5f, 0f, 20f))
        assertTrue(lo < -5f && hi > 20f)
        val (flo, fhi) = SensorMath.chartRange(listOf(3f, 3f))
        assertTrue(fhi - flo > 1f)
        assertEquals(-1f to 1f, SensorMath.chartRange(emptyList()))
    }

    @Test fun signedFormatting() {
        assertEquals("+2.305", SensorMath.signed(2.305f))
        assertEquals("-0.105", SensorMath.signed(-0.105f))
    }

    @Test fun pushKeepsTheNewestSamples() {
        var s = emptyList<FloatArray>()
        for (i in 1..5) s = SensorMath.push(s, floatArrayOf(i.toFloat()), 3)
        assertEquals(listOf(3f, 4f, 5f), SensorMath.axis(s, 0))
    }

    @Test fun axisSkipsShortSamples() {
        val s = listOf(floatArrayOf(1f, 2f), floatArrayOf(3f))
        assertEquals(listOf(2f), SensorMath.axis(s, 1))
    }

    @Test fun reportingModes() {
        assertEquals("Continuous", SensorMath.reportingMode(0))
        assertEquals("One shot", SensorMath.reportingMode(2))
        assertEquals("Unknown", SensorMath.reportingMode(9))
    }
}
