package com.wildlife.feasibility.ui.screens.records

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.SegmentedTabs
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.VERY_LARGE_TEXT
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The user's photos by year, by outing or all of them. */
@Composable
fun PhotosScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.photos_title), state, actions) { records ->
        if (records.photoCount == 0) {
            return@RecordsPage WildlifeMessage(stringResource(R.string.photos_none_title), stringResource(R.string.photos_none))
        }
        var view by rememberSaveable { mutableIntStateOf(OUTINGS) }
        val years = rememberLazyListState()
        val outings = rememberLazyListState()
        val all = rememberLazyGridState()
        val rowWidth = photoRowWidth()
        // The last photos can be scrolled above the control.
        val control = AlbumDimens.Target * if (LocalDensity.current.fontScale >= VERY_LARGE_TEXT) 3 else 1
        val end = PaddingValues(
            bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + control + WildlifeSpacing.Large * 2,
        )
        Box(Modifier.fillMaxSize()) {
            when (view) {
                YEARS -> LazyColumn(Modifier.fillMaxSize(), years, contentPadding = end) {
                    records.years.filter { it.photos.isNotEmpty() }.forEach { year ->
                        item(year.year) {
                            GroupHeader(
                                year.year.toString(),
                                if (year.new == 0) "" else pluralStringResource(R.plurals.new_species, year.new, year.new),
                            )
                        }
                        photos(year.year.toString(), year.photos.take(YEAR_PHOTOS), rowWidth, actions.onSighting)
                    }
                }
                OUTINGS -> LazyColumn(Modifier.fillMaxSize(), outings, contentPadding = end) {
                    records.outings.forEach { outing ->
                        val best = outing.sightings.bestFirst().filter { it.photoUrl != null }
                        // With many outings, the ones with little to see would hide the others.
                        if (best.isEmpty() || outing.sightings.size < FULL_OUTING && records.outings.size >= MANY_OUTINGS) return@forEach
                        item(outing.id) { GroupHeader(outing.title(), outing.dates()) { actions.onOuting(outing.id) } }
                        photos(outing.id, best.take(if (outing.isTrip) TRIP_PHOTOS else FULL_OUTING), rowWidth, actions.onSighting)
                    }
                }
                else -> {
                    val photos = remember(records) { records.sightings.flatMap { own -> own.observation.photoUrls.map { own to it } } }
                    LazyVerticalGrid(
                        GridCells.Adaptive(84.dp), Modifier.fillMaxSize(), all, end,
                        verticalArrangement = Arrangement.spacedBy(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        items(photos) { (sighting, url) ->
                            UserPhoto(
                                url, sighting.group,
                                Modifier.aspectRatio(1f).clickable(
                                    onClickLabel = stringResource(R.string.species_open_sighting), role = Role.Button,
                                ) { actions.onSighting(sighting.uuid) },
                                description = sighting.title(),
                            )
                        }
                    }
                }
            }
            SegmentedTabs(
                listOf(stringResource(R.string.photos_years), stringResource(R.string.outings), stringResource(R.string.all)),
                view, { view = it },
                Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = WildlifeSpacing.Section, vertical = WildlifeSpacing.Screen)
                    .widthIn(max = 420.dp)
                    .shadow(AlbumDimens.CardElevation, AlbumShapes.Tabs)
                    .clip(AlbumShapes.Tabs),
            )
        }
    }

/** A few photos of many, so the ones that would not fill the last row stay out. */
private fun LazyListScope.photos(key: String, photos: List<Sighting>, rowWidth: Float, onSighting: (String) -> Unit) {
    val rows = photoRows(photos.map(Sighting::ratio), rowWidth)
    val full = rows.filter { row -> photos.slice(row).map(Sighting::ratio).sum() >= rowWidth * 0.8f }
    items(full.ifEmpty { rows }, key = { "$key-${it.first}" }) { row -> PhotoRow(photos.slice(row), rowWidth, onSighting) }
}

private const val YEARS = 0
private const val OUTINGS = 1
private const val YEAR_PHOTOS = 7
private const val TRIP_PHOTOS = 9
private const val FULL_OUTING = 5
private const val MANY_OUTINGS = 8
