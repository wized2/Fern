package com.endroid.fern

import com.endroid.fern.monitor.IslandMath
import com.endroid.fern.monitor.IslandMetric
import org.junit.Assert.assertEquals
import org.junit.Test

class IslandMathTest {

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
