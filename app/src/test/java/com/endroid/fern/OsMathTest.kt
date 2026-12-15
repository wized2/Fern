package com.endroid.fern

import com.endroid.fern.monitor.OsMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OsMathTest {

    @Test fun versionNames() {
        assertEquals("Android 12 (Snow Cone)", OsMath.versionName(31))
        assertEquals("Android 11 (Red Velvet Cake)", OsMath.versionName(30))
        assertEquals("API 99", OsMath.versionName(99))
    }

    @Test fun parsesGetprop() {
        val m = OsMath.parseGetprop(
            "[ro.treble.enabled]: [true]\n[ro.build.ab_update]: [false]\nnoise line\n[empty.prop]: []\n"
        )
        assertEquals("true", m["ro.treble.enabled"])
        assertEquals("false", m["ro.build.ab_update"])
        assertEquals("", m["empty.prop"])
        assertNull(m["noise line"])
    }

    @Test fun truthyValues() {
        assertEquals(true, OsMath.isTrue("true"))
        assertEquals(true, OsMath.isTrue("1"))
        assertEquals(false, OsMath.isTrue("false"))
        assertNull(OsMath.isTrue(""))
        assertNull(OsMath.isTrue(null))
        assertNull(OsMath.isTrue("maybe"))
    }

    @Test fun bootloaderState() {
        assertEquals(true, OsMath.bootloaderLocked(mapOf("ro.boot.vbmeta.device_state" to "locked")))
        assertEquals(false, OsMath.bootloaderLocked(mapOf("ro.boot.vbmeta.device_state" to "unlocked")))
        assertEquals(true, OsMath.bootloaderLocked(mapOf("ro.boot.flash.locked" to "1")))
        assertNull(OsMath.bootloaderLocked(emptyMap()))
    }

    @Test fun verifiedBoot() {
        assertEquals("Green", OsMath.verifiedBootState("green"))
        assertNull(OsMath.verifiedBootState(""))
        assertNull(OsMath.verifiedBootState(null))
    }

    @Test fun deepSleep() {
        assertEquals(34, OsMath.deepSleepPercent(1000, 660))
        assertEquals(0, OsMath.deepSleepPercent(1000, 1000))
        assertEquals(0, OsMath.deepSleepPercent(0, 0))
        assertEquals(0, OsMath.deepSleepPercent(1000, 2000))
    }

    @Test fun durations() {
        assertEquals("7d 1h 21m", OsMath.duration(((7L * 24 + 1) * 60 + 21) * 60 * 1000 + 21_000))
        assertEquals("2h 05m".replace("05", "5"), OsMath.duration(2 * 3_600_000L + 5 * 60_000L))
        assertEquals("45s", OsMath.duration(45_000))
        assertEquals("0s", OsMath.duration(-5))
    }

    @Test fun architectureNames() {
        assertEquals("aarch64 (64-bit)", OsMath.architecture(listOf("arm64-v8a", "armeabi-v7a")))
        assertEquals("ARM (32-bit)", OsMath.architecture(listOf("armeabi-v7a")))
        assertEquals("x86_64 (64-bit)", OsMath.architecture(listOf("x86_64", "x86")))
        assertTrue(OsMath.architecture(emptyList()).isNotEmpty())
    }
}
