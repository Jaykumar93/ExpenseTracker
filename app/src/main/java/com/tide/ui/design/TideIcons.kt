package com.tide.ui.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** One icon family, 24-unit grid, 1.75 stroke, round caps. Names match design/src/body.html. */
object TideIcons {
    private fun circle(cx: Float, cy: Float, r: Float): String =
        "M${cx - r} $cy a$r $r 0 1 0 ${2 * r} 0 a$r $r 0 1 0 ${-2 * r} 0"

    val paths: Map<String, List<String>> = mapOf(
        "bell" to listOf("M6 16v-5a6 6 0 0 1 12 0v5l1.5 2h-15z", "M10 21h4"),
        "home" to listOf("M3 11l9-8 9 8", "M5 10v10h14V10", "M10 20v-6h4v6"),
        "list" to listOf("M9 6h11M9 12h11M9 18h11", "M4.5 6h.01M4.5 12h.01M4.5 18h.01"),
        "plus" to listOf("M12 5v14M5 12h14"),
        "target" to listOf(circle(12f, 12f, 9f), circle(12f, 12f, 5f), "M12 12h.01"),
        "chart" to listOf("M12 3v9h9", "M20.5 15A9 9 0 1 1 9 3.5"),
        "food" to listOf("M7 3v7M5 3v4a2 2 0 0 0 4 0V3M7 10v11", "M17 3c-2 2-3 5-3 8h3v10"),
        "train" to listOf(
            "M8 3h8a3 3 0 0 1 3 3v8a3 3 0 0 1 -3 3H8a3 3 0 0 1 -3 -3V6a3 3 0 0 1 3 -3z",
            "M5 11h14M9 21l2-4M15 21l-2-4",
        ),
        "cart" to listOf(circle(9f, 20f, 1.5f), circle(18f, 20f, 1.5f), "M2 3h3l2.5 12h11l2-8H6"),
        "bill" to listOf("M6 3h12v18l-3-2-3 2-3-2-3 2z", "M9 8h6M9 12h6"),
        "bag" to listOf("M5 8h14l-1 12H6z", "M9 8a3 3 0 0 1 6 0"),
        "smile" to listOf(circle(12f, 12f, 9f), "M8 14a5 5 0 0 0 8 0M9 9h.01M15 9h.01"),
        "heart" to listOf("M12 20s-7-4.5-7-10a4 4 0 0 1 7-2.5A4 4 0 0 1 19 10c0 5.5-7 10-7 10z"),
        "spark" to listOf("M12 3l1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8z"),
        "msg" to listOf("M4 5h16v11H9l-5 4z"),
        "back" to listOf("M19 12H5M12 19l-7-7 7-7"),
        "search" to listOf(circle(11f, 11f, 7f), "M21 21l-4.3-4.3"),
        "x" to listOf("M6 6l12 12M18 6L6 18"),
        "check" to listOf("M5 12l5 5L20 7"),
        "chev" to listOf("M9 6l6 6-6 6"),
        "edit" to listOf("M4 20h4L19 9l-4-4L4 16z", "M13.5 6.5l4 4"),
        "trash" to listOf("M4 7h16M10 11v6M14 11v6M6 7l1 13h10l1-13M9 7V4h6v3"),
        "lock" to listOf(
            "M7 11h10a2 2 0 0 1 2 2v5a2 2 0 0 1 -2 2H7a2 2 0 0 1 -2 -2v-5a2 2 0 0 1 2 -2z",
            "M8 11V8a4 4 0 0 1 8 0v3",
        ),
        "battery" to listOf(
            "M5 8h12a2 2 0 0 1 2 2v5a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2v-5a2 2 0 0 1 2 -2z",
            "M22 11v3M7 12.5h6",
        ),
        "download" to listOf("M12 4v12M7 11l5 5 5-5M5 20h14"),
        "refresh" to listOf("M20 11a8 8 0 1 0-2.3 5.7M20 4v7h-7"),
        "alert" to listOf("M12 3l10 18H2z", "M12 10v5M12 18h.01"),
        "leaf" to listOf("M5 19C5 10 11 5 20 4c0 9-5 15-14 15z", "M5 19l7-7"),
        "wallet" to listOf(
            "M6 6h12a3 3 0 0 1 3 3v8a3 3 0 0 1 -3 3H6a3 3 0 0 1 -3 -3V9a3 3 0 0 1 3 -3z",
            "M3 10h18M16 15h2",
        ),
        "tag" to listOf("M3 12V4h8l9 9-8 8z", "M7.5 8h.01"),
        "repeat" to listOf("M17 2l3 3-3 3M20 5H8a4 4 0 0 0-4 4v1M7 22l-3-3 3-3M4 19h12a4 4 0 0 0 4-4v-1"),
        "clock" to listOf(circle(12f, 12f, 9f), "M12 7v5l3 2"),
        "shield" to listOf("M12 3l8 3v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"),
        "cloud" to listOf("M7 18a4 4 0 0 1-.5-8A6 6 0 0 1 18 9a4.5 4.5 0 0 1 .5 9z"),
        "layers" to listOf(
            "M5 14h14a2 2 0 0 1 2 2v2a2 2 0 0 1 -2 2H5a2 2 0 0 1 -2 -2v-2a2 2 0 0 1 2 -2z",
            "M6 10h12M9 6h6",
        ),
        "gear" to listOf("M18.69 9.95L21.45 10.33L21.45 13.67L18.69 14.05L18.18 15.29L19.86 17.51L17.51 19.86L15.29 18.18L14.05 18.69L13.67 21.45L10.33 21.45L9.95 18.69L8.71 18.18L6.49 19.86L4.14 17.51L5.82 15.29L5.31 14.05L2.55 13.67L2.55 10.33L5.31 9.95L5.82 8.71L4.14 6.49L6.49 4.14L8.71 5.82L9.95 5.31L10.33 2.55L13.67 2.55L14.05 5.31L15.29 5.82L17.51 4.14L19.86 6.49L18.18 8.71Z", circle(12f, 12f, 3f)),
        "sliders" to listOf("M4 7h10M18 7h2M4 17h2M10 17h10", circle(16f, 7f, 2f), circle(8f, 17f, 2f)),
        "merge" to listOf("M6 4v6a6 6 0 0 0 6 6h6M18 12l3 4-3 4M6 20V10"),
    )

    /** The icon name for a category. */
    fun forCategory(category: String?): String = when (category) {
        "Food" -> "food"
        "Transport" -> "train"
        "Groceries" -> "cart"
        "Bills" -> "bill"
        "Shopping" -> "bag"
        "Fun" -> "smile"
        "Health" -> "heart"
        else -> "tag"
    }
}

@Composable
fun TideIcon(name: String, modifier: Modifier = Modifier, tint: Color = Tide.colors.ink, size: Dp = 22.dp) {
    val parsed: List<Path> = remember(name) {
        (TideIcons.paths[name] ?: TideIcons.paths.getValue("tag")).map { PathParser().parsePathString(it).toPath() }
    }
    Canvas(modifier.size(size)) {
        val s = this.size.minDimension / 24f
        withTransform({ scale(s, s, Offset.Zero) }) {
            parsed.forEach { p ->
                drawPath(p, tint, style = Stroke(width = 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
