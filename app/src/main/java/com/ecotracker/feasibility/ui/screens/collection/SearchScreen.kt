package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.ProgressDoor
import com.wildlife.feasibility.ui.album.SearchField
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SegmentedTabs
import com.wildlife.feasibility.ui.album.SpeciesRow
import com.wildlife.feasibility.ui.album.SpeciesSilhouette
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.underlined
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * Finds a species by any of its names: `docs/style.md` §10.11.
 *
 * @param album the region that can be searched alone, or null while there is none.
 * @param everywhere whether it begins with all the regions.
 * @param recent the species opened from here, the last one first.
 */
@Composable
fun SearchScreen(
    album: Album?, albums: List<Album>, actions: CollectionActions, firstQuery: String = "", everywhere: Boolean = album == null,
    recent: List<Long> = emptyList(),
) {
    var all by rememberSaveable { mutableStateOf(everywhere) }
    var query by rememberSaveable { mutableStateOf(firstQuery) }
    var closed by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    val here = album.takeUnless { all }
    AlbumTheme(here?.regionKey) {
        val names = albums.associate { it.regionKey to regionName(it.regionKey) }
        val results = remember(query, here, albums, names) { if (query.isBlank()) null else search(query, here, albums, names) }
        AlbumBackground {
            Column(Modifier.statusBarsPadding().imePadding()) {
                Row(
                    Modifier.padding(start = WildlifeSpacing.Micro, top = 8.dp, end = WildlifeSpacing.Screen, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconCircle(AlbumIcons.Back, stringResource(R.string.back), actions.onBack)
                    SearchField(query, { query = it }, if (here == null) stringResource(R.string.regions_search) else searchIn(here.regionKey), Modifier.weight(1f))
                }
                val where: @Composable () -> Unit = {
                    if (album != null) {
                        SegmentedTabs(
                            listOf(regionName(album.regionKey), stringResource(R.string.search_everywhere)), if (all) 1 else 0, { all = it == 1 },
                            Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Small),
                        )
                    }
                }
                if (results?.nothing == true) {
                    where()
                    WildlifeMessage(
                        stringResource(R.string.search_nothing, query.trim()),
                        stringResource(if (results.moreElsewhere) R.string.search_elsewhere else R.string.search_try_less),
                        action = if (results.moreElsewhere) stringResource(R.string.search_look_everywhere) else null, onAction = { all = true },
                        icon = AlbumIcons.Search,
                    )
                } else LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
                    item("where") { where() }
                    if (results == null) start(here, albums, recent, actions)
                    else results(
                        results, query, here?.regionKey, closed, { closed = ArrayList(if (it in closed) closed - it else closed + it) }, { all = true }, actions,
                    )
                }
            }
        }
    }
}

/** Before writing anything: the last species opened from here, or all the regions. */
private fun LazyListScope.start(here: Album?, albums: List<Album>, recent: List<Long>, actions: CollectionActions) {
    if (here == null) {
        items(albums, key = Album::regionKey) { AlbumRow(it, null) { actions.onOpenAlbum(it.regionKey, null) } }
    } else {
        val opened = recentHits(recent, here, albums)
        if (opened.isNotEmpty()) item("recent") { SectionHeader(stringResource(R.string.search_recent), small = true) }
        hits("recent", opened, actions, here.regionKey)
    }
    item("hint") {
        Text(
            stringResource(R.string.search_hint),
            Modifier.padding(WildlifeSpacing.Screen), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
        )
    }
}

@Composable
private fun Face(progress: SeriesProgress) = remember(progress) { progress.entries.face }
    .let { SpeciesSilhouette(it.silhouette, it.group, Modifier.size(44.dp, 36.dp), AlbumTheme.colors.ink) }

@Composable
private fun searchIn(regionKey: String): String = stringResource(
    when (regionKey) {
        AlbumRegions.MEDITERRANEAN -> R.string.search_in_mediterranean_europe
        AlbumRegions.EAST_AFRICA -> R.string.search_in_east_africa
        AlbumRegions.CARIBBEAN -> R.string.search_in_caribbean
        AlbumRegions.TEMPERATE_EUROPE -> R.string.search_in_temperate_europe
        AlbumRegions.BOREAL_EUROPE -> R.string.search_in_boreal_europe
        AlbumRegions.EASTERN_EUROPE_STEPPE -> R.string.search_in_eastern_europe_steppe
        AlbumRegions.SIBERIA_BOREAL_ASIA -> R.string.search_in_siberia_boreal_asia
        AlbumRegions.MAGHREB_SAHARA -> R.string.search_in_maghreb_sahara
        AlbumRegions.SAHEL -> R.string.search_in_sahel
        AlbumRegions.WEST_CENTRAL_TROPICAL_AFRICA -> R.string.search_in_west_central_tropical_africa
        AlbumRegions.SOUTHERN_AFRICA -> R.string.search_in_southern_africa
        AlbumRegions.TEMPERATE_EAST_ASIA -> R.string.search_in_temperate_east_asia
        AlbumRegions.NORTH_AMERICA -> R.string.search_in_temperate_boreal_north_america
        else -> R.string.search
    },
)

private fun LazyListScope.results(
    results: SearchResults, query: String, regionKey: String?, closed: List<String>, onToggle: (String) -> Unit, onEverywhere: () -> Unit,
    actions: CollectionActions,
) {
    if (regionKey != null) items(results.series, key = { it.series.key }) { progress ->
        ProgressDoor(
            progress.series.name.text(), progress.found, progress.total, { actions.onOpenAlbum(regionKey, progress.series.key) },
        ) { Face(progress) }
    }
    items(results.regions, key = Album::regionKey) { AlbumRow(it, null) { actions.onOpenAlbum(it.regionKey, null) } }
    if (results.guessed || results.noneHere) {
        item("none") {
            Text(
                stringResource(if (results.guessed) R.string.search_guess else R.string.search_none, query.trim()),
                Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
                style = AlbumTheme.type.body,
            )
        }
    }
    for ((key, title, hits) in listOf(
        Triple("found", R.string.found, results.found), Triple("to-find", R.string.filter_to_find, results.toFind),
    )) {
        if (hits.isEmpty()) continue
        item(key) {
            SectionHeader(
                stringResource(title), detail = hits.size.toString(), small = true, open = key !in closed, onAction = { onToggle(key) },
            )
        }
        if (key !in closed) hits(key, hits, actions, regionKey)
    }
    if (results.otherRegions.isNotEmpty()) {
        item("other") {
            SectionHeader(
                stringResource(R.string.search_other_regions), small = true,
                action = if (results.moreElsewhere) stringResource(R.string.show_all) else null, onAction = onEverywhere.takeIf { results.moreElsewhere },
            )
        }
        hits("other", results.otherRegions, actions, regionKey)
    }
}

/** @param here the region that needs no name. */
private fun LazyListScope.hits(key: String, hits: List<SearchHit>, actions: CollectionActions, here: String?) =
    items(hits, key = { "$key-${it.entry.taxonId}" }) { hit ->
        val names = hit.names()
        SpeciesRow(
            hit.entry.card, if (hit.regionKey != here) names + AnnotatedString(" · " + hit.regions()) else names,
            { actions.onSpecies(hit.entry, hit.regionKey) },
            match = if (hit.otherName == null) hit.letters else emptyList(),
        )
    }

/** The regions that have it, or that none does. */
@Composable
private fun SearchHit.regions(): String = when {
    entry.card.number == null -> stringResource(R.string.outside_title)
    inCatalogues.isEmpty() -> regionName(regionKey)
    else -> inCatalogues.map { regionName(it) }.joinToString()
}

/** The scientific name, after the other name if that is the one that was found. */
private fun SearchHit.names() = buildAnnotatedString {
    val italic = SpanStyle(fontStyle = FontStyle.Italic)
    if (otherName == entry.scientificName) {
        withStyle(italic) { append(otherName.underlined(letters)) }
    } else {
        if (otherName != null) {
            append(otherName.underlined(letters))
            append(", ")
        }
        withStyle(italic) { append(entry.scientificName) }
    }
}
