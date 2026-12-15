package com.endroid.fern

import com.endroid.fern.ui.theme.HexColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HexColorTest {

    @Test fun parsesSixDigits() {
        assertEquals(0xFF1B7A3D.toInt(), HexColor.parse("#1B7A3D"))
        assertEquals(0xFF1B7A3D.toInt(), HexColor.parse("1b7a3d"))
        assertEquals(0xFF1B7A3D.toInt(), HexColor.parse("  #1b7a3d "))
    }

    @Test fun parsesThreeDigitsAndIgnoresAlpha() {
        assertEquals(0xFFAABBCC.toInt(), HexColor.parse("#ABC"))
        assertEquals(0xFF1B7A3D.toInt(), HexColor.parse("#801B7A3D"))
    }

    @Test fun rejectsBadInput() {
        assertNull(HexColor.parse(""))
        assertNull(HexColor.parse("#"))
        assertNull(HexColor.parse("#12"))
        assertNull(HexColor.parse("#12345"))
        assertNull(HexColor.parse("#GGGGGG"))
        assertNull(HexColor.parse("blue"))
    }

    @Test fun formats() {
        assertEquals("#1B7A3D", HexColor.format(0xFF1B7A3D.toInt()))
        assertEquals("#000001", HexColor.format(0xFF000001.toInt()))
    }
}
