package com.wildlife.feasibility.ui.screens.records

import android.content.res.Configuration
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.MapPhoto
import com.wildlife.feasibility.ui.album.MonthStrip
import com.wildlife.feasibility.ui.album.PhotoMap
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeLoading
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

/** The user's photos on the map, and the places with the months they have been there: `docs/style.md` §10.7. */
@Composable
fun PlacesScreen(state: RecordsUiState, actions: RecordsActions) = AlbumTheme(state.records?.latestRegion) {
    AlbumBackground {
        val records = state.records
        if (records != null) Page(records, actions)
        else if (state.loading) WildlifeLoading(stringResource(R.string.records_loading), underBack())
        StatusBarCover()
        BackOverPicture(actions.onBack)
    }
}

@Composable
private fun Page(records: Records, actions: RecordsActions) {
    val elsewhere = records.hidden.size + records.private.size + records.approximate.size
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("map") {
            if (records.onMap.isEmpty()) {
                WildlifeMessage(stringResource(R.string.map_none_title), stringResource(R.string.map_none), underBack())
            } else {
                Map(records, actions)
                Text(
                    stringResource(R.string.map_note),
                    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Card),
                    style = AlbumTheme.type.small,
                    color = AlbumTheme.colors.inkSoft,
                )
            }
        }
        if (elsewhere > 0) {
            item("not-on-map") {
                Row(
                    Modifier
                        .padding(top = WildlifeSpacing.Small)
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClick = actions.onNotOnMap)
                        .heightIn(min = AlbumDimens.Target)
                        .padding(horizontal = WildlifeSpacing.Screen),
                    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.map_elsewhere), Modifier.weight(1f), style = AlbumTheme.type.body)
                    Text(elsewhere.toString(), style = AlbumTheme.type.label)
                    Icon(AlbumIcons.Next, null, Modifier.size(19.dp), tint = AlbumTheme.colors.inkSoft)
                }
            }
        }
        if (records.places.isNotEmpty()) item("places") { SectionHeader(stringResource(R.string.places_title)) }
        items(records.places, key = RecordPlace::id) { PlaceRow(it) { actions.onPlace(it.id) } }
    }
}

@Composable
private fun Map(records: Records, actions: RecordsActions) {
    val phone = LocalConfiguration.current
    val areas = remember(records) {
        records.onMap.associateBy { own ->
            val best = own.first()
            MapPhoto(best.area!!, best.photoUrl, best.group, own.size, wide = own.all { it.observation.obscured })
        }
    }
    val photos = remember(areas) { areas.keys.toList() }
    PhotoMap(
        photos, stringResource(R.string.map_description),
        groupText = { group ->
            val count = group.sumOf(MapPhoto::count)
            val own = areas.getValue(group.first())
            listOf(
                own.firstNotNullOfOrNull(Sighting::placeName) ?: own.first().title(),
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
        Modifier.fillMaxWidth().height(
            if (phone.orientation == Configuration.ORIENTATION_LANDSCAPE) 250.dp else 470.dp,
        ),
        covered = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
    )
}

@Composable
private fun PlaceRow(place: RecordPlace, onOpen: () -> Unit) = Row(
    Modifier
        .fillMaxWidth()
        .clickable(onClickLabel = stringResource(R.string.place_open), role = Role.Button, onClick = onOpen)
        .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Screen),
) {
    Thumbnail(place.best, 84.dp)
    Column(Modifier.weight(1f)) {
        Text(place.title(), style = AlbumTheme.type.cardNameTwo)
        Text(place.counts().joinToString(), style = AlbumTheme.type.small)
        if (place.months.any { it > 0 }) {
            MonthStrip(
                place.months, stringResource(R.string.place_months), appLocale(),
                Modifier.padding(top = WildlifeSpacing.Small),
            )
        }
    }
}

/** One place, with what the user sees there most and the outings to it. */
@Composable
fun PlaceScreen(id: String, state: RecordsUiState, actions: RecordsActions) {
    val place = state.records?.place(id)
    AlbumTheme(place?.best?.regionKey) {
        AlbumBackground {
            if (place != null) Page(place, actions)
            else if (!state.loading) Gone(stringResource(R.string.place_gone_title))
            StatusBarCover()
            BackOverPicture(actions.onBack)
        }
    }
}

@Composable
private fun Page(place: RecordPlace, actions: RecordsActions) {
    val columns = rememberSpeciesColumns(3)
    val most = place.species.take(MOST_SEEN)
    val cards = most.map { (sighting, times) ->
        // The photo from here, not the best one.
        sighting.card!!.copy(
            photoUrl = sighting.photoUrl ?: sighting.card.photoUrl,
            line = pluralStringResource(R.plurals.times_seen, times, times),
        )
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("photo") {
            if (place.best.photoUrl == null) Spacer(underBack())
            else UserPhoto(place.best.photoUrl, place.best.group, Modifier.fillMaxWidth().height(largePhotoHeight()), large = true)
        }
        item("title") {
            Column(
                Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen),
                verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            ) {
                Text(place.title(), Modifier.semantics { heading() }, style = AlbumTheme.type.pageTitleLarge)
                Text(place.counts().joinToString(), style = AlbumTheme.type.lead)
                place.firstDay?.let {
                    Text(stringResource(R.string.place_since, it.partText("MMMMy", appLocale())), style = AlbumTheme.type.body)
                    MonthStrip(
                        place.months, stringResource(R.string.place_months), appLocale(),
                        Modifier.padding(top = WildlifeSpacing.Small),
                    )
                }
            }
        }
        if (cards.isNotEmpty()) {
            item("species") {
                SectionHeader(stringResource(if (most.first().second > 1) R.string.place_most else R.string.place_species))
            }
            speciesGrid("species", cards, columns) { card ->
                actions.onSpecies(card.taxonId, card.name, most.first { it.first.card?.taxonId == card.taxonId }.first.regionKey)
            }
        }
        if (place.outings.isNotEmpty()) {
            item("outings") {
                SectionHeader(stringResource(R.string.outings))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = WildlifeSpacing.Screen),
                    horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridTwoColumnGap),
                ) {
                    items(place.outings, key = RecordOuting::id) { OutingCover(it, { actions.onOuting(it.id) }) }
                }
            }
        }
    }
}

private const val MOST_SEEN = 6
