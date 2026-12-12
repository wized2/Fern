package com.endroid.fern

import com.endroid.fern.monitor.CameraMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CameraMathTest {

    @Test fun megapixelsRound() {
        assertEquals(13, CameraMath.megapixels(4224, 3136))
        assertEquals(8, CameraMath.megapixels(3264, 2448))
    }

    @Test fun pixelSize() {
        assertEquals(1.11f, CameraMath.pixelSizeUm(4.69f, 4224)!!, 0.01f)
        assertNull(CameraMath.pixelSizeUm(0f, 4224))
        assertNull(CameraMath.pixelSizeUm(4.69f, 0))
    }

    @Test fun focalEquivalent() {
        // 4.69 x 3.48 mm sensor (a 1/2.7" type) with a 3.64 mm lens is a 27 mm equivalent
        assertEquals(27f, CameraMath.focal35mm(3.64f, 4.69f, 3.48f)!!, 0.5f)
        assertNull(CameraMath.focal35mm(0f, 5f, 4f))
        assertNull(CameraMath.focal35mm(3f, 0f, 0f))
    }

    @Test fun sensorFormat() {
        assertEquals("1/2.7\"", CameraMath.sensorFormat(4.69f, 3.48f))
        assertNull(CameraMath.sensorFormat(0f, 0f))
        assertNotNull(CameraMath.sensorFormat(13.2f, 8.8f))
    }

    @Test fun shutterFormatting() {
        assertEquals("1/10000 s", CameraMath.shutter(100_000L))
        assertEquals("1/2.9 s", CameraMath.shutter(345_000_000L))
        assertEquals("30 s", CameraMath.shutter(30_000_000_000L))
        assertEquals("1/10000 - 1/2.9 s", CameraMath.shutterRange(100_000L, 345_000_000L))
    }

    @Test fun labels() {
        assertEquals("ƒ/2.2", CameraMath.aperture(2.2f))
        assertEquals("Rear", CameraMath.facingName(1))
        assertEquals("Front", CameraMath.facingName(0))
        assertEquals("Full", CameraMath.hardwareLevel(1))
    }
}
