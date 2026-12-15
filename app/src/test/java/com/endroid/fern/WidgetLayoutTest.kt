package com.endroid.fern

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Widget layouts are inflated by the launcher through RemoteViews, which only allows a short list of
 * views. Anything else (a plain View, Space, ConstraintLayout) shows "Can't load widget" on the phone,
 * so this fails the build before that can ship.
 */
class WidgetLayoutTest {
    private val allowed = setOf(
        "FrameLayout", "LinearLayout", "RelativeLayout", "GridLayout",
        "AnalogClock", "Button", "Chronometer", "ImageButton", "ImageView", "ProgressBar",
        "TextClock", "TextView", "ViewFlipper", "ListView", "GridView", "StackView",
        "AdapterViewFlipper", "ViewStub"
    )

    @Test fun widgetLayoutsOnlyUseRemoteViewsClasses() {
        val dir = listOf("src/main/res/layout", "app/src/main/res/layout").map { File(it) }.first { it.isDirectory }
        val files = dir.listFiles { f -> f.name.startsWith("widget_") && f.extension == "xml" }.orEmpty()
        assertTrue("no widget layouts found", files.isNotEmpty())
        files.forEach { f ->
            Regex("<([A-Za-z][A-Za-z0-9.]*)").findAll(f.readText()).forEach { m ->
                assertTrue("${f.name} uses ${m.groupValues[1]}, which RemoteViews cannot load", m.groupValues[1] in allowed)
            }
        }
    }
}
