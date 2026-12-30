package com.wildlife.feasibility.ui.screens.records

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.CORNERS
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.GeoPoint
import com.wildlife.feasibility.ui.album.MapPhoto
import com.wildlife.feasibility.ui.album.MapWithSheet
import com.wildlife.feasibility.ui.album.MonthStrip
import com.wildlife.feasibility.ui.album.PhotoMap
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.StripNumber
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.album.speciesGrid
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.BackOverPicture
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.partText
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The user's photos on the whole page, and the places in a sheet over it: `docs/style.md` §10.7. */
@Composable
internal fun AnimalsMap(records: Records, actions: RecordsActions, tabs: @Composable (Modifier) -> Unit) {
    var visible by remember(records) { mutableStateOf<Set<GeoPoint>?>(null) }
    val places = visible?.let(records::placesIn) ?: records.places
    var titleHeight by remember { mutableStateOf(AlbumDimens.Target) }
    val density = LocalDensity.current
    MapWithSheet(
        titleHeight,
        map = { modifier ->
            Box(modifier) {
                val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + WildlifeSpacing.Small
                var tabsHeight by remember { mutableStateOf(AlbumDimens.Target) }
                Map(records, actions, top + tabsHeight) { visible = it }
                tabs(
                    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = top)
                        .onSizeChanged { tabsHeight = with(density) { it.height.toDp() } }
                        .semantics {
                            isTraversalGroup = true
                            traversalIndex = -1f
                        },
                )
            }
        },
    ) { modifier ->
        Column(modifier) {
            SectionHeader(
                stringResource(R.string.places_title), Modifier.onSizeChanged { titleHeight = with(density) { it.height.toDp() } }, first = true,
                detail = if (places.size == records.places.size) "" else stringResource(R.string.count_of, places.size, records.places.size),
            )
            val list = rememberLazyListState()
            LaunchedEffect(places) { list.scrollToItem(0) }
            LazyColumn(state = list, contentPadding = PaddingValues(bottom = WildlifeSpacing.Section)) {
                items(places, key = RecordPlace::id) { PlaceRow(it) { actions.onPlace(it.id) } }
                if (records.elsewhere > 0) item("not-on-map") { NotOnMap(records, actions) }
                item("note") {
                    Text(
                        stringResource(R.string.map_note),
                        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Card),
                        style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
                    )
                }
            }
        }
    }
}

/** The page of a user whose sightings have no public place. */
internal fun LazyListScope.nothingOnMap(records: Records, actions: RecordsActions) {
    item("map") { WildlifeMessage(stringResource(R.string.map_none_title), stringResource(R.string.map_none)) }
    if (records.elsewhere > 0) item("not-on-map") { NotOnMap(records, actions) }
}

private val Records.elsewhere get() = hidden.size + private.size + approximate.size

@Composable
private fun NotOnMap(records: Records, actions: RecordsActions) = Row(
    Modifier
        .fillMaxWidth()
        .clickable(role = Role.Button, onClick = actions.onNotOnMap)
        .heightIn(min = AlbumDimens.Target)
        .padding(horizontal = WildlifeSpacing.Screen),
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
    verticalAlignment = Alignment.CenterVertically,
) {
    Text(stringResource(R.string.map_elsewhere), Modifier.weight(1f), style = AlbumTheme.type.body)
    Text(records.elsewhere.toString(), style = AlbumTheme.type.label)
    Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = AlbumTheme.colors.inkSoft)
}

@Composable
private fun Map(records: Records, actions: RecordsActions, top: Dp, onVisible: (Set<GeoPoint>) -> Unit) {
    val areas = remember(records) {
        records.onMap.associateBy { own ->
            val best = own.first()
            MapPhoto(
                best.area!!, best.photoUrl, best.group, own.size, wide = own.all { it.observation.obscured },
                place = own.firstNotNullOfOrNull(Sighting::placeName),
            )
        }
    }
    val photos = remember(areas) { areas.keys.toList() }
    PhotoMap(
        photos, stringResource(R.string.map_description),
        groupText = { group ->
            val count = group.sumOf(MapPhoto::count)
            listOf(
                group.first().place ?: areas.getValue(group.first()).first().title(),
                pluralStringResource(R.plurals.sightings, count, count),
            ).joinToString()
        },
        onOpen = { group, canSplit ->
            val sightings = group.flatMap(areas::getValue)
            val places = sightings.mapNotNull { records.place(it.uuid) }.groupingBy { it }.eachCount()
            when {
                sightings.size == 1 -> actions.onSighting(sightings.single().uuid)
                places.size != 1 && canSplit -> return@PhotoMap false
                places.isNotEmpty() -> actions.onPlace(places.maxBy { it.value }.key.id)
                // Only approximate ones, which that page lists.
                else -> actions.onNotOnMap()
            }
            true
        },
        Modifier.fillMaxSize(), onVisible, top, CORNERS,
    )
}

@Composable
private fun PlaceRow(place: RecordPlace, onOpen: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .clickable(onClickLabel = stringResource(R.string.place_open), role = Role.Button, onClick = onOpen)
        .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
    verticalAlignment = Alignment.CenterVertically,
) {
    Thumbnail(place.best, 64.dp)
    Column(Modifier.weight(1f)) {
        Text(place.title(), style = AlbumTheme.type.cardNameTwo)
        Text(place.counts().joinToString(), style = AlbumTheme.type.small)
    }
}

/** One place, with what the user sees there most and the outings to it. */
@Composable
fun PlaceScreen(id: String, state: RecordsUiState, actions: RecordsActions) {
    val place = state.records?.place(id)
    AlbumTheme(place?.best?.regionKey) {
        AlbumBackground {
            if (place != null) Page(place, state.records, actions)
            else if (!state.loading) Gone(stringResource(R.string.place_gone_title))
            StatusBarCover()
            BackOverPicture(actions.onBack)
        }
    }
}

@Composable
private fun Page(place: RecordPlace, records: Records, actions: RecordsActions) {
    val columns = rememberSpeciesColumns(3)
    var all by rememberSaveable { mutableStateOf(false) }
    val shown = if (all) place.species else place.species.take(MOST_SEEN)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("cover") {
            CoverCard(
                place.best, place.title(),
                place.firstDay?.let { stringResource(R.string.place_since, it.partText("MMMMy", appLocale())) },
                listOf(
                    sightingsNumber(place.sightings.size), speciesNumber(place.species.size),
                    StripNumber(AlbumIcons.Route, place.outings.size, pluralStringResource(R.plurals.figure_outings, place.outings.size)),
                ),
                actions,
            )
        }
        if (place.firstDay != null) {
            item("months") {
                SectionHeader(stringResource(R.string.place_when))
                MonthStrip(
                    place.months, stringResource(R.string.place_months), appLocale(),
                    Modifier.padding(horizontal = WildlifeSpacing.Screen),
                )
            }
        }
        if (place.sightings.any { it.area != null }) {
            item("map") {
                SectionHeader(stringResource(R.string.place_where))
                SightingsMap(place.sightings, records)
            }
        }
        if (shown.isNotEmpty()) {
            item("species") {
                val more = place.species.size > MOST_SEEN
                SectionHeader(
                    stringResource(if (shown.first().second > 1) R.string.place_most else R.string.place_species),
                    action = if (more) stringResource(if (all) R.string.show_less else R.string.show_all) else null,
                    open = if (more) all else null, onAction = if (more) { { all = !all } } else null,
                )
            }
            // The photo from here, not the best one.
            val cards = shown.map { (sighting, times) ->
                sighting.card!!.copy(photoUrl = sighting.photoUrl ?: sighting.card.photoUrl, times = times)
            }
            speciesGrid("species", cards, columns) { card ->
                actions.onSpecies(card.taxonId, card.name, shown.first { it.first.card?.taxonId == card.taxonId }.first.regionKey)
            }
        }
        if (place.outings.isNotEmpty()) {
            item("outings") {
                SectionHeader(stringResource(R.string.outings))
                Carousel(place.outings, RecordOuting::id, AlbumDimens.CarouselWide) { outing, modifier ->
                    // Its place is the name of this page.
                    OutingCover(outing, { actions.onOuting(outing.id) }, modifier, outing.dates(), outing.count())
                }
            }
        }
    }
}

private const val MOST_SEEN = 6
