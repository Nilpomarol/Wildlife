package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The colours of the large card, which depend on what it holds. */
@Composable
internal fun Modifier.largeCard(card: SpeciesCardModel): Modifier {
    val colors = AlbumTheme.colors
    return if (card.found) {
        background(if (card.icon) colors.iconCard else colors.card, AlbumShapes.Page)
    } else {
        background(colors.slot, AlbumShapes.Page)
            .dashedEdge(colors.dashLarge, AlbumShapes.Page, AlbumDimens.DashLarge)
    }
}

/**
 * One species as large as the screen allows: a [picture] with its number and its names under it.
 *
 * @param scientificName null when it is already the name of the card.
 */
@Composable
internal fun LargeCard(
    card: SpeciesCardModel,
    scientificName: String?,
    modifier: Modifier = Modifier,
    picture: @Composable () -> Unit,
) {
    val colors = AlbumTheme.colors
    val gold = card.found && card.icon
    Column(modifier.largeCard(card).padding(AlbumDimens.PageCardBorder)) {
        picture()
        val description = speciesDescription(card)
        Row(
            Modifier.padding(start = 5.dp, top = 11.dp, end = 5.dp, bottom = WildlifeSpacing.Micro),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (card.number != null) {
                Text(
                    card.number.toString(),
                    style = AlbumTheme.type.cardNumberLarge,
                    color = when {
                        gold -> colors.iconCardNumber
                        card.found -> colors.cardNumber
                        else -> colors.number
                    },
                )
            }
            Column {
                Text(
                    card.name,
                    Modifier.semantics {
                        heading()
                        contentDescription = description
                    },
                    style = AlbumTheme.type.cardNameLarge.copy(
                        fontStyle = if (card.nameIsScientific) FontStyle.Italic else FontStyle.Normal,
                    ),
                    color = when {
                        gold -> colors.onIconCard
                        card.found -> colors.onCard
                        else -> colors.ink
                    },
                )
                if (scientificName != null) {
                    Text(
                        scientificName,
                        style = AlbumTheme.type.body.copy(fontStyle = FontStyle.Italic),
                        color = when {
                            gold -> colors.onIconCardSoft
                            card.found -> colors.onCardSoft
                            else -> colors.inkSoft
                        },
                    )
                }
            }
        }
    }
}
