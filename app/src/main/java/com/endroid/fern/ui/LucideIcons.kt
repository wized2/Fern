package com.endroid.fern.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Icons from Lucide (https://lucide.dev, ISC licence), converted to path data so no library is needed.
 * They are outlines, so "selected" is shown with a heavier stroke instead of a filled shape.
 */
internal class LucideIcon(private val name: String, private val paths: List<String>) {
    fun build(strokeWidth: Float = 2f): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        paths.forEach {
            b.addPath(
                pathData = addPathNodes(it),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = strokeWidth,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            )
        }
        return b.build()
    }

    @Composable
    fun vector(strokeWidth: Float = 2f): ImageVector = remember(strokeWidth) { build(strokeWidth) }
}

internal object Lucide {
    val Home = LucideIcon(
        "house",
        listOf(
        "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8",
        "M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"
        )
    )
    val Cpu = LucideIcon(
        "cpu",
        listOf(
        "M12 20v2",
        "M12 2v2",
        "M17 20v2",
        "M17 2v2",
        "M2 12h2",
        "M2 17h2",
        "M2 7h2",
        "M20 12h2",
        "M20 17h2",
        "M20 7h2",
        "M7 20v2",
        "M7 2v2",
        "M6.0 4.0H18.0A2.0 2.0 0 0 1 20.0 6.0V18.0A2.0 2.0 0 0 1 18.0 20.0H6.0A2.0 2.0 0 0 1 4.0 18.0V6.0A2.0 2.0 0 0 1 6.0 4.0z",
        "M9.0 8.0H15.0A1.0 1.0 0 0 1 16.0 9.0V15.0A1.0 1.0 0 0 1 15.0 16.0H9.0A1.0 1.0 0 0 1 8.0 15.0V9.0A1.0 1.0 0 0 1 9.0 8.0z"
        )
    )
    val Grid = LucideIcon(
        "layout-grid",
        listOf(
        "M4.0 3.0H9.0A1.0 1.0 0 0 1 10.0 4.0V9.0A1.0 1.0 0 0 1 9.0 10.0H4.0A1.0 1.0 0 0 1 3.0 9.0V4.0A1.0 1.0 0 0 1 4.0 3.0z",
        "M15.0 3.0H20.0A1.0 1.0 0 0 1 21.0 4.0V9.0A1.0 1.0 0 0 1 20.0 10.0H15.0A1.0 1.0 0 0 1 14.0 9.0V4.0A1.0 1.0 0 0 1 15.0 3.0z",
        "M15.0 14.0H20.0A1.0 1.0 0 0 1 21.0 15.0V20.0A1.0 1.0 0 0 1 20.0 21.0H15.0A1.0 1.0 0 0 1 14.0 20.0V15.0A1.0 1.0 0 0 1 15.0 14.0z",
        "M4.0 14.0H9.0A1.0 1.0 0 0 1 10.0 15.0V20.0A1.0 1.0 0 0 1 9.0 21.0H4.0A1.0 1.0 0 0 1 3.0 20.0V15.0A1.0 1.0 0 0 1 4.0 14.0z"
        )
    )
    val More = LucideIcon(
        "ellipsis",
        listOf(
        "M11.0 12.0A1.0 1.0 0 1 0 13.0 12.0A1.0 1.0 0 1 0 11.0 12.0z",
        "M18.0 12.0A1.0 1.0 0 1 0 20.0 12.0A1.0 1.0 0 1 0 18.0 12.0z",
        "M4.0 12.0A1.0 1.0 0 1 0 6.0 12.0A1.0 1.0 0 1 0 4.0 12.0z"
        )
    )
    val Chart = LucideIcon(
        "chart-line",
        listOf(
        "M3 3v16a2 2 0 0 0 2 2h16",
        "m19 9-5 5-4-4-3 3"
        )
    )
    val Flask = LucideIcon(
        "flask-conical",
        listOf(
        "M14 2v6a2 2 0 0 0 .245.96l5.51 10.08A2 2 0 0 1 18 22H6a2 2 0 0 1-1.755-2.96l5.51-10.08A2 2 0 0 0 10 8V2",
        "M6.453 15h11.094",
        "M8.5 2h7"
        )
    )
    val Activity = LucideIcon(
        "activity",
        listOf(
        "M22 12h-2.48a2 2 0 0 0-1.93 1.46l-2.35 8.36a.25.25 0 0 1-.48 0L9.24 2.18a.25.25 0 0 0-.48 0l-2.35 8.36A2 2 0 0 1 4.49 12H2"
        )
    )
    val Settings = LucideIcon(
        "settings",
        listOf(
        "M9.671 4.136a2.34 2.34 0 0 1 4.659 0 2.34 2.34 0 0 0 3.319 1.915 2.34 2.34 0 0 1 2.33 4.033 2.34 2.34 0 0 0 0 3.831 2.34 2.34 0 0 1-2.33 4.033 2.34 2.34 0 0 0-3.319 1.915 2.34 2.34 0 0 1-4.659 0 2.34 2.34 0 0 0-3.32-1.915 2.34 2.34 0 0 1-2.33-4.033 2.34 2.34 0 0 0 0-3.831A2.34 2.34 0 0 1 6.35 6.051a2.34 2.34 0 0 0 3.319-1.915",
        "M9.0 12.0A3.0 3.0 0 1 0 15.0 12.0A3.0 3.0 0 1 0 9.0 12.0z"
        )
    )
    val Layers = LucideIcon(
        "layers",
        listOf(
        "M12.83 2.18a2 2 0 0 0-1.66 0L2.6 6.08a1 1 0 0 0 0 1.83l8.58 3.91a2 2 0 0 0 1.66 0l8.58-3.9a1 1 0 0 0 0-1.83z",
        "M2 12a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 12",
        "M2 17a1 1 0 0 0 .58.91l8.6 3.91a2 2 0 0 0 1.65 0l8.58-3.9A1 1 0 0 0 22 17"
        )
    )
    val Info = LucideIcon(
        "info",
        listOf(
        "M2.0 12.0A10.0 10.0 0 1 0 22.0 12.0A10.0 10.0 0 1 0 2.0 12.0z",
        "M12 16v-4",
        "M12 8h.01"
        )
    )
}
