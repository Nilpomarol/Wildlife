package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.POSTER_LAYER_SPECIES
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.DoorButton
import com.wildlife.feasibility.ui.album.RegionPoster
import com.wildlife.feasibility.ui.album.RegionPosterCaption
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.SpeciesCardSize
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.CompletedPageTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The landscape of a region, over its lower edge a panel with everything about it, and then the way to the other regions. */
@Composable
internal fun RegionHead(album: Album, pictureHeight: Dp, onRegions: () -> Unit, emblem: @Composable BoxScope.() -> Unit) = Column {
    Box { HeadPanel(album, pictureHeight, emblem) }
    DoorButton(
        AlbumIcons.Map, stringResource(R.string.search_everywhere), stringResource(R.string.regions_open), onRegions,
        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Small).fillMaxWidth(), arrow = true,
    )
}

@Composable
private fun HeadPanel(album: Album, pictureHeight: Dp, emblem: @Composable BoxScope.() -> Unit) {
    val colors = AlbumTheme.colors
    Box(Modifier.fillMaxWidth().height(pictureHeight)) {
        RegionPoster(album.regionKey, posterLayers(album.inLandscape), decorative = true)
        emblem()
    }
    Column(
        Modifier
            .padding(start = WildlifeSpacing.Screen, end = WildlifeSpacing.Screen, top = pictureHeight - AlbumDimens.PanelOverlap)
            .fillMaxWidth()
            .background(colors.surface, AlbumShapes.Large)
            .padding(horizontal = 14.dp)
            .padding(top = WildlifeSpacing.Micro, bottom = WildlifeSpacing.Card),
        Arrangement.spacedBy(WildlifeSpacing.Micro),
    ) {
        Text(
            regionName(album.regionKey), Modifier.padding(top = WildlifeSpacing.Small).semantics { heading() },
            style = AlbumTheme.type.section, color = colors.ink,
        )
        Text(album.countText(), style = AlbumTheme.type.body, color = colors.ink)
        PosterSteps(posterLayers(album.inLandscape), Modifier.padding(top = 2.dp))
        RegionPosterCaption(album.inLandscape)
    }
}

/** What the user has leads. What is outside the catalogue comes after it, because it is not in the total. */
@Composable
private fun Album.countText() = buildAnnotatedString {
    val colors = AlbumTheme.colors
    val number = if (found > 0) found else total
    append(pluralStringResource(if (found > 0) R.plurals.album_found else R.plurals.album_to_find, number, number, total))
    val at = toAnnotatedString().indexOf(number.toString())
    val style: SpanStyle = AlbumTheme.type.cardNameTwo.toSpanStyle().copy(color = colors.number)
    if (at >= 0) addStyle(style, at, at + number.toString().length)
    val others = outside.size - invertebrates
    listOf(R.plurals.album_invertebrates to invertebrates, R.plurals.album_outside to others).filter { it.second > 0 }.forEach { (text, count) ->
        withStyle(SpanStyle(color = colors.inkSoft)) {
            append(" · ")
            append(pluralStringResource(text, count, count))
        }
    }
}

/** One bar per part of the landscape and the species it needs. The sentence below says the same. */
@Composable
private fun PosterSteps(reached: Int, modifier: Modifier = Modifier) = Row(
    modifier.clearAndSetSemantics {},
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
) {
    val colors = AlbumTheme.colors
    POSTER_LAYER_SPECIES.forEachIndexed { step, species ->
        Column(Modifier.weight(1f)) {
            Box(
                Modifier.fillMaxWidth().height(AlbumDimens.BarSteps)
                    .background(if (step < reached) colors.ink else colors.line, CircleShape),
            )
            Text(
                species.toString(), Modifier.padding(top = 2.dp),
                style = AlbumTheme.type.credit, color = if (step < reached) colors.ink else colors.inkSoft,
            )
        }
    }
}

/** Essentials or Icons. A finished one is a page of its own colours. */
@Composable
internal fun SpecialPage(title: String, entries: List<AlbumEntry>, album: Album, actions: CollectionActions) {
    val done = entries.isNotEmpty() && entries.all(AlbumEntry::found)
    if (!done) {
        SpecialPageContent(title, entries, album, actions)
    } else {
        CompletedPageTheme {
            Box(
                Modifier
                    .padding(horizontal = WildlifeSpacing.Small)
                    .padding(top = WildlifeSpacing.Section)
                    .background(AlbumTheme.colors.page, AlbumShapes.Card)
                    .clip(AlbumShapes.Card)
                    // Its cards keep the place they have on the page.
                    .bleed()
                    .padding(bottom = WildlifeSpacing.Small),
            ) { SpecialPageContent(title, entries, album, actions) }
        }
    }
}

/** Gives back to the content the margin that its panel took. */
private fun Modifier.bleed() = layout { measurable, constraints ->
    val margin = WildlifeSpacing.Small.roundToPx()
    val width = constraints.maxWidth + 2 * margin
    val content = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, content.height) { content.place(-margin, 0) }
}

@Composable
private fun SpecialPageContent(title: String, entries: List<AlbumEntry>, album: Album, actions: CollectionActions) =
    Column {
        SectionHeader(title, small = true, progress = entries.count(AlbumEntry::found) to entries.size)
        // What the user has leads, and the rest keeps its order.
        Carousel(entries.sortedBy { !it.found }, AlbumEntry::taxonId, AlbumDimens.CarouselSmall) { entry, modifier ->
            SpeciesCard(entry.card, { actions.onSpecies(entry, album.regionKey) }, modifier, SpeciesCardSize.Compact)
        }
    }
