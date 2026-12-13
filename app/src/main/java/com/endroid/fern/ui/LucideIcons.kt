package com.endroid.fern.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * Two icons drawn after Lucide (https://lucide.dev, ISC licence) with a filled variant for the selected tab.
 * Each icon is a list of outline paths plus the paths to fill when selected. Filled paths use even-odd so
 * inner shapes (the door) are cut out.
 */
internal class LucideIcon(
    private val name: String,
    private val outline: List<String>,
    private val filled: List<String>
) {
    fun build(selected: Boolean): ImageVector {
        val b = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        if (selected) {
            filled.forEach {
                b.addPath(
                    pathData = addPathNodes(it),
                    pathFillType = PathFillType.EvenOdd,
                    fill = SolidColor(Color.Black),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        } else {
            outline.forEach {
                b.addPath(
                    pathData = addPathNodes(it),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round
                )
            }
        }
        return b.build()
    }

    @Composable
    fun vector(selected: Boolean): ImageVector = remember(selected) { build(selected) }
}

private const val HOUSE_BODY =
    "M3 10a2 2 0 0 1 .709-1.528l7-6a2 2 0 0 1 2.582 0l7 6A2 2 0 0 1 21 10v9a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"
private const val HOUSE_DOOR = "M15 21v-8a1 1 0 0 0-1-1h-4a1 1 0 0 0-1 1v8"

private fun rrect(x: Float, y: Float, w: Float, h: Float, r: Float): String =
    "M${x + r} ${y}H${x + w - r}A$r $r 0 0 1 ${x + w} ${y + r}V${y + h - r}A$r $r 0 0 1 ${x + w - r} ${y + h}" +
        "H${x + r}A$r $r 0 0 1 $x ${y + h - r}V${y + r}A$r $r 0 0 1 ${x + r} ${y}z"

internal object Lucide {
    val Home = LucideIcon(
        "house",
        outline = listOf(HOUSE_DOOR, HOUSE_BODY),
        // The door becomes a hole in the filled house.
        filled = listOf("$HOUSE_BODY M9 21v-8a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1v8z")
    )
    val Grid = LucideIcon(
        "layout-grid",
        outline = listOf(rrect(3f, 3f, 7f, 7f, 1f), rrect(14f, 3f, 7f, 7f, 1f), rrect(14f, 14f, 7f, 7f, 1f), rrect(3f, 14f, 7f, 7f, 1f)),
        filled = listOf(rrect(3f, 3f, 7f, 7f, 1f), rrect(14f, 3f, 7f, 7f, 1f), rrect(14f, 14f, 7f, 7f, 1f), rrect(3f, 14f, 7f, 7f, 1f))
    )
}
