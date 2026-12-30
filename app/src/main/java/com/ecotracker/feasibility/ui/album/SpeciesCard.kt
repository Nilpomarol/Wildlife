package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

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
    val essential: Boolean = false,
    /** In the region of its album. Null outside one. */
    val rarity: EncounterRarity? = null,
    val silhouette: Silhouette? = null,
    /** Shown only under a found species, such as the date. */
    val line: String? = null,
    /** At the end of that line, and never cut. */
    val lineEnd: String? = null,
    /** How many times it was seen, on the photo of a found species. Once says nothing. */
    val times: Int? = null,
)

/** @param photoRatio width by height. */
enum class SpeciesCardSize(internal val photoRatio: Float) {
    Three(AlbumDimens.PHOTO_RATIO),
    Two(AlbumDimens.PHOTO_RATIO),
    /** Tighter, and with one line for each text, for a page of the user's own animals. */
    Compact(AlbumDimens.PHOTO_RATIO_COMPACT),
    /** A small picture without its name. */
    Thumbnail(1f),
    /** The photo on the left, for very large text. */
    Row(AlbumDimens.PHOTO_RATIO),
}

/**
 * A species: a cream card with the user's photo when it is found, and an empty space of the same
 * size, with a dashed edge and a silhouette, when it is not. An Icon and an Essential have a frame, or an
 * edge, of their own colour, and a rare species that is found has diamonds on its photo.
 *
 * @param onClick null where it is only to look at.
 * @param oneLine a long name ends in an ellipsis. Screen readers always get all of it.
 */
@Composable
fun SpeciesCard(
    species: SpeciesCardModel,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    size: SpeciesCardSize = SpeciesCardSize.Three,
    oneLine: Boolean = false,
) {
    val description = speciesDescription(species) + listOfNotNull(species.line, species.lineEnd, species.manyTimes?.let { pluralStringResource(R.plurals.times_seen, it, it) }).takeIf { species.found }.orEmpty().joinToString("") { ", $it" }
    val outer = modifier
        .cardFrame(species, size)
        .clip(AlbumShapes.Card)
        .then(if (onClick == null) Modifier else Modifier.clickable(role = Role.Button, onClick = onClick))
        .padding(AlbumDimens.Frame)
        .clearAndSetSemantics { contentDescription = description }
    if (size == SpeciesCardSize.Row) {
        Row(
            outer.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Picture(species, size, Modifier.width(104.dp))
            Caption(species, size, oneLine)
        }
    } else {
        Column(outer) {
            Picture(species, size, Modifier.fillMaxWidth())
            Caption(species, size, oneLine)
        }
    }
}

/**
 * What a screen reader says of a species.
 *
 * @param diamonds false where its card does not have them.
 */
@Composable
internal fun speciesDescription(species: SpeciesCardModel, diamonds: Boolean = true): String = stringResource(
    if (species.found) R.string.species_card_found else R.string.species_card_missing,
    listOfNotNull(
        species.name,
        species.standing(),
        species.rarity?.title?.takeIf { diamonds && species.diamonds > 0 }?.let { stringResource(it).lowercase() },
    ).joinToString(),
)

private val SpeciesCardModel.manyTimes: Int? get() = times?.takeIf { found && it > 1 }

/** Most species have none, so that the ones that do stand out. */
internal val SpeciesCardModel.diamonds: Int
    get() = when (rarity.takeIf { found }) {
        EncounterRarity.VERY_RARE -> 2
        EncounterRarity.RARE -> 1
        else -> 0
    }

/** What its frame means, for screen readers. */
@Composable
internal fun SpeciesCardModel.standing(): String? =
    if (icon) stringResource(R.string.species_card_icon) else if (essential) stringResource(R.string.species_card_essential) else null

/** The colour of its frame. Null for most species. */
@Composable
internal fun SpeciesCardModel.frameMark(): Color? =
    if (icon) AlbumTheme.colors.iconFrame else if (essential) AlbumTheme.colors.essentialFrame else null

/** The card without its name, for a row that has it on the side. */
@Composable
internal fun SpeciesThumbnail(
    species: SpeciesCardModel, modifier: Modifier = Modifier, size: SpeciesCardSize = SpeciesCardSize.Three,
) {
    Box(modifier.cardFrame(species, size).padding(AlbumDimens.Frame)) { Picture(species, size, Modifier.fillMaxWidth()) }
}

/** The last space of a series: it stands for [count] species still to find, or hides them again when it is null. */
@Composable
internal fun RestCard(count: Int?, onClick: () -> Unit, modifier: Modifier = Modifier, size: SpeciesCardSize) {
    val colors = AlbumTheme.colors
    val outer = modifier
        .dashedEdge(colors.dash, AlbumShapes.Card)
        .clip(AlbumShapes.Card)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(AlbumDimens.Frame)
    val number: @Composable (Modifier) -> Unit = {
        Box(it.aspectRatio(size.photoRatio), contentAlignment = Alignment.Center) {
            if (count == null) Icon(AlbumIcons.Next, null, Modifier.rotate(-90f), tint = colors.ink)
            else Text("+$count", style = AlbumTheme.type.memoryTitle, color = colors.ink, maxLines = 1)
        }
    }
    val caption = stringResource(if (count == null) R.string.show_less else R.string.to_find)
    if (size == SpeciesCardSize.Row) {
        Row(
            outer.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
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
                Modifier.padding(WildlifeSpacing.Micro),
                style = if (size == SpeciesCardSize.Two) AlbumTheme.type.cardNameTwo else AlbumTheme.type.cardName,
                color = colors.ink,
            )
        }
    }
}

@Composable
internal fun Modifier.cardFrame(species: SpeciesCardModel, size: SpeciesCardSize): Modifier {
    val colors = AlbumTheme.colors
    val mark = species.frameMark()
    val width = if (size == SpeciesCardSize.Thumbnail) AlbumDimens.FrameMarkSmall else AlbumDimens.FrameMark
    if (!species.found) {
        return if (mark == null) dashedEdge(colors.dash, AlbumShapes.Card) else dashedEdge(mark, AlbumShapes.Card, width)
    }
    return shadow(AlbumDimens.CardElevation, AlbumShapes.Card)
        .background(colors.card, AlbumShapes.Card)
        .then(if (mark == null) Modifier else Modifier.border(width, mark, AlbumShapes.Card))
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
        modifier.aspectRatio(size.photoRatio).clip(AlbumShapes.Photo).background(behind),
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
        species.manyTimes?.let {
            OutlinedLabel("×$it", colors.onCard, Modifier.align(Alignment.TopStart).padding(WildlifeSpacing.Micro), colors.card)
        }
        if (species.diamonds > 0) Diamonds(species.diamonds, Modifier.align(Alignment.BottomEnd).padding(WildlifeSpacing.Micro))
    }
}

@Composable
internal fun Diamonds(count: Int, modifier: Modifier = Modifier, size: Dp = DIAMOND) {
    val colors = AlbumTheme.colors
    Canvas(modifier.size(size * count, size)) {
        val half = this.size.height / 2
        repeat(count) { i ->
            val middle = half * (2 * i + 1)
            // The line is half outside the shape.
            val reach = half - 0.5.dp.toPx()
            val shape = Path().apply {
                moveTo(middle, half - reach)
                lineTo(middle + reach, half)
                lineTo(middle, half + reach)
                lineTo(middle - reach, half)
                close()
            }
            drawPath(shape, colors.card)
            drawPath(shape, colors.onCard, style = Stroke(1.dp.toPx()))
        }
    }
}

private val DIAMOND = 12.dp

@Composable
private fun Caption(species: SpeciesCardModel, size: SpeciesCardSize, oneLine: Boolean) {
    val lines = if (oneLine || size == SpeciesCardSize.Compact) 1 else Int.MAX_VALUE
    val colors = AlbumTheme.colors
    val style = when (size) {
        SpeciesCardSize.Two -> AlbumTheme.type.cardNameTwo
        else -> AlbumTheme.type.cardName
    }
    val numberColor = if (species.found) colors.cardNumber else colors.number
    val text = buildAnnotatedString {
        if (species.number != null) {
            withStyle(SpanStyle(color = numberColor)) { append(species.number.toString()) }
            append(" ")
        }
        val name = SpanStyle(
            fontWeight = if (species.found) FontWeight.Bold else FontWeight.SemiBold,
            fontStyle = if (species.nameIsScientific) FontStyle.Italic else FontStyle.Normal,
        )
        withStyle(name) { append(species.name) }
    }
    Column(
        when (size) {
            SpeciesCardSize.Row -> Modifier
            SpeciesCardSize.Compact -> Modifier.padding(start = WildlifeSpacing.Micro, top = WildlifeSpacing.Micro, end = WildlifeSpacing.Micro)
            else -> Modifier.padding(WildlifeSpacing.Micro)
        },
    ) {
        Text(
            text,
            style = style,
            color = if (species.found) colors.onCard else colors.ink,
            maxLines = lines,
            overflow = TextOverflow.Ellipsis,
        )
        if (species.found && species.line != null) {
            val color = colors.onCardSoft
            Row(
                Modifier.padding(top = if (size == SpeciesCardSize.Compact) 0.dp else 3.dp),
                Arrangement.spacedBy(WildlifeSpacing.Micro),
            ) {
                Text(
                    species.line, Modifier.weight(1f),
                    style = AlbumTheme.type.credit, color = color, maxLines = lines, overflow = TextOverflow.Ellipsis,
                )
                if (species.lineEnd != null) Text(species.lineEnd, style = AlbumTheme.type.credit, color = color, maxLines = 1)
            }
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
