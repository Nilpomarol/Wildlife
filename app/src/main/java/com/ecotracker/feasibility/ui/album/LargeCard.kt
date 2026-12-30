package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The colours of the large card, which depend on what it holds. */
@Composable
internal fun Modifier.largeCard(card: SpeciesCardModel): Modifier {
    val colors = AlbumTheme.colors
    return if (card.found) {
        val mark = card.frameMark()
        background(colors.card, AlbumShapes.Large)
            .then(if (mark == null) Modifier else Modifier.border(AlbumDimens.Frame, mark, AlbumShapes.Large))
    } else {
        background(colors.slot, AlbumShapes.Large)
            .dashedEdge(card.frameMark() ?: colors.dashLarge, AlbumShapes.Large, AlbumDimens.DashLarge)
    }
}

/**
 * One species as large as the screen allows: a [picture] with its number and its names under it.
 *
 * @param scientificName null when it is already the name of the card.
 * @param family goes after the scientific name.
 * @param line something else about it, such as the day and the place. It has one line, with the [rarity] at its end.
 */
@Composable
internal fun LargeCard(
    card: SpeciesCardModel,
    scientificName: String?,
    modifier: Modifier = Modifier,
    family: String? = null,
    line: String? = null,
    rarity: EncounterRarity? = null,
    onClick: (() -> Unit)? = null,
    picture: @Composable () -> Unit,
) {
    val colors = AlbumTheme.colors
    val soft = if (card.found) colors.onCardSoft else colors.inkSoft
    val open = if (onClick == null) Modifier else Modifier.clip(AlbumShapes.Large).clickable(role = Role.Button, onClick = onClick)
    Column(modifier.largeCard(card).then(open).padding(AlbumDimens.FrameLarge)) {
        picture()
        val description = speciesDescription(card, diamonds = false)
        Row(
            Modifier.padding(UnderPicture),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (card.number != null) {
                Text(
                    card.number.toString(),
                    style = AlbumTheme.type.cardNumberLarge,
                    color = if (card.found) colors.cardNumber else colors.number,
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
                    color = if (card.found) colors.onCard else colors.ink,
                )
                if (scientificName != null || family != null) {
                    Text(
                        buildAnnotatedString {
                            // Only the names of species and genera are in italics.
                            scientificName?.let { withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(it) } }
                            if (scientificName != null && family != null) append(" · ")
                            family?.let(::append)
                        },
                        style = AlbumTheme.type.body,
                        color = soft,
                    )
                }
                val rarityName = rarity?.title?.let { stringResource(it) }
                if (line != null || rarityName != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            line.orEmpty(), Modifier.weight(1f), style = AlbumTheme.type.body, color = soft,
                            maxLines = if (LocalDensity.current.fontScale < LARGE_TEXT) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (rarityName != null) {
                            val spoken = stringResource(R.string.rarity_description, rarityName)
                            OutlinedLabel(rarityName, soft, Modifier.semantics { contentDescription = spoken })
                        }
                    }
                }
            }
        }
    }
}

private val UnderPicture = PaddingValues(start = 5.dp, top = 11.dp, end = 5.dp, bottom = WildlifeSpacing.Micro)

/** The still shape of a [LargeCard] that is on its way, as high as the card with one line for each text. */
@Composable
internal fun LargeCardLoading(text: String, modifier: Modifier = Modifier) {
    val colors = AlbumTheme.colors
    Column(modifier.background(colors.surface, AlbumShapes.Large).padding(AlbumDimens.FrameLarge)) {
        Box(Modifier.fillMaxWidth().aspectRatio(AlbumDimens.PHOTO_RATIO).background(colors.slot, AlbumShapes.Photo), Alignment.Center) {
            Text(text, style = AlbumTheme.type.body, color = colors.inkSoft)
        }
        // Texts with nothing written, so that they are as high as the ones to come. The last one is only its room.
        Column(Modifier.padding(UnderPicture)) {
            val bar = Modifier.drawBehind {
                val gap = 3.dp.toPx()
                drawRoundRect(colors.slot, Offset(0f, gap), Size(size.width, size.height - gap * 2), CornerRadius(gap))
            }
            Text("", Modifier.fillMaxWidth(0.6f).then(bar), style = AlbumTheme.type.cardNameLarge)
            Text("", Modifier.fillMaxWidth(0.4f).then(bar), style = AlbumTheme.type.body)
            Text("", style = AlbumTheme.type.body)
        }
    }
}

/** Null while nobody has reviewed it, and then nothing is said. */
internal val EncounterRarity.title: Int?
    get() = when (this) {
        EncounterRarity.UNKNOWN -> null
        EncounterRarity.COMMON -> R.string.rarity_common
        EncounterRarity.UNCOMMON -> R.string.rarity_uncommon
        EncounterRarity.RARE -> R.string.rarity_rare
        EncounterRarity.VERY_RARE -> R.string.rarity_very_rare
    }
