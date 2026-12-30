package com.endroid.fern

import com.endroid.fern.monitor.IslandCutout
import com.endroid.fern.monitor.IslandHeat
import com.endroid.fern.monitor.IslandMath
import com.endroid.fern.monitor.IslandMetric
import com.endroid.fern.monitor.IslandPlace
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandMathTest {

    @Test
    fun heatStepsAtFortyAndFortyFive() {
        assertEquals(IslandHeat.NORMAL, IslandMath.heat(null))
        assertEquals(IslandHeat.NORMAL, IslandMath.heat(39.9f))
        assertEquals(IslandHeat.WARM, IslandMath.heat(40f))
        assertEquals(IslandHeat.HOT, IslandMath.heat(45f))
    }

    @Test
    fun centresOnAMiddleCamera() {
        val place = IslandMath.aroundCutout(1080, 400, 90, IslandCutout(490, 0, 590, 100), 100, 7, 0, 0)
        assertEquals(IslandPlace(340, 5, 400, 100), place)
    }

    @Test
    fun widensSoTextClearsTheCamera() {
        val place = IslandMath.aroundCutout(1080, 300, 90, IslandCutout(440, 0, 640, 100), 100, 7, 0, 0)
        assertEquals(400, place.width)
        assertEquals(200, place.cameraGap)
    }

    @Test
    fun cornerCameraKeepsTheChosenHorizontalPosition() {
        val place = IslandMath.aroundCutout(1080, 400, 90, IslandCutout(40, 10, 120, 110), 100, 340, 50, 4)
        assertEquals(IslandPlace(340, 19, 400, 0), place)
    }

    @Test
    fun unknownMetricNameFallsBack() {
        assertEquals(IslandMetric.CPU, IslandMath.metric("CPU", IslandMetric.RAM))
        assertEquals(IslandMetric.RAM, IslandMath.metric(null, IslandMetric.RAM))
        assertEquals(IslandMetric.RAM, IslandMath.metric("GPU", IslandMetric.RAM))
    }

    @Test
    fun choosingTheOtherSidesMetricSwaps() {
        assertEquals(
            IslandMetric.RAM to IslandMetric.TEMP,
            IslandMath.choose(IslandMetric.TEMP, IslandMetric.RAM, true, IslandMetric.RAM),
        )
        assertEquals(
            IslandMetric.RAM to IslandMetric.TEMP,
            IslandMath.choose(IslandMetric.TEMP, IslandMetric.RAM, false, IslandMetric.TEMP),
        )
        assertEquals(
            IslandMetric.CPU to IslandMetric.RAM,
            IslandMath.choose(IslandMetric.TEMP, IslandMetric.RAM, true, IslandMetric.CPU),
        )
    }

    @Test
    fun textFormatsEachMetric() {
        assertEquals("RAM 81%", IslandMath.text(IslandMetric.RAM, 80.6f, false, true))
        assertEquals("~40%", IslandMath.text(IslandMetric.CPU, 40f, false, false, estimate = true))
        assertEquals("Bat —", IslandMath.text(IslandMetric.BATTERY, null, false, true))
    }
}
