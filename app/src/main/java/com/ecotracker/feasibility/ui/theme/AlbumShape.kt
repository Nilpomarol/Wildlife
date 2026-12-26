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

    /** A celebration appearing. The rest is only for a new species. */
    val PAGE_APPEARS = MotionStep(0, 250)
    val CARD_LANDS = MotionStep(100, 500)
    val PHOTO_FILLS = MotionStep(950, 800)
    val NAME_APPEARS = MotionStep(1_700, 400)
    val CHANGE_APPEARS = MotionStep(2_300, 400)
    val LAYER_RISES = MotionStep(2_700, 1_000)
}

/** One part of a longer motion: when it begins and how long it takes. */
class MotionStep(private val startMs: Int, private val durationMs: Int) {
    val endMs: Int get() = startMs + durationMs

    /** How much of it is done, from 0 to 1, [elapsedMs] after the whole motion began. */
    fun at(elapsedMs: Float): Float = ((elapsedMs - startMs) / durationMs).coerceIn(0f, 1f)
}

internal val AlbumMaterialShapes = Shapes(
    extraSmall = AlbumShapes.Card,
    small = AlbumShapes.Panel,
    medium = AlbumShapes.Control,
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(16.dp),
)
