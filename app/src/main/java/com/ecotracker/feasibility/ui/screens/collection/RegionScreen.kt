package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.POSTER_LAYER_SPECIES
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.album.LandMap
import com.wildlife.feasibility.ui.album.MapWindow
import com.wildlife.feasibility.ui.album.RegionPoster
import com.wildlife.feasibility.ui.album.RegionPosterCaption
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SeriesHeader
import com.wildlife.feasibility.ui.album.SpeciesCardRow
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.dashedEdge
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.CompletedPageTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** One region: its landscape, its two special pages, its best series and where things were seen. */
@Composable
fun RegionScreen(album: Album, actions: CollectionActions) = AlbumTheme(album.regionKey) {
    val phone = LocalConfiguration.current
    val pictureHeight = when {
        phone.screenHeightDp < 480 -> 200.dp
        phone.smallestScreenWidthDp < 400 -> 250.dp
        else -> 330.dp
    }
    AlbumBackground {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            item("poster") {
                Box(Modifier.fillMaxWidth().height(pictureHeight)) {
                    RegionPoster(album.regionKey, posterLayers(album.found))
                }
            }
            item("title") { RegionTitle(album, actions) }
            item("essentials") { SpecialPage(stringResource(R.string.essentials), album.essentials, album, actions) }
            item("icons") { SpecialPage(stringResource(R.string.icons), album.icons, album, actions) }
            val best = album.mostAdvanced(5)
            if (best.isNotEmpty()) {
                item("series") {
                    SectionHeader(stringResource(R.string.region_series))
                    best.forEach { SeriesLine(it) { actions.onOpenAlbum(album.regionKey, it.series.key) } }
                }
            }
            if (album.places.isNotEmpty()) {
                item("map") {
                    SectionHeader(stringResource(R.string.region_map))
                    val width = phone.screenWidthDp - 2 * WildlifeSpacing.Screen.value
                    LandMap(
                        MapWindow.around(album.places, width / MAP_HEIGHT),
                        stringResource(R.string.region_map_description),
                        Modifier
                            .padding(horizontal = WildlifeSpacing.Screen)
                            .fillMaxWidth()
                            .height(MAP_HEIGHT.dp)
                            .clip(AlbumShapes.Panel),
                        points = album.places,
                    )
                    Text(
                        stringResource(R.string.region_map_note),
                        Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
                        style = AlbumTheme.type.small,
                        color = AlbumTheme.colors.inkSoft,
                    )
                }
            }
        }
        BackOverPicture(actions.onBack)
    }
}

private const val MAP_HEIGHT = 230f

@Composable
private fun RegionTitle(album: Album, actions: CollectionActions) =
    Column(Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = 18.dp)) {
        Text(
            regionName(album.regionKey),
            Modifier.semantics { heading() },
            style = AlbumTheme.type.pageTitleLarge,
        )
        val since = album.firstFoundOn?.longText(appLocale())
        Text(
            when {
                album.found == 0 -> stringResource(R.string.region_nothing_found)
                since == null -> pluralStringResource(R.plurals.region_found, album.found, album.found)
                else -> pluralStringResource(R.plurals.region_found_since, album.found, album.found, since)
            },
            Modifier.padding(top = WildlifeSpacing.Micro),
            style = AlbumTheme.type.lead,
        )
        PosterSteps(posterLayers(album.found), Modifier.padding(top = WildlifeSpacing.Screen))
        RegionPosterCaption(album.found, Modifier.padding(top = WildlifeSpacing.Small))
        WildlifeButton(
            stringResource(R.string.region_open_album),
            { actions.onOpenAlbum(album.regionKey, null) },
            Modifier.padding(top = 14.dp),
        )
    }

/** One bar per part of the landscape and the species it needs. The sentence below says the same. */
@Composable
private fun PosterSteps(reached: Int, modifier: Modifier = Modifier) = Row(
    modifier.clearAndSetSemantics {},
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
) {
    POSTER_LAYER_SPECIES.forEachIndexed { step, species ->
        val colors = AlbumTheme.colors
        Column(Modifier.weight(1f)) {
            val shape = RoundedCornerShape(6.dp)
            Box(
                Modifier.fillMaxWidth().height(12.dp).then(
                    if (step < reached) Modifier.background(colors.ink, shape) else Modifier.dashedEdge(colors.dash, shape),
                ),
            )
            Text(
                species.toString(),
                Modifier.padding(top = 6.dp),
                style = AlbumTheme.type.credit,
                color = if (step < reached) colors.ink else colors.inkSoft,
            )
        }
    }
}

/** Essentials or Icons. A finished one is a page of its own colours. */
@Composable
private fun SpecialPage(title: String, entries: List<AlbumEntry>, album: Album, actions: CollectionActions) {
    val done = entries.isNotEmpty() && entries.all(AlbumEntry::found)
    if (!done) {
        SpecialPageContent(title, entries, album, actions)
    } else {
        CompletedPageTheme {
            Box(
                Modifier
                    .padding(horizontal = WildlifeSpacing.Small)
                    .padding(top = WildlifeSpacing.Section)
                    .background(AlbumTheme.colors.page, AlbumShapes.Panel)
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
        SeriesHeader(title, entries.count(AlbumEntry::found), entries.size)
        val columns = rememberSpeciesColumns(5)
        entries.chunked(columns.count).forEach { row ->
            SpeciesCardRow(
                row.map(AlbumEntry::card),
                columns,
                { card -> actions.onSpecies(row.first { it.taxonId == card.taxonId }, album.regionKey) },
                Modifier.padding(horizontal = WildlifeSpacing.Screen),
            )
        }
    }

@Composable
private fun SeriesLine(progress: SeriesProgress, onClick: () -> Unit) {
    val colors = AlbumTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = WildlifeSpacing.Screen),
    ) {
        Row(
            Modifier.padding(top = 13.dp, bottom = WildlifeSpacing.Micro),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
        ) {
            Text(progress.series.name.text(), Modifier.weight(1f), style = AlbumTheme.type.label)
            Text(
                stringResource(R.string.count_of, progress.found, progress.total),
                style = AlbumTheme.type.small,
                color = colors.inkSoft,
            )
        }
        Box(Modifier.fillMaxWidth().height(AlbumDimens.Bar).background(colors.line, CircleShape)) {
            Box(
                Modifier
                    .fillMaxWidth(progress.found.toFloat() / progress.total)
                    .height(AlbumDimens.Bar)
                    .background(colors.accent, CircleShape),
            )
        }
        HorizontalDivider(Modifier.padding(top = 13.dp), color = colors.line)
    }
}
