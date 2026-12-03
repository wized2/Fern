package com.endroid.fern

import com.endroid.fern.monitor.MetricsParse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryEstimateTest {

    @Test
    fun dischargingUsesRemainingChargeOverDraw() {
        // 2000 mAh left at 500 mA draw = 4 h
        assertEquals(240, MetricsParse.batteryTimeEstimateMinutes(2_000_000L, 40, -500_000, false))
    }

    @Test
    fun currentSignIsIgnored() {
        assertEquals(
            MetricsParse.batteryTimeEstimateMinutes(2_000_000L, 40, -500_000, false),
            MetricsParse.batteryTimeEstimateMinutes(2_000_000L, 40, 500_000, false)
        )
    }

    @Test
    fun chargingEstimatesTimeToFull() {
        // 2000 mAh at 50% means 4000 mAh full; 2000 mAh to go at 1000 mA = 2 h
        assertEquals(120, MetricsParse.batteryTimeEstimateMinutes(2_000_000L, 50, 1_000_000, true))
    }

    @Test
    fun fullBatteryChargingIsZero() {
        assertEquals(0, MetricsParse.batteryTimeEstimateMinutes(4_000_000L, 100, 300_000, true))
    }

    @Test
    fun missingOrNoisyInputsGiveNull() {
        assertNull(MetricsParse.batteryTimeEstimateMinutes(null, 40, -500_000, false))
        assertNull(MetricsParse.batteryTimeEstimateMinutes(2_000_000L, 40, null, false))
        assertNull(MetricsParse.batteryTimeEstimateMinutes(2_000_000L, 40, -5_000, false))
        assertNull(MetricsParse.batteryTimeEstimateMinutes(2_000_000L, 0, -500_000, false))
    }

    @Test
    fun implausibleChargeUnitsGiveNull() {
        assertNull(MetricsParse.batteryTimeEstimateMinutes(3_000L, 40, -500_000, false))
        assertNull(MetricsParse.batteryTimeEstimateMinutes(50_000_000L, 40, -500_000, false))
    }

    @Test
    fun absurdlyLongEstimateGivesNull() {
        assertNull(MetricsParse.batteryTimeEstimateMinutes(5_000_000L, 90, -25_000, false))
    }
}
