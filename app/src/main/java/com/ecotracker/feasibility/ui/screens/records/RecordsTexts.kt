package com.wildlife.feasibility.ui.screens.records

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.StripNumber
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.daysText
import com.wildlife.feasibility.ui.screens.collection.monthsText
import com.wildlife.feasibility.ui.screens.collection.text

@Composable
internal fun Sighting.title(): String = name ?: stringResource(R.string.sighting_unnamed)

/** Its places, or the region when the phone knows no name. It is never invented. */
@Composable
internal fun RecordOuting.title(): String = when (places.size) {
    0 -> regionText?.text() ?: stringResource(R.string.unknown_place)
    1 -> places.single()
    else -> stringResource(R.string.join_two, places.dropLast(1).joinToString(), places.last())
}

/** The same for a place. */
@Composable
internal fun RecordPlace.title(): String = name ?: regionText?.text() ?: stringResource(R.string.unknown_place)

/** Its outings and its species, when it has any. */
@Composable
internal fun RecordPlace.counts(): List<String> = listOfNotNull(
    outings.size.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.outings_count, it, it) },
    species.size.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.species_count, it, it) },
)

@Composable
internal fun RecordOuting.dates(): String = daysText(firstDay, lastDay, appLocale())

/** A trip has its month, or its two months. */
@Composable
internal fun RecordOuting.coverDate(): String =
    if (isTrip) monthsText(firstDay, lastDay, appLocale()) else dates()

/** What an outing has, where its place and its date are already known. */
@Composable
internal fun RecordOuting.count(): String =
    if (speciesCount > 0) pluralStringResource(R.plurals.species_count, speciesCount, speciesCount)
    else pluralStringResource(R.plurals.sightings, sightings.size, sightings.size)

@Composable
internal fun sightingsNumber(count: Int) = StripNumber(AlbumIcons.Photos, count, pluralStringResource(R.plurals.figure_sightings, count))

@Composable
internal fun speciesNumber(count: Int) = StripNumber(AlbumIcons.Paw, count, pluralStringResource(R.plurals.figure_species, count))
