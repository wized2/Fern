package com.endroid.fern

import com.endroid.fern.monitor.DetailMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DetailMathTest {

    @Test fun meminfoParsesKbValuesAndSkipsJunk() {
        val text = """
            MemTotal:        7912344 kB
            MemAvailable:    3011220 kB
            SwapTotal:       2097148 kB
            HugePages_Total:       0
            not a line
            Broken: abc kB
        """.trimIndent()
        val m = DetailMath.parseMeminfo(text)
        assertEquals(7912344L, m["MemTotal"])
        assertEquals(3011220L, m["MemAvailable"])
        assertEquals(2097148L, m["SwapTotal"])
        assertEquals(0L, m["HugePages_Total"])
        assertNull(m["Broken"])
        assertEquals(4, m.size)
    }

    @Test fun meminfoOfEmptyTextIsEmpty() {
        assertEquals(0, DetailMath.parseMeminfo("").size)
    }

    @Test fun fsTypeFindsTheMountPoint() {
        val mounts = """
            /dev/block/dm-5 /data f2fs rw,lazytime 0 0
            /dev/block/dm-3 /system ext4 ro 0 0
        """.trimIndent()
        assertEquals("f2fs", DetailMath.fsTypeFor(mounts, "/data"))
        assertEquals("ext4", DetailMath.fsTypeFor(mounts, "/system"))
        assertNull(DetailMath.fsTypeFor(mounts, "/cache"))
        assertNull(DetailMath.fsTypeFor("", "/data"))
    }

    @Test fun ssidIsCleanedOrHidden() {
        assertEquals("HomeNet", DetailMath.cleanSsid("\"HomeNet\""))
        assertEquals("Cafe Wi-Fi", DetailMath.cleanSsid("  Cafe Wi-Fi "))
        assertNull(DetailMath.cleanSsid("<unknown ssid>"))
        assertNull(DetailMath.cleanSsid("<UNKNOWN SSID>"))
        assertNull(DetailMath.cleanSsid("0x"))
        assertNull(DetailMath.cleanSsid(""))
        assertNull(DetailMath.cleanSsid("   "))
        assertNull(DetailMath.cleanSsid(null))
    }

    @Test fun wifiBandFromFrequency() {
        assertEquals("2.4 GHz", DetailMath.wifiBand(2437))
        assertEquals("5 GHz", DetailMath.wifiBand(5180))
        assertEquals("6 GHz", DetailMath.wifiBand(5955))
        assertNull(DetailMath.wifiBand(900))
        assertNull(DetailMath.wifiBand(null))
    }

    @Test fun signalLabelBoundaries() {
        assertEquals("Excellent", DetailMath.signalLabel(-50))
        assertEquals("Good", DetailMath.signalLabel(-51))
        assertEquals("Good", DetailMath.signalLabel(-60))
        assertEquals("Fair", DetailMath.signalLabel(-70))
        assertEquals("Weak", DetailMath.signalLabel(-71))
    }

    @Test fun wifiStandardNames() {
        assertEquals("Wi‑Fi 5", DetailMath.wifiStandard(5, 5180))
        assertEquals("Wi‑Fi 6", DetailMath.wifiStandard(6, 5180))
        assertEquals("Wi‑Fi 6E", DetailMath.wifiStandard(6, 6115))
        assertEquals("Wi‑Fi 7", DetailMath.wifiStandard(8, null))
        assertNull(DetailMath.wifiStandard(0, 2437))
    }

    @Test fun cellGenerations() {
        assertEquals("2G", DetailMath.cellGeneration(2))
        assertEquals("3G", DetailMath.cellGeneration(15))
        assertEquals("4G (LTE)", DetailMath.cellGeneration(13))
        assertEquals("5G", DetailMath.cellGeneration(20))
        assertNull(DetailMath.cellGeneration(0))
        assertNull(DetailMath.cellGeneration(99))
    }

    @Test fun pluggedSourceFromBitMask() {
        assertNull(DetailMath.pluggedSource(0))
        assertEquals("AC", DetailMath.pluggedSource(1))
        assertEquals("USB", DetailMath.pluggedSource(2))
        assertEquals("Wireless", DetailMath.pluggedSource(4))
        assertEquals("AC + USB", DetailMath.pluggedSource(3))
    }

    @Test fun batteryStatusNames() {
        assertEquals("Charging", DetailMath.batteryStatus(2))
        assertEquals("Discharging", DetailMath.batteryStatus(3))
        assertEquals("Not charging", DetailMath.batteryStatus(4))
        assertEquals("Full", DetailMath.batteryStatus(5))
        assertEquals("Unknown", DetailMath.batteryStatus(1))
    }
}
