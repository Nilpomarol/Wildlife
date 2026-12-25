package com.wildlife.feasibility.ui.album

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/** The outline icons of the prototype: 24dp, 1.7dp lines, round ends. */
object AlbumIcons {
    val Offline: ImageVector = icon(
        "M4 4l16 16M7.5 18H17M6.8 9.2A4.5 4.5 0 0 0 7.5 18M10 6.3A5.5 5.5 0 0 1 17 10.5a3.8 3.8 0 0 1 2.6 6",
    )
    val Clock: ImageVector = icon(
        "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM12 7.5V12l3 2",
    )
    val Photos: ImageVector = icon(
        "M5 4.5h14a1.5 1.5 0 0 1 1.5 1.5v12a1.5 1.5 0 0 1 -1.5 1.5h-14a1.5 1.5 0 0 1 -1.5 -1.5v-12a1.5 1.5 0 0 1 1.5 -1.5zM4 16l5-5 4 4 2.5-2.5 4.5 4M14 9a1.5 1.5 0 1 0 3 0a1.5 1.5 0 1 0 -3 0z",
    )
    val Album: ImageVector = icon(
        "M5.5 4h4a1.5 1.5 0 0 1 1.5 1.5v6a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-6a1.5 1.5 0 0 1 1.5 -1.5zM14.5 4h4a1.5 1.5 0 0 1 1.5 1.5v3a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-3a1.5 1.5 0 0 1 1.5 -1.5zM14.5 12h4a1.5 1.5 0 0 1 1.5 1.5v5a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-5a1.5 1.5 0 0 1 1.5 -1.5zM5.5 15h4a1.5 1.5 0 0 1 1.5 1.5v2a1.5 1.5 0 0 1 -1.5 1.5h-4a1.5 1.5 0 0 1 -1.5 -1.5v-2a1.5 1.5 0 0 1 1.5 -1.5z",
    )
    val Compass: ImageVector = icon(
        "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM15.5 8.5l-2 5-5 2 2-5z",
    )
    val Camera: ImageVector = icon(
        "M4 8h3.5L9 5.5h6L16.5 8H20v11H4zM8.5 13a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z",
    )
    val Back: ImageVector = icon(
        "M14.5 5.5L8 12l6.5 6.5",
    )
    val Next: ImageVector = icon(
        "M9.5 5.5L16 12l-6.5 6.5",
    )
    val Down: ImageVector = icon(
        "M6 9.5l6 6 6-6",
    )
    val Map: ImageVector = icon(
        "M9 5L4 7v12l5-2 6 2 5-2V5l-5 2zM9 5v12M15 7v12",
    )
    val Timeline: ImageVector = icon(
        "M7 5v14M11 7h8M11 12h8M11 17h5",
        dots = "M5.4 7a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0zM5.4 12a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0zM5.4 17a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z",
    )
    val Settings: ImageVector = icon(
        "M4 7h9M17 7h3M4 17h3M11 17h9M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0zM7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
    )
    val Index: ImageVector = icon(
        "M5 5h3v3H5zM10.5 5h3v3h-3zM16 5h3v3h-3zM5 10.5h3v3H5zM10.5 10.5h3v3h-3zM16 10.5h3v3h-3zM5 16h3v3H5zM10.5 16h3v3h-3z",
    )
    val Search: ImageVector = icon(
        "M4.5 10.5a6 6 0 1 0 12 0a6 6 0 1 0 -12 0zM15 15l5 5",
    )
    val Close: ImageVector = icon(
        "M6 6l12 12M18 6L6 18",
    )
    val Check: ImageVector = icon(
        "M5 12.5l4.5 4.5L19 7.5",
    )
    val Plus: ImageVector = icon(
        "M12 6v12M6 12h12",
    )
    val Minus: ImageVector = icon(
        "M6 12h12",
    )
    val Star: ImageVector = icon(
        "M12 4l2.3 5 5.5.6-4.1 3.7 1.2 5.4L12 16l-4.9 2.7 1.2-5.4L4.2 9.6 9.7 9z",
    )

    private fun icon(lines: String, dots: String? = null): ImageVector =
        ImageVector.Builder(
            defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f,
        ).apply {
            addPath(
                pathData = addPathNodes(lines),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.7f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
            if (dots != null) addPath(addPathNodes(dots), fill = SolidColor(Color.Black))
        }.build()
}
