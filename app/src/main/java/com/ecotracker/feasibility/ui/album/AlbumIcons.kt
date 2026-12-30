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
    val Home: ImageVector = icon(
        "M4 11l8-6.5 8 6.5v8.5h-5.5V14h-5v5.5H4z",
    )
    val Paw: ImageVector = icon(
        "M12 12.5c-2.5 0-5 2.5-5 4.7 0 1.5 1.1 2.3 2.4 2.3 1 0 1.7-.5 2.6-.5s1.6.5 2.6.5c1.3 0 2.4-.8 2.4-2.3 0-2.2-2.5-4.7-5-4.7zM3.7 11.3a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0zM7.6 6.8a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0zM13 6.8a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0zM16.9 11.3a1.7 1.7 0 1 0 3.4 0a1.7 1.7 0 1 0 -3.4 0z",
    )
    val Globe: ImageVector = icon(
        "M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM3.5 12h17M12 3.5c2.5 2.4 3.8 5.2 3.8 8.5s-1.3 6.1-3.8 8.5c-2.5-2.4-3.8-5.2-3.8-8.5s1.3-6.1 3.8-8.5z",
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
    val NoMap: ImageVector = icon(
        "M9 5L4 7v12l5-2 6 2 5-2V5l-5 2zM9 5v12M15 7v12M3 3l18 18",
    )
    val Timeline: ImageVector = icon(
        "M7 5v14M11 7h8M11 12h8M11 17h5",
        dots = "M5.4 7a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0zM5.4 12a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0zM5.4 17a1.6 1.6 0 1 0 3.2 0a1.6 1.6 0 1 0 -3.2 0z",
    )
    val Settings: ImageVector = icon(
        "M4 7h9M17 7h3M4 17h3M11 17h9M13 7a2 2 0 1 0 4 0a2 2 0 1 0 -4 0zM7 17a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
    )
    val Calendar: ImageVector = icon(
        "M4.5 6h15v13.5h-15zM4.5 10.5h15M8.5 3.5V7M15.5 3.5V7",
    )
    /** Everything that a map has, in view. */
    val Whole: ImageVector = icon(
        "M4 9V5a1 1 0 0 1 1 -1h4M15 4h4a1 1 0 0 1 1 1v4M20 15v4a1 1 0 0 1 -1 1h-4M9 20H5a1 1 0 0 1 -1 -1v-4",
        dots = "M9.6 12a2.4 2.4 0 1 0 4.8 0a2.4 2.4 0 1 0 -4.8 0z",
    )
    /** Where the phone is. */
    val Locate: ImageVector = icon(
        "M6 12a6 6 0 1 0 12 0a6 6 0 1 0 -12 0zM12 3v3M12 18v3M3 12h3M18 12h3",
        dots = "M10 12a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
    )
    val Place: ImageVector = icon(
        "M12 20.5c-4-4.2-6-7.3-6-10.3a6 6 0 1 1 12 0c0 3-2 6.1-6 10.3zM10 10a2 2 0 1 0 4 0a2 2 0 1 0 -4 0z",
    )
    val Route: ImageVector = icon(
        "M7.5 18H16a3 3 0 0 0 0-6H8a3 3 0 0 1 0-6h8.5",
        dots = "M4 18a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0zM16.4 6a1.8 1.8 0 1 0 3.6 0a1.8 1.8 0 1 0 -3.6 0z",
    )
    val TwoColumns: ImageVector = icon(
        "M4 5h6.5v14H4zM13.5 5H20v14h-6.5z",
    )
    val ThreeColumns: ImageVector = icon(
        "M3.5 5H7v14H3.5zM10.2 5h3.6v14h-3.6zM17 5h3.5v14H17z",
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
    /** What the community has confirmed. */
    val Seal: ImageVector = icon(
        "M12.0 2.8L14.4 4.5L17.4 4.6L18.4 7.4L20.7 9.2L19.9 12.0L20.7 14.8L18.4 16.6L17.4 19.4L14.4 19.5L12.0 21.2L9.6 19.5L6.6 19.4L5.6 16.6L3.3 14.8L4.1 12.0L3.3 9.2L5.6 7.4L6.6 4.6L9.6 4.5zM8.3 12.3l2.5 2.5 4.9-5.2",
    )
    /** A question to the community. */
    val Question: ImageVector = icon(
        "M5.5 4.5h13a2 2 0 0 1 2 2v8a2 2 0 0 1 -2 2h-6.5l-4.5 4v-4h-2a2 2 0 0 1 -2 -2v-8a2 2 0 0 1 2 -2zM9.9 8.8a2.1 2.1 0 1 1 3 2c-.7 .4 -.9 .7 -.9 1.3M12 14.1v.05",
    )
    /** Only a record of the user's own. */
    val Notebook: ImageVector = icon(
        "M7 4h10.5a1 1 0 0 1 1 1v14a1 1 0 0 1 -1 1h-10.5a1.5 1.5 0 0 1 -1.5 -1.5v-13a1.5 1.5 0 0 1 1.5 -1.5zM8.8 4v16M12 8.5h3.5M12 12h3.5M4 8h3M4 12h3M4 16h3",
    )
    val Plus: ImageVector = icon(
        "M12 6v12M6 12h12",
    )
    val Minus: ImageVector = icon(
        "M6 12h12",
    )
    /** An Icon of a region. The star is for its Essentials. */
    val Crown: ImageVector = icon(
        "M4.5 8l3.9 3.6L12 5.5l3.6 6.1L19.5 8l-1.4 8.5H5.9zM6 19.5h12",
    )
    val Star: ImageVector = icon(
        "M12 4l2.3 5 5.5.6-4.1 3.7 1.2 5.4L12 16l-4.9 2.7 1.2-5.4L4.2 9.6 9.7 9z",
    )

    val Edit: ImageVector = icon(
        "M4.5 19.5l1-4.2L15.8 5a1.6 1.6 0 0 1 2.3 0l.9.9a1.6 1.6 0 0 1 0 2.3L8.7 18.5zM13.8 7l3.2 3.2",
    )
    val NoEdit: ImageVector = icon(
        "M4.5 19.5l1-4.2L15.8 5a1.6 1.6 0 0 1 2.3 0l.9.9a1.6 1.6 0 0 1 0 2.3L8.7 18.5zM4 4l16 16",
    )
    val Eye: ImageVector = icon(
        "M2.8 12C5 7.9 8.2 5.8 12 5.8S19 7.9 21.2 12C19 16.1 15.8 18.2 12 18.2S5 16.1 2.8 12zM12 9.2a2.8 2.8 0 1 1 0 5.6a2.8 2.8 0 0 1 0-5.6",
    )
    val Phone: ImageVector = icon(
        "M8 3.5h8a1.5 1.5 0 0 1 1.5 1.5v14a1.5 1.5 0 0 1-1.5 1.5H8A1.5 1.5 0 0 1 6.5 19V5A1.5 1.5 0 0 1 8 3.5zM10.8 17.6h2.4",
    )
    val Person: ImageVector = icon(
        "M12 4.5a3.8 3.8 0 1 1 0 7.6a3.8 3.8 0 0 1 0-7.6M4.8 20c.6-3.8 3.4-5.6 7.2-5.6s6.6 1.8 7.2 5.6",
    )
    val Again: ImageVector = icon(
        "M19.5 12a7.5 7.5 0 1 1-2.2-5.3L19.5 9M19.5 4.5V9H15",
    )
    val Chart: ImageVector = icon(
        "M4 20h16M6.5 20v-6M12 20V5M17.5 20v-9",
    )

    val Bin: ImageVector = icon(
        "M4.5 7h15M9.5 7V4.5h5V7M6.5 7l1 12.5h9l1-12.5M10.3 10.5v5.5M13.7 10.5v5.5",
    )
    /** For whoever makes the app, not for who uses it. */
    val Code: ImageVector = icon(
        "M8.5 7L3.5 12l5 5M15.5 7l5 5-5 5M13.5 5l-3 14",
    )
    val Link: ImageVector = icon(
        "M10 14a4 4 0 0 0 5.7 0l3.1-3.1a4 4 0 0 0-5.7-5.7L11.8 6.5M14 10a4 4 0 0 0-5.7 0l-3.1 3.1a4 4 0 0 0 5.7 5.7l1.3-1.3",
    )

    /** The bird of iNaturalist, from its own app. Only for what opens or links iNaturalist. */
    val INaturalist: ImageVector = icon(
        "",
        dots = "M0,3.9c6.4,0.7,11.5,3,15.2,7l0.1,0.1c0.1,0.2,0.5,0.6,0.9,0.5c0.3-0.1,0.7-0.8,0.8-1l0,0c0.3-0.4,1.1-1.7,2.8-2.3c1.7-0.5,3.9,0.1,4,0.1l0,0c0.1,0.1,0.3,0.1,0.2,0.2c-0.1,0.1-0.8,0.4-1.3,1.4s-0.8,3-0.9,3.4c-0.3,1.8-1,3.4-2.1,4.8c-1.8,2.5-4.7,4.2-8,4.4c-1.8,0.2-3.6-0.1-5.1-0.8c1.9-0.2,4.2-1.1,6.1-3.2c2.3-2.7-0.2-1.3-2.4-1.7c-1.5-0.3-2.8-1-4.9-3.7c0.7-0.2,2-0.4,3.1-0.5c-2-0.5-4.6-1.7-5.8-3.6c0.9-0.3,2.2-0.2,3.2-0.2C2,6.6,0.3,5.4,0,3.9zM9,1.5L9,1.5c0.4,0.2,3.6,1.6,5.2,3.7c2.3,3,2.3,5.9,1.7,5.3c-1.4-1.6-2.8-2.6-4.4-3.7C10.3,5.9,9.4,3.5,9,1.5zM20.7,9c-0.3,0-0.5,0.3-0.5,0.6s0.3,0.5,0.6,0.5s0.5-0.3,0.5-0.6C21.2,9.2,21,8.9,20.7,9z",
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
