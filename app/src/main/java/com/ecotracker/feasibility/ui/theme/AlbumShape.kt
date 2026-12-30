package com.wildlife.feasibility.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Corners, from `docs/style.md` §6. */
object AlbumShapes {
    /** A photo inside a frame, and small marks. */
    val Photo = RoundedCornerShape(4.dp)
    /** Cards, photos without a frame, panels and maps. */
    val Card = RoundedCornerShape(8.dp)
    /** The large card of a species page, and buttons, fields and tabs. */
    val Large = RoundedCornerShape(12.dp)
    /** The same corner on a sheet, which has only two. */
    val Sheet = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
}

/** Lines, gaps and depth of the Àlbum style. General spacing is in [WildlifeSpacing]. */
object AlbumDimens {
    /** The dashed edge of something still to come. */
    val Dash = 1.5.dp
    val DashOn = 5.dp
    val DashOff = 4.dp
    /** The same edge on the large card of a species page. */
    val DashLarge = 2.dp
    /** The frame of a species: `docs/style.md` §7. */
    val Frame = 4.dp
    /** The coloured part of that frame, for an Icon or an Essential. */
    val FrameMark = 3.dp
    val FrameMarkSmall = 2.dp
    /** The same frame on the large card of a species page. */
    val FrameLarge = 7.dp
    /** The stamp of an Icon or an Essential on a small card, the room around its icon, and how crooked every stamp is. */
    val StampSmall = 24.dp
    val StampSmallRoom = 4.dp
    const val STAMP_TILT = 7f
    /** One leaf of the rarity of a species, and on the small photo of a list. */
    val Leaf = 16.dp
    val LeafSmall = 11.dp
    /** The edge of a selected filter or a secondary button. */
    val Outline = 2.dp
    /** The edge of a pale silhouette. */
    val SilhouetteOutline = 1.3.dp
    /** The one soft shadow, only under framed cards. */
    val CardElevation = 2.dp
    /** Width by height of a photo: most photos of animals are horizontal. */
    const val PHOTO_RATIO = 4f / 3f
    /** On a page with many cards, to see more of them. */
    const val PHOTO_RATIO_COMPACT = 3f / 2f
    /** The first photo of a page, across all of it, so that more shows under it. */
    const val PHOTO_RATIO_WIDE = 16f / 9f
    val GridColumnGap = 8.dp
    val GridRowGap = 10.dp
    val GridTwoColumnGap = 10.dp
    val GridTwoRowGap = 12.dp
    /** The cards of a carousel, before large text makes them wider. */
    val CarouselSmall = 112.dp
    val CarouselCard = 150.dp
    val CarouselWide = 172.dp
    val Target = 48.dp
    /** A slim control, such as the switch of a page, looks this much lower than its target on each side. */
    val SlimInset = 4.dp
    val ButtonHeight = 52.dp
    /** Every page without a picture begins at the same height. */
    val PageTitleHeight = 72.dp
    /** The arrow of a row, and other icons next to a text. */
    val SmallIcon = 20.dp
    /** The height of a progress bar. */
    val Bar = 10.dp
    /** A bar in steps, with a number under each. */
    val BarSteps = 6.dp
    /** How much a panel covers of the picture above it. */
    val PanelOverlap = 44.dp
}

/** How long things move, from `docs/style.md` §11. */
object AlbumMotion {
    const val CARD_TURN_MS = 550
    /** The mark of a switch going to another option. */
    const val SWITCH_MS = 200
    /** The map going closer or further. */
    const val MAP_MOVE_MS = 250

    /** The parts of a celebration. Each of its pages says in which order they go. */
    const val PAGE_MS = 250
    /** A title, a number or a button that pops up. */
    const val POP_MS = 400
    const val CARD_MS = 600
    /** From one card of several to the next. */
    const val NEXT_CARD_MS = 130
    const val PHOTO_MS = 700
    /** The silence before the stamp, and its fall. */
    const val HOLD_MS = 350
    const val STAMP_MS = 220
    const val SHAKE_MS = 350
    /** Each leaf of a rare species. */
    const val LEAF_MS = 260
    const val BURST_MS = 1_500
    const val REASON_MS = 240
    const val PANEL_MS = 700
    /** The ring of a rank filling up. */
    const val RING_MS = 1_000
    /** The landscape of a region getting its colours, and then its edge. */
    const val REGION_MS = 1_800
}

/** One part of a longer motion: when it begins and how long it takes. */
class MotionStep(val startMs: Int, private val durationMs: Int) {
    val endMs: Int get() = startMs + durationMs

    /** How much of it is done, from 0 to 1, [elapsedMs] after the whole motion began. */
    fun at(elapsedMs: Float): Float = ((elapsedMs - startMs) / durationMs).coerceIn(0f, 1f)
}

internal val AlbumMaterialShapes = Shapes(
    extraSmall = AlbumShapes.Card,
    small = AlbumShapes.Card,
    medium = AlbumShapes.Large,
    large = AlbumShapes.Large,
    extraLarge = AlbumShapes.Large,
)
