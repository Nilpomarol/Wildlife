package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme

/** One species of an album, ready to draw. */
@Immutable
data class SpeciesCardModel(
    val taxonId: Long,
    val name: String,
    /** `birds`, `mammals`, `reptiles`, `amphibians` or `fish`. */
    val group: String,
    /** Null for a species outside the catalogue. */
    val number: Int?,
    val found: Boolean,
    /** True when there is no common name, so the scientific one takes its place. */
    val nameIsScientific: Boolean = false,
    /** The user's own photo. Null when it is not on the phone. */
    val photoUrl: String? = null,
    val icon: Boolean = false,
    val silhouette: Silhouette? = null,
    /** Shown only under a found species, such as the date. */
    val line: String? = null,
)

enum class SpeciesCardSize(
    internal val shape: RoundedCornerShape,
    internal val photoShape: RoundedCornerShape,
    /** The cream border around the photo. */
    internal val border: Dp,
) {
    Three(AlbumShapes.Card, AlbumShapes.CardPhoto, 5.dp),
    Two(AlbumShapes.CardTwo, AlbumShapes.CardTwoPhoto, 7.dp),
    /** Five across, on the pages of Essentials and Icons. */
    Five(AlbumShapes.CardFive, AlbumShapes.CardFivePhoto, 3.dp),
    /** The photo on the left, for very large text. */
    Row(AlbumShapes.Card, AlbumShapes.CardPhoto, 5.dp),
}

/**
 * A species: a cream card with the user's photo when it is found, and an empty space of the same
 * size, with a dashed edge and a silhouette, when it is not.
 */
@Composable
fun SpeciesCard(
    species: SpeciesCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: SpeciesCardSize = SpeciesCardSize.Three,
) {
    val description = speciesDescription(species) + species.line.takeIf { species.found }?.let { ", $it" }.orEmpty()
    val outer = modifier
        .cardFrame(species, size)
        .clip(size.shape)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(size.border)
        .clearAndSetSemantics { contentDescription = description }
    if (size == SpeciesCardSize.Row) {
        Row(
            outer.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Picture(species, size, Modifier.width(104.dp))
            Caption(species, size)
        }
    } else {
        Column(outer) {
            Picture(species, size, Modifier.fillMaxWidth())
            Caption(species, size)
        }
    }
}

/** What a screen reader says of a species. */
@Composable
internal fun speciesDescription(species: SpeciesCardModel): String = stringResource(
    when {
        species.found && species.icon -> R.string.species_card_found_icon
        species.found -> R.string.species_card_found
        else -> R.string.species_card_missing
    },
    species.name,
)

/** The card without its name, for a row that has it on the side. */
@Composable
internal fun SpeciesThumbnail(
    species: SpeciesCardModel, modifier: Modifier = Modifier, size: SpeciesCardSize = SpeciesCardSize.Three,
) {
    Box(modifier.cardFrame(species, size).padding(minOf(size.border, 4.dp))) { Picture(species, size, Modifier.fillMaxWidth()) }
}

/** The last space of a series, which stands for [count] species still to find. */
@Composable
internal fun RestCard(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier, size: SpeciesCardSize) {
    val colors = AlbumTheme.colors
    val outer = modifier
        .dashedEdge(colors.dash, size.shape)
        .clip(size.shape)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(size.border)
    val number: @Composable (Modifier) -> Unit = {
        Box(it.aspectRatio(1f), contentAlignment = Alignment.Center) {
            Text("+$count", style = AlbumTheme.type.memoryTitle, color = colors.ink, maxLines = 1)
        }
    }
    val caption = stringResource(R.string.to_find)
    if (size == SpeciesCardSize.Row) {
        Row(
            outer.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            number(Modifier.width(104.dp))
            Text(caption, style = AlbumTheme.type.cardName, color = colors.ink)
        }
    } else {
        Column(outer) {
            number(Modifier.fillMaxWidth())
            Text(
                caption,
                Modifier.padding(start = 3.dp, top = 7.dp, end = 3.dp, bottom = 4.dp),
                style = if (size == SpeciesCardSize.Two) AlbumTheme.type.cardNameTwo else AlbumTheme.type.cardName,
                color = colors.ink,
            )
        }
    }
}

@Composable
private fun Modifier.cardFrame(species: SpeciesCardModel, size: SpeciesCardSize): Modifier {
    val colors = AlbumTheme.colors
    if (!species.found) return dashedEdge(colors.dash, size.shape)
    return shadow(AlbumDimens.CardElevation, size.shape)
        .background(if (species.icon) colors.iconCard else colors.card, size.shape)
}

@Composable
private fun Picture(species: SpeciesCardModel, size: SpeciesCardSize, modifier: Modifier) {
    val colors = AlbumTheme.colors
    var failed by remember(species.photoUrl) { mutableStateOf(false) }
    val photo = species.photoUrl.takeIf { species.found && !failed }
    val behind = when {
        photo != null -> colors.slot
        species.found -> colors.cardRule
        else -> Color.Transparent
    }
    Box(
        modifier.aspectRatio(1f).clip(size.photoShape).background(behind),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            AsyncImage(
                model = photo,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true },
            )
        } else {
            SpeciesSilhouette(
                // A found species without its photo shows its group: a silhouette means "to find".
                silhouette = species.silhouette.takeUnless { species.found },
                group = species.group,
                modifier = Modifier.fillMaxSize(0.82f),
                color = if (species.found) colors.onCard else colors.silhouette,
            )
        }
    }
}

@Composable
private fun Caption(species: SpeciesCardModel, size: SpeciesCardSize) {
    val colors = AlbumTheme.colors
    val gold = species.found && species.icon
    val style = when (size) {
        SpeciesCardSize.Two -> AlbumTheme.type.cardNameTwo
        SpeciesCardSize.Five -> AlbumTheme.type.cardNameFive
        else -> AlbumTheme.type.cardName
    }
    val numberColor = when {
        gold -> colors.iconCardNumber
        species.found -> colors.cardNumber
        else -> colors.number
    }
    val text = buildAnnotatedString {
        if (species.number != null) {
            withStyle(SpanStyle(color = numberColor)) { append(species.number.toString()) }
            append(if (size == SpeciesCardSize.Five) "\n" else " ")
        }
        val name = SpanStyle(
            fontWeight = if (species.found) FontWeight.Bold else FontWeight.SemiBold,
            fontStyle = if (species.nameIsScientific) FontStyle.Italic else FontStyle.Normal,
        )
        withStyle(name) { append(species.name) }
    }
    Column(
        when (size) {
            SpeciesCardSize.Five -> Modifier.padding(start = 1.dp, top = 5.dp, end = 1.dp, bottom = 3.dp)
            SpeciesCardSize.Row -> Modifier
            else -> Modifier.padding(start = 3.dp, top = 7.dp, end = 3.dp, bottom = 4.dp)
        },
    ) {
        Text(
            text,
            style = style,
            color = when {
                gold -> colors.onIconCard
                species.found -> colors.onCard
                else -> colors.ink
            },
        )
        if (species.found && species.line != null) {
            Text(
                species.line,
                Modifier.padding(top = 3.dp),
                style = AlbumTheme.type.credit,
                color = if (gold) colors.onIconCardSoft else colors.onCardSoft,
            )
        }
    }
}

/** The edge of something still to come. Nothing else may use it. */
fun Modifier.dashedEdge(color: Color, shape: RoundedCornerShape, width: Dp = AlbumDimens.Dash): Modifier =
    drawBehind {
        val line = width.toPx()
        val corner = shape.topStart.toPx(size, this) - line / 2
        drawRoundRect(
            color,
            topLeft = Offset(line / 2, line / 2),
            size = Size(size.width - line, size.height - line),
            cornerRadius = CornerRadius(corner),
            style = Stroke(
                line,
                pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(AlbumDimens.DashOn.toPx(), AlbumDimens.DashOff.toPx()),
                ),
            ),
        )
    }
