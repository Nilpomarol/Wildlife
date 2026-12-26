package com.wildlife.feasibility.ui.screens.records

import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.ChosenGoal
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.hasExactPlace
import com.wildlife.feasibility.data.placeKey
import com.wildlife.feasibility.game.OLDEST_FIRST
import com.wildlife.feasibility.game.Outing
import com.wildlife.feasibility.game.day
import com.wildlife.feasibility.game.findHome
import com.wildlife.feasibility.game.findOutings
import com.wildlife.feasibility.game.outingPlaces
import com.wildlife.feasibility.taxonGroupForClass
import com.wildlife.feasibility.ui.album.GeoPoint
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.screens.collection.Album
import com.wildlife.feasibility.ui.screens.collection.AlbumEntry
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.collection.namedTaxa
import com.wildlife.feasibility.ui.screens.collection.withoutNumber
import com.wildlife.feasibility.ui.screens.map.mapArea
import com.wildlife.feasibility.ui.screens.profile.AwardProgress
import com.wildlife.feasibility.ui.screens.profile.awards
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One sighting with the name its album gives it. */
@Immutable
data class Sighting(
    val observation: Observation,
    /** Null when nobody has said yet what it is. */
    val name: String?,
    val nameIsScientific: Boolean,
    val group: String,
    /** Its card in the album. Null for a captive animal and for one without a species. */
    val card: SpeciesCardModel?,
    val essential: Boolean,
    /** The album of the region where it was made, if that region has one. */
    val regionKey: String?,
    val regionText: CatalogueText?,
    /** The first of its species. */
    val first: Boolean,
    val placeName: String?,
    /** Its area of about 10 km. Null when it is not on the map. */
    val area: GeoPoint?,
) {
    val uuid: String get() = observation.uuid
    val day: LocalDate? = observation.day
    val photoUrl: String? get() = observation.photoUrl
    val confirmed: Boolean get() = observation.qualityGrade == "research"

    /** The best one to stand for many: with a photo, then the ones that mean the most. */
    internal val weight: Int =
        (if (photoUrl != null) 32 else 0) + (if (card != null) 16 else 0) + (if (card?.icon == true) 8 else 0) +
            (if (essential) 4 else 0) + (if (first) 2 else 0) + (if (confirmed) 1 else 0)
}

internal fun List<Sighting>.bestFirst(): List<Sighting> = sortedByDescending(Sighting::weight)

/** An [Outing] ready to show. */
@Immutable
class RecordOuting(
    /** The oldest first. */
    val sightings: List<Sighting>,
    val firstDay: LocalDate,
    val lastDay: LocalDate,
    val isTrip: Boolean,
    val away: Boolean,
    /** Names from the phone. Empty when it knows none, and then the region is all that is left. */
    val places: List<String>,
) {
    val best: Sighting = sightings.bestFirst().first()
    val regionText: CatalogueText? = sightings.firstNotNullOfOrNull(Sighting::regionText)
    val days: Int = daysBetween(firstDay, lastDay) + 1
    val speciesCount: Int = sightings.mapNotNull { it.card?.taxonId }.distinct().size
    val new: List<Sighting> = sightings.filter(Sighting::first).bestFirst()

    /** Any of its sightings names an outing, because outings are never stored. */
    val id: String get() = sightings.first().uuid

    operator fun contains(uuid: String): Boolean = sightings.any { it.uuid == uuid }
}

/** Somewhere the user has been, by the name the phone gives it. */
@Immutable
class RecordPlace(
    /** The oldest first. */
    val sightings: List<Sighting>,
    /** The newest first. */
    val outings: List<RecordOuting>,
) {
    val best: Sighting = sightings.bestFirst().first()
    /** Null when the phone knows no name, and then the region is all that is left. */
    val name: String? = sightings.mapNotNull(Sighting::placeName).groupingBy { it }.eachCount().maxByOrNull { it.value }?.key
    val regionText: CatalogueText? = sightings.firstNotNullOfOrNull(Sighting::regionText)
    val firstDay: LocalDate? = sightings.firstNotNullOfOrNull(Sighting::day)
    val months: List<Int> = sightings.monthCounts()

    /** The best sighting of each species and how many there are. The most seen first. */
    val species: List<Pair<Sighting, Int>> = sightings.filter { it.card != null }.groupBy { it.card!!.taxonId }.values
        .map { own -> own.bestFirst().first() to own.size }
        .sortedWith(compareByDescending<Pair<Sighting, Int>> { it.second }.thenByDescending { it.first.weight })

    /** Any of its sightings names a place, because places are never stored. */
    val id: String get() = sightings.first().uuid

    operator fun contains(uuid: String): Boolean = sightings.any { it.uuid == uuid }
}

private fun List<Sighting>.monthCounts() =
    List(12) { month -> count { it.day?.monthValue == month + 1 } }

/** The photos of one year, the best first, and how many species were new in it. */
@Immutable
class RecordYear(val year: Int, val photos: List<Sighting>, val new: Int)

enum class MemoryKind { ANNIVERSARY, TRIP, ICON, LONG_AGO, LATEST }

/** Something to remember today. Its sentences are built only from these facts. */
@Immutable
data class Memory(
    val kind: MemoryKind,
    val outing: RecordOuting,
    /** The large photo. */
    val main: Sighting,
    /** Two other species, for the small photos. */
    val others: List<Sighting>,
    /** Years since then, for [MemoryKind.ANNIVERSARY] and [MemoryKind.LONG_AGO]. */
    val years: Int = 0,
)

/** What to complete next: the Essentials of a region, or else one [series]. */
@Immutable
data class Goal(val regionKey: String, val series: CatalogueText?, val seriesKey: String?, val entries: List<AlbumEntry>) {
    val missing: List<AlbumEntry> = entries.filterNot(AlbumEntry::found)
}

/** Everything that Records, the outings and the sightings show. */
@Immutable
class Records(
    /** The newest first. */
    val sightings: List<Sighting>,
    /** The newest first. */
    val outings: List<RecordOuting>,
    /** The species that entered the album last, whenever they were seen. */
    val justAdded: List<SpeciesCardModel>,
    val goal: Goal?,
    /** Everything that can be the goal, first in the region of the latest sighting. */
    val goals: List<Goal>,
    /** The most visited first. */
    val places: List<RecordPlace>,
    val hiddenFromMap: Set<String>,
    val albums: List<Album>,
    /** The earned ones first, then the closest. */
    val awards: List<AwardProgress>,
    /** How many countries they were seen in. */
    val countries: Int,
) {
    /** Species found in each album, for its landscape. */
    val foundIn: Map<String, Int> = albums.associate { it.regionKey to it.found }
    val speciesCount: Int = sightings.mapNotNull { it.card?.taxonId }.distinct().size
    val photoCount: Int = sightings.sumOf { it.observation.photoUrls.size }
    val trips: List<RecordOuting> = outings.filter(RecordOuting::isTrip)
    val closeToHome: List<RecordOuting> = outings.filter { !it.away && it.sightings.size >= CLOSE_TO_HOME_SIGHTINGS }

    /** The ones that share an area of about 10 km. The largest first, and in each the best first. */
    val onMap: List<List<Sighting>> =
        sightings.filter { it.area != null }.groupBy { it.area }.values.map { it.bestFirst() }.sortedByDescending { it.size }

    /** The three reasons of `docs/style.md` §10.17, in the order that page has them. */
    val hidden: List<Sighting> = sightings.filter { it.uuid in hiddenFromMap }
    val private: List<Sighting> = sightings.filter { it.area == null && it.uuid !in hiddenFromMap }
    val approximate: List<Sighting> = sightings.filter { it.area != null && it.observation.obscured }

    /** The two reasons not to be in the album, §10.16. */
    val unidentified: List<Sighting> = sightings.filter { it.observation.speciesId == null && !it.observation.captive }
    val captive: List<Sighting> = sightings.filter { it.observation.captive }

    /** The newest first. */
    val years: List<RecordYear> = sightings.filter { it.day != null }.groupBy { it.day!!.year }.toSortedMap(reverseOrder())
        .map { (year, own) -> RecordYear(year, own.bestFirst().filter { it.photoUrl != null }, own.count(Sighting::first)) }

    /** Gives their colours to the pages that are about no region. */
    val latestRegion: String? = sightings.firstNotNullOfOrNull(Sighting::regionKey)

    fun place(uuid: String): RecordPlace? = places.firstOrNull { uuid in it }

    fun sighting(uuid: String): Sighting? = sightings.firstOrNull { it.uuid == uuid }

    fun outing(uuid: String): RecordOuting? = outings.firstOrNull { uuid in it }

    /** Every sighting of the same species, the oldest first. */
    fun sameSpecies(sighting: Sighting): List<Sighting> {
        val taxonId = sighting.card?.taxonId ?: return emptyList()
        return sightings.filter { it.card?.taxonId == taxonId }.sortedWith(compareBy(OLDEST_FIRST) { it.observation })
    }

    /** The areas of about 10 km to mark on a map. Without what the user hides. */
    fun areas(of: List<Sighting>): List<GeoPoint> = of.mapNotNull(Sighting::area).distinct()
}

internal fun records(
    snapshot: Snapshot,
    catalogue: Catalogue,
    hiddenFromMap: Set<String> = emptySet(),
    placeNames: Map<String, PlaceName> = emptyMap(),
    chosenGoal: ChosenGoal? = null,
): Records {
    val content = snapshot.content
    val albums = albums(snapshot, catalogue, hiddenFromMap)
    val numbered = albums.associate { album -> album.regionKey to album.entries.associateBy(AlbumEntry::taxonId) }
    val essentials = content.guides.associate { it.regionKey to it.essentials }
    val named = catalogue.namedTaxa()
    val counted = snapshot.observations.filter { !it.captive && it.speciesId != null }
    // Also names captive animals.
    val loose = withoutNumber(snapshot.observations.filter { it.speciesId != null }, content, named)
        .associateBy(AlbumEntry::taxonId)
    val firsts = counted.filter { it.day != null }.groupBy(content::collectionTaxon)
        .mapTo(HashSet()) { (_, own) -> own.minWith(OLDEST_FIRST).id }

    val sightings = snapshot.observations.map { observation ->
        val guide = content.guideOf(observation)
        val guideTaxon = guide?.let { content.guideTaxon(it, observation) }
        val entry = if (observation.speciesId == null) null
        else guideTaxon?.let { numbered[guide.regionKey]?.get(it) } ?: loose[content.collectionTaxon(observation)]
        Sighting(
            observation = observation,
            name = entry?.card?.name ?: observation.commonName ?: observation.scientificName,
            nameIsScientific = entry?.card?.nameIsScientific ?: (observation.commonName == null),
            group = entry?.card?.group ?: taxonGroupForClass(observation.iconicTaxon).orEmpty(),
            card = entry?.card?.takeIf { !observation.captive },
            essential = guideTaxon != null && guideTaxon in essentials.getValue(guide.regionKey),
            regionKey = guide?.regionKey,
            regionText = content.regionOf(observation)?.let(catalogue.regionTexts::get),
            first = observation.id in firsts,
            placeName = placeNames[observation.placeKey(hiddenFromMap)]?.label,
            area = observation.mapArea(hiddenFromMap),
        )
    }
    val byId = sightings.associateBy { it.observation.id }
    val outings = findOutings(snapshot.observations, findHome(snapshot.observations)).map { outing ->
        RecordOuting(
            sightings = outing.sightings.map { byId.getValue(it.id) },
            firstDay = outing.firstDay,
            lastDay = outing.lastDay,
            isTrip = outing.isTrip,
            away = outing.away,
            places = outingPlaces(outing, placeNames, hiddenFromMap),
        )
    }
    val places = places(sightings, outings) { placeNames[it.observation.placeKey(hiddenFromMap)]?.country }
    return Records(
        sightings = sightings,
        outings = outings,
        justAdded = sightings.filter { it.card != null }.groupBy { it.card!!.taxonId }.values
            .map { own -> own.minBy { it.observation.id } }
            .sortedByDescending { it.observation.id }
            .take(JUST_ADDED).map { it.card!! },
        goal = goal(albums, snapshot.latestRegion(), chosenGoal),
        goals = goals(albums, snapshot.latestRegion()),
        places = places,
        hiddenFromMap = hiddenFromMap,
        albums = albums,
        awards = awards(albums, sightings, places),
        countries = snapshot.observations
            .mapNotNull { it.placeIds.firstOrNull(content.placeRegions::containsKey) }.distinct().size,
    )
}

/** Sightings with an approximate place are in none, because their town would be a guess. */
private fun places(
    sightings: List<Sighting>, outings: List<RecordOuting>, countryOf: (Sighting) -> String?,
): List<RecordPlace> = sightings.filter { it.area != null && it.observation.hasExactPlace }
    // The phone writes one place in more than one way, such as "Kotor" and "KOTOR".
    .groupBy { (it.placeName?.lowercase() ?: it.regionText) to countryOf(it) }.values
    .map { own ->
        val ids = own.mapTo(HashSet(), Sighting::uuid)
        RecordPlace(
            own.sortedWith(compareBy(OLDEST_FIRST) { it.observation }),
            outings.filter { outing -> outing.sightings.any { it.uuid in ids } },
        )
    }
    .sortedWith(compareByDescending<RecordPlace> { it.outings.size }.thenByDescending { it.species.size }.thenBy { it.name })

/** The region of the latest sighting that counts for an album. */
internal fun Snapshot.latestRegion(): String? =
    observations.firstNotNullOfOrNull { if (it.captive || it.speciesId == null) null else content.guideOf(it)?.regionKey }

/**
 * The one the user chose, until it is complete. Otherwise, the Essentials of the region of the latest
 * sighting. Once they are complete, the fullest of its larger series.
 */
internal fun goal(albums: List<Album>, latestRegion: String?, chosen: ChosenGoal?): Goal? {
    albums.firstOrNull { it.regionKey == chosen?.regionKey }?.goal(chosen?.seriesKey)?.takeIf { it.missing.isNotEmpty() }
        ?.let { return it }
    val album = albums.firstOrNull { it.regionKey == latestRegion } ?: return null
    if (album.essentials.any { !it.found }) return album.goal(null)
    return album.series.filter { it.total >= GOAL_SERIES_SPECIES && it.found < it.total }
        .maxByOrNull { it.found.toFloat() / it.total }
        ?.let { album.goal(it.series.key) }
}

/** The Essentials and every series that is begun but not complete, the fullest first. */
private fun goals(albums: List<Album>, latestRegion: String?): List<Goal> =
    albums.filter { it.found > 0 }.sortedByDescending { it.regionKey == latestRegion }.flatMap { album ->
        val series = album.series.filter { it.found in 1..<it.total }.sortedByDescending { it.found.toFloat() / it.total }
        (listOf(null) + series.map { it.series.key }).mapNotNull(album::goal).filter { it.missing.isNotEmpty() }
    }

private fun Album.goal(seriesKey: String?): Goal? =
    if (seriesKey == null) Goal(regionKey, null, null, essentials)
    else series.firstOrNull { it.series.key == seriesKey }?.let { Goal(regionKey, it.series.name, seriesKey, it.entries) }

/**
 * Up to three memories for [today], in the order of `docs/ui_architecture.md` §6.6. Where several
 * would do, the day decides, so that the page is the same until tomorrow.
 */
internal fun memories(records: Records, today: LocalDate): List<Memory> {
    val past = records.outings.filter { it.firstDay <= today }
    val pictured = past.filter { it.best.photoUrl != null }.ifEmpty { past }

    val anniversary = pictured.mapNotNull { outing ->
        outing.sightings.filter { it.day!!.isYearsBefore(today) }.ifEmpty { null }?.let { outing to it }
    }.ofTheDay(today)?.let { (outing, thatDay) ->
        memory(MemoryKind.ANNIVERSARY, outing, thatDay, years = today.year - thatDay.first().day!!.year)
    }
    val trip = pictured.filter { it.days >= LARGE_TRIP_DAYS && it.isTrip }.ofTheDay(today)
        ?.let { memory(MemoryKind.TRIP, it) }
    val icon = pictured.flatMap { outing -> outing.new.filter { it.card?.icon == true }.map { outing to it } }
        .ofTheDay(today)
        ?.let { (outing, found) ->
            memory(MemoryKind.ICON, outing).run {
                copy(main = found, others = (listOf(main) + others).filter { it.card?.taxonId != found.card?.taxonId }.take(2))
            }
        }
    val longAgo = pictured.filter { it.places.isNotEmpty() }.groupBy { it.places.toSet() }.values
        .map { visits -> visits.maxBy(RecordOuting::lastDay) }
        .filter { it.sightings.size >= CLOSE_TO_HOME_SIGHTINGS && yearsBetween(it.lastDay, today) >= LONG_AGO_YEARS }
        .ofTheDay(today)
        ?.let { memory(MemoryKind.LONG_AGO, it, years = yearsBetween(it.lastDay, today)) }
    val latest = pictured.firstOrNull()?.let { memory(MemoryKind.LATEST, it) }

    return listOfNotNull(anniversary, trip, icon, longAgo, latest).distinctBy { it.outing.id }.take(MEMORIES)
}

private fun memory(
    kind: MemoryKind,
    outing: RecordOuting,
    sightings: List<Sighting> = outing.sightings,
    years: Int = 0,
): Memory {
    val best = sightings.bestFirst()
    val others = best.filter { it.photoUrl != null && it.card != null && it.card.taxonId != best.first().card?.taxonId }
        .distinctBy { it.card!!.taxonId }
    return Memory(kind, outing, best.first(), others.take(2), years)
}

private fun <T> List<T>.ofTheDay(today: LocalDate): T? =
    if (isEmpty()) null else this[today.toEpochDay().mod(size)]

private fun LocalDate.isYearsBefore(today: LocalDate) =
    year < today.year && month == today.month && dayOfMonth == today.dayOfMonth

private fun daysBetween(from: LocalDate, to: LocalDate) = ChronoUnit.DAYS.between(from, to).toInt()

private fun yearsBetween(from: LocalDate, to: LocalDate) = ChronoUnit.YEARS.between(from, to).toInt()

/**
 * Splits photos into rows that fill the width at about the same height. The last row may be shorter.
 *
 * @param ratios width by height of each photo.
 * @param width how many times wider than high a full row is.
 */
internal fun photoRows(ratios: List<Float>, width: Float): List<IntRange> = buildList {
    var start = 0
    var sum = 0f
    ratios.forEachIndexed { i, ratio ->
        sum += ratio
        if (sum >= width) {
            add(start..i)
            start = i + 1
            sum = 0f
        }
    }
    if (start < ratios.size) add(start..ratios.lastIndex)
}

private const val CLOSE_TO_HOME_SIGHTINGS = 3
private const val JUST_ADDED = 3
private const val GOAL_SERIES_SPECIES = 8
private const val LARGE_TRIP_DAYS = 5
private const val LONG_AGO_YEARS = 2
private const val MEMORIES = 3
