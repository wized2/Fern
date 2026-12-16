package com.endroid.fern

import com.endroid.fern.widget.WidgetMath
import com.endroid.fern.widget.WidgetStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetMathTest {
    @Test fun styles() {
        assertEquals(WidgetStyle.Pill, WidgetMath.styleFor(false, 250, 56))
        assertEquals(WidgetStyle.Pill, WidgetMath.styleFor(true, 300, 80))
        assertEquals(WidgetStyle.Tile, WidgetMath.styleFor(false, 160, 160))
        assertEquals(WidgetStyle.BatteryTile, WidgetMath.styleFor(true, 160, 160))
        assertEquals(WidgetStyle.Tile, WidgetMath.styleFor(false, 110, 200))
        assertEquals(WidgetStyle.Pill, WidgetMath.styleFor(false, 400, 120))
    }

    @Test fun stylesAtHeightAndAspectRatioCutoffs() {
        assertEquals(WidgetStyle.Pill, WidgetMath.styleFor(true, 113, 91))
        assertEquals(WidgetStyle.BatteryTile, WidgetMath.styleFor(true, 113, 92))
        assertEquals(WidgetStyle.Tile, WidgetMath.styleFor(false, 246, 95))
        assertEquals(WidgetStyle.Pill, WidgetMath.styleFor(false, 247, 95))
    }

    @Test fun overviewRows() {
        assertEquals(1, WidgetMath.overviewRows(60))
        assertEquals(2, WidgetMath.overviewRows(112))
        assertEquals(3, WidgetMath.overviewRows(170))
        assertEquals(3, WidgetMath.overviewRows(400))
    }

    @Test fun bitmapScale() {
        assertEquals(1f, WidgetMath.bitmapScale(800, 400), 0f)
        val s = WidgetMath.bitmapScale(2400, 1600)
        assertTrue(s < 1f)
        assertTrue(2400 * s * 1600 * s <= WidgetMath.MAX_BITMAP_PIXELS * 1.01f)
    }

    @Test fun bitmapScaleHandlesMorePixelsThanAnIntCanHold() {
        // 60,000 x 37,500 shrinks to 1,200 x 750 at the 900,000 pixel limit.
        assertEquals(0.02f, WidgetMath.bitmapScale(60_000, 37_500, maxPixels = 900_000), 0.000001f)
    }

    @Test fun capsule() {
        assertEquals(0f, WidgetMath.capsuleWidth(300f, 40f, 0), 0f)
        assertEquals(40f, WidgetMath.capsuleWidth(300f, 40f, 5), 0f)
        assertEquals(150f, WidgetMath.capsuleWidth(300f, 40f, 50), 0f)
        assertEquals(300f, WidgetMath.capsuleWidth(300f, 40f, 100), 0f)
    }

    @Test fun textFitsExactlyAtTheMinimum() {
        val size = WidgetMath.fitTextSize(8.25f, 8f, 80f) { it * 10f }
        assertEquals(8f, size, 0f)
    }

    @Test fun textFit() {
        val measure = { size: Float -> size * 10f }
        assertEquals(20f, WidgetMath.fitTextSize(20f, 8f, 300f, measure), 0f)
        assertTrue(WidgetMath.fitTextSize(20f, 8f, 100f, measure) <= 10f)
        assertEquals(8f, WidgetMath.fitTextSize(20f, 8f, 1f, measure), 0f)
    }
}
