package com.example.myapplication.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** Rep icon set: 24dp, single stroke at 1.75, round caps, no fills. Tinted by Icon(). */
object RepIcons {
    val Dumbbell = stroke("dumbbell", "M6.5 7v10M3.5 9.5v5M17.5 7v10M20.5 9.5v5M6.5 12h11")
    val Apple = stroke(
        "apple",
        "M12 7.5c-2.5-1.8-7-1.2-7 4 0 5 3 8.5 5 8.5 1 0 1.3-.5 2-.5s1 .5 2 .5c2 0 5-3.5 5-8.5 0-5.2-4.5-5.8-7-4z",
        "M12 7.5c0-2 1-3.8 3-4.5",
    )
    val Trophy = stroke(
        "trophy",
        "M8 4h8v5a4 4 0 0 1-8 0V4zM8 6H5.5a2.5 2.5 0 0 0 2.6 3.8M16 6h2.5a2.5 2.5 0 0 1-2.6 3.8M12 13v4M8.5 20.5h7M10 17h4",
    )
    val Flame = stroke(
        "flame",
        "M12 3c1 4 6 5.5 6 11a6 6 0 0 1-12 0c0-3 1.8-4.6 3-6 .4 2 1.5 3 3 3 0-3-1-5 0-8z",
    )
    val History = stroke("history", "M4.5 12a7.5 7.5 0 1 0 2.2-5.3M4.5 4.5v3.5H8M12 8v4l2.75 1.75")
    val ArrowRight = stroke("arrow-right", "M5 12h14M13 6l6 6-6 6")
    val Back = stroke("back", "M19 12H5M11 6l-6 6 6 6")
    val User = stroke(
        "user",
        "M16 8a4 4 0 1 1-8 0 4 4 0 0 1 8 0z",
        "M4.5 20.5c1-3.8 4-5.5 7.5-5.5s6.5 1.7 7.5 5.5",
    )
    val Settings = stroke(
        "settings",
        "M4 6h9M17 6h3M4 12h3M11 12h9M4 18h11M19 18h1",
        "M17 6a2 2 0 1 1-4 0 2 2 0 0 1 4 0zM11 12a2 2 0 1 1-4 0 2 2 0 0 1 4 0zM19 18a2 2 0 1 1-4 0 2 2 0 0 1 4 0z",
    )
    val Camera = stroke(
        "camera",
        "M4 8.5A1.5 1.5 0 0 1 5.5 7h2l1.5-2h6l1.5 2h2A1.5 1.5 0 0 1 20 8.5v9a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 17.5z",
        "M15.5 12.5a3.5 3.5 0 1 1-7 0 3.5 3.5 0 0 1 7 0z",
    )
    val Sun = stroke(
        "sun",
        "M16 12a4 4 0 1 1-8 0 4 4 0 0 1 8 0z",
        "M12 2.5v2M12 19.5v2M4.6 4.6l1.4 1.4M18 18l1.4 1.4M2.5 12h2M19.5 12h2M4.6 19.4L6 18M18 6l1.4-1.4",
    )
    val Moon = stroke("moon", "M19 14.5A7.5 7.5 0 0 1 9.5 5a7.5 7.5 0 1 0 9.5 9.5z")
    val Scale = stroke("scale", "M4 8a4 4 0 0 1 4-4h8a4 4 0 0 1 4 4v8a4 4 0 0 1-4 4H8a4 4 0 0 1-4-4z", "M9 9.5a4 4 0 0 1 6 0M12 9.5v2")
    val Bolt = stroke("bolt", "M13 3L5 13.5h6L10 21l8-10.5h-6L13 3z")
    val Calendar = stroke(
        "calendar",
        "M6.5 5.5h11A2.5 2.5 0 0 1 20 8v9.5a2.5 2.5 0 0 1-2.5 2.5h-11A2.5 2.5 0 0 1 4 17.5V8a2.5 2.5 0 0 1 2.5-2.5z",
        "M4 10h16M8.5 3.5v4M15.5 3.5v4",
    )
    val Trash = stroke("trash", "M5 7h14M10 7V4.5h4V7M7 7l1 13h8l1-13")
    val Pencil = stroke("pencil", "M4.5 19.5l1-4.5L16 4.5l3.5 3.5L9 18.5zM13.5 7l3.5 3.5")
    val Info = stroke("info", "M20.5 12a8.5 8.5 0 1 1-17 0 8.5 8.5 0 0 1 17 0zM12 11v5.5M12 7.5v.01")
    val Chevron = stroke("chevron", "M9.5 6l6 6-6 6")
    val Pulse = stroke("pulse", "M3 12h4l2.5-6 5 12 2.5-6H21")
    val Heart = stroke("heart", "M12 19.5s-7.5-4.6-7.5-10.2A4.3 4.3 0 0 1 12 6.6a4.3 4.3 0 0 1 7.5 2.7c0 5.6-7.5 10.2-7.5 10.2z")
    val Ruler = stroke("ruler", "M4.5 16.5l12-12 3 3-12 12z", "M8 13l1.5 1.5M10.5 10.5l1.5 1.5M13 8l1.5 1.5")
    val Plus = stroke("plus", "M12 5v14M5 12h14")
    val Minus = stroke("minus", "M5 12h14")
    val Shuffle = stroke("shuffle", "M4 7h3.5c4.5 0 4.5 10 9 10H20M4 17h3.5c1.6 0 2.6-1.3 3.4-3M13.1 10c.8-1.7 1.8-3 3.4-3H20M17.5 4.5L20 7l-2.5 2.5M17.5 14.5L20 17l-2.5 2.5")

    private fun stroke(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f,
        ).apply {
            paths.forEach { d ->
                addPath(
                    pathData = addPathNodes(d),
                    fill = null,
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
}
