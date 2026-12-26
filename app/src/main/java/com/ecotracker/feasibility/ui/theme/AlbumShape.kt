package com.wildlife.feasibility.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Corners, from `docs/style.md` §6. */
object AlbumShapes {
    val Card = RoundedCornerShape(8.dp)
    val CardPhoto = RoundedCornerShape(5.dp)
    val CardTwo = RoundedCornerShape(10.dp)
    val CardTwoPhoto = RoundedCornerShape(6.dp)
    val CardFive = RoundedCornerShape(6.dp)
    val CardFivePhoto = RoundedCornerShape(4.dp)
    /** Covers, region cards, panels and maps. */
    val Panel = RoundedCornerShape(10.dp)
    /** The large card of a species page, and a finished page. */
    val Page = RoundedCornerShape(13.dp)
    val PagePhoto = RoundedCornerShape(8.dp)
    val Control = RoundedCornerShape(12.dp)
    val Tabs = RoundedCornerShape(14.dp)
    val Tab = RoundedCornerShape(11.dp)
    val Sheet = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)
}

/** Lines, gaps and depth of the Àlbum style. General spacing is in [WildlifeSpacing]. */
object AlbumDimens {
    /** The dashed edge of something still to come. */
    val Dash = 1.5.dp
    val DashOn = 5.dp
    val DashOff = 4.dp
    /** The same edge on the large card of a species page. */
    val DashLarge = 2.dp
    /** The border around the photo on that card. */
    val PageCardBorder = 9.dp
    /** The edge of a selected filter or a secondary button. */
    val Outline = 2.dp
    /** The edge of a pale silhouette. */
    val SilhouetteOutline = 1.3.dp
    /** The one soft shadow, only under cards. */
    val CardElevation = 2.dp
    val GridColumnGap = 8.dp
    val GridRowGap = 10.dp
    val GridTwoColumnGap = 10.dp
    val GridTwoRowGap = 12.dp
    val GridFiveColumnGap = 5.dp
    val GridFiveRowGap = 7.dp
    val Target = 48.dp
    val ButtonHeight = 52.dp
    /** The height of a progress bar. */
    val Bar = 10.dp
}

/** How long things move, from `docs/style.md` §11. */
object AlbumMotion {
    const val CARD_TURN_MS = 550
    /** The map going closer or further. */
    const val MAP_MOVE_MS = 250
}

internal val AlbumMaterialShapes = Shapes(
    extraSmall = AlbumShapes.Card,
    small = AlbumShapes.Panel,
    medium = AlbumShapes.Control,
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp),
)
