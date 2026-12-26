package com.wildlife.feasibility.ui.screens.records

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.daysText
import com.wildlife.feasibility.ui.screens.collection.longText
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

/** A trip is remembered by its month, or its two months. */
@Composable
internal fun RecordOuting.coverDate(): String =
    if (isTrip) monthsText(firstDay, lastDay, appLocale()) else dates()

@Composable
internal fun RecordOuting.counts(): String {
    val all = pluralStringResource(R.plurals.sightings, sightings.size, sightings.size)
    if (speciesCount == 0) return "$all."
    val species = pluralStringResource(R.plurals.species_count, speciesCount, speciesCount)
    return if (new.isEmpty()) stringResource(R.string.counts, all, species) else {
        stringResource(R.string.counts_new, all, species, pluralStringResource(R.plurals.seen_first, new.size, new.size))
    }
}

@Composable
internal fun Memory.title(): String {
    val place = outing.title()
    return when (kind) {
        MemoryKind.ANNIVERSARY -> pluralStringResource(R.plurals.memory_anniversary, years, years, place)
        MemoryKind.TRIP -> pluralStringResource(R.plurals.memory_trip, outing.days, outing.days, place)
        MemoryKind.ICON -> stringResource(R.string.memory_icon, main.title())
        MemoryKind.LONG_AGO -> pluralStringResource(R.plurals.memory_long_ago, years, years, place)
        MemoryKind.LATEST -> stringResource(R.string.memory_latest, place)
    }
}

/** The line of detail under the sentence. Null when there is nothing to add. */
@Composable
internal fun Memory.line(): String? {
    val species = pluralStringResource(R.plurals.species_count, outing.speciesCount, outing.speciesCount)
        .takeIf { outing.speciesCount > 0 }
    return when (kind) {
        MemoryKind.ANNIVERSARY ->
            if (main.first) stringResource(R.string.memory_first, main.title()) else species
        MemoryKind.TRIP, MemoryKind.LONG_AGO -> joined(species, outing.coverDate())
        MemoryKind.ICON -> joined(main.day?.longText(appLocale()), outing.title())
        MemoryKind.LATEST -> joined(
            outing.dates(), species,
            outing.new.size.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.new_count, it, it) },
        )
    }
}

private fun joined(vararg parts: String?): String = parts.filterNotNull().joinToString()
