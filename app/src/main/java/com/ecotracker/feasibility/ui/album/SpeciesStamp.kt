package com.wildlife.feasibility.ui.album

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumFixedColors
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** What a stamp says, and its colours. */
@Immutable
internal class StampLook(@StringRes val text: Int, val icon: ImageVector, val fill: Color, val ink: Color)

/** A crown for an Icon and a star for an Essential, in the colour of their frame. Null for most species. */
@Composable
internal fun SpeciesCardModel.stampLook(): StampLook? {
    val colors = AlbumTheme.colors
    return when {
        icon -> StampLook(R.string.species_icon, AlbumIcons.Crown, colors.iconFrame, colors.onIconFrame)
        essential -> StampLook(R.string.species_essential, AlbumIcons.Star, colors.essentialFrame, AlbumFixedColors.OnStrong)
        else -> null
    }
}

/**
 * What a species is, on the corner of its card. The card says it to screen readers.
 *
 * @param small for one card of many.
 */
@Composable
internal fun SpeciesStamp(
    look: StampLook,
    modifier: Modifier = Modifier,
    small: Boolean = false,
    text: String = stringResource(look.text),
) = Row(
    modifier.clearAndSetSemantics {}.shadow(AlbumDimens.CardElevation, AlbumShapes.Card).background(look.fill, AlbumShapes.Card)
        .border(AlbumDimens.Outline, look.ink, AlbumShapes.Card).padding(
            horizontal = if (small) WildlifeSpacing.Small else WildlifeSpacing.Card,
            vertical = if (small) WildlifeSpacing.Micro else WildlifeSpacing.Small,
        ),
    Arrangement.spacedBy(if (small) WildlifeSpacing.Micro else WildlifeSpacing.Small), Alignment.CenterVertically,
) {
    Icon(look.icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = look.ink)
    Text(text, style = if (small) AlbumTheme.type.label else AlbumTheme.type.section, color = look.ink, maxLines = 1)
}

/** The stamp of a large card, once the species is found: it is earned. It goes over the card, which would cut it. */
@Composable
internal fun BoxScope.EarnedStamp(card: SpeciesCardModel) {
    val look = card.stampLook().takeIf { card.found } ?: return
    SpeciesStamp(look, Modifier.align(Alignment.TopEnd).offset(8.dp, (-6).dp).rotate(AlbumDimens.STAMP_TILT))
}

/** The same on a small card, where only its icon fits. It is drawn over the corner and takes no room. */
@Composable
internal fun Modifier.earnedStamp(card: SpeciesCardModel): Modifier {
    val look = card.stampLook().takeIf { card.found } ?: return this
    val icon = rememberVectorPainter(look.icon)
    return drawWithContent {
        drawContent()
        val side = AlbumDimens.StampSmall.toPx()
        val line = AlbumDimens.Dash.toPx()
        val room = AlbumDimens.StampSmallRoom.toPx()
        translate(size.width - side + 5.dp.toPx(), -7.dp.toPx()) {
            rotate(AlbumDimens.STAMP_TILT, Offset(side / 2, side / 2)) {
                val corner = AlbumShapes.Photo.topStart.toPx(Size(side, side), this)
                drawRoundRect(look.fill, size = Size(side, side), cornerRadius = CornerRadius(corner))
                drawRoundRect(
                    look.ink, Offset(line / 2, line / 2), Size(side - line, side - line), CornerRadius(corner - line / 2), Stroke(line),
                )
                translate(room, room) {
                    with(icon) { draw(Size(side - 2 * room, side - 2 * room), colorFilter = ColorFilter.tint(look.ink)) }
                }
            }
        }
    }
}
