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
import com.wildlife.feasibility.ui.screens.collection.GROUPS
import com.wildlife.feasibility.ui.screens.collection.SearchText
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.collection.namedTaxa
import com.wildlife.feasibility.ui.screens.collection.seriesOf
import com.wildlife.feasibility.ui.screens.collection.withoutNumber
import com.wildlife.feasibility.ui.screens.map.mapArea
import com.wildlife.feasibility.ui.screens.profile.AwardProgress
import com.wildlife.feasibility.ui.screens.profile.awards
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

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
    /** The album of the region where it was made, if that region has one. */
    val regionKey: String?,
    val regionText: CatalogueText?,
    /** The first of its species. */
    val first: Boolean,
    val placeName: String?,
    /** Its area of about 10 km. Null when it is not on the map. */
    val area: GeoPoint?,
    /** The series of its species. Null when nothing says which one. */
    val seriesKey: String? = null,
    /** In danger of extinction in the world, by the catalogue. */
    val threatened: Boolean = false,
) {
    val uuid: String get() = observation.uuid
    val day: LocalDate? = observation.day
    val photoUrl: String? get() = observation.photoUrl
    /** What Animals looks for: the name on its card, the one iNaturalist gives and the scientific one. */
    private val searchNames by lazy { listOfNotNull(name, observation.commonName, observation.scientificName).distinct().map(::SearchText) }

    /** @param query already folded. */
    internal fun isNamed(query: String): Boolean = searchNames.any { it.find(query) != null }

    val confirmed: Boolean get() = observation.qualityGrade == "research"

    /** The best one to stand for many: with a photo, then the ones that mean the most. */
    internal val weight: Int =
        (if (photoUrl != null) 32 else 0) + (if (card != null) 16 else 0) + (if (card?.icon == true) 8 else 0) +
            (if (card?.essential == true) 4 else 0) + (if (first) 2 else 0) + (if (confirmed) 1 else 0)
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

/** A species of the user, wherever they saw it. */
@Immutable
class SeenSpecies(
    /** The oldest first. */
    val sightings: List<Sighting>,
) {
    val card: SpeciesCardModel = sightings.bestFirst().first().card!!
    val firstDay: LocalDate? = sightings.firstNotNullOfOrNull(Sighting::day)

    /** iNaturalist numbers its observations as they arrive, so the first one says when the species entered. */
    internal val firstId: Long = sightings.minOf { it.observation.id }
}

/** What Animals can be grouped by. */
enum class AnimalGrouping { YEAR, OUTING }

/** One part of Animals. Null is for what has no date or is in no outing. */
sealed interface AnimalPart {
    data class Year(val year: Int?) : AnimalPart
    data class Outing(val outing: RecordOuting?) : AnimalPart
}

/** A species of the user, by its first [sighting], or only a sighting. */
@Immutable
class AnimalCard(val sighting: Sighting, val species: SeenSpecies? = null)

/** The animal on top of the home. */
@Immutable
data class Highlight(
    val sighting: Sighting,
    /** Years since then, when it was seen around a day like today. Null for the newest species. */
    val years: Int? = null,
    /** On that same day, and not only that week. */
    val sameDay: Boolean = false,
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
    /** The last one seen for the first time goes first, and the ones without a date at the end. */
    val species: List<SeenSpecies>,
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
    /** What the user chose, also once it is complete. */
    val chosenGoal: ChosenGoal? = null,
) {
    /** Species found in each album, for its landscape. */
    val foundIn: Map<String, Int> = albums.associate { it.regionKey to it.found }
    val speciesCount: Int = species.size
    /** The ones that entered the album last, whenever they were seen. */
    val justAdded: List<SeenSpecies> = species.sortedByDescending(SeenSpecies::firstId).take(JUST_ADDED)

    /** The ones that share an area of about 10 km. The largest first, and in each the best first. */
    val onMap: List<List<Sighting>> =
        sightings.filter { it.area != null }.groupBy { it.area }.values.map { it.bestFirst() }.sortedByDescending { it.size }

    /** The three reasons of `docs/style.md` §10.17, in the order that page has them. */
    val hidden: List<Sighting> = sightings.filter { it.uuid in hiddenFromMap }
    val private: List<Sighting> = sightings.filter { it.area == null && it.uuid !in hiddenFromMap }
    val approximate: List<Sighting> = sightings.filter { it.area != null && it.observation.obscured }

    /** A species is known, and the community has still to confirm it. */
    val waiting: List<Sighting> = sightings.filter { it.observation.qualityGrade == "needs_id" }

    /** The two reasons not to be in the album, §10.16. */
    val unidentified: List<Sighting> = sightings.filter { it.observation.speciesId == null && !it.observation.captive }
    val captive: List<Sighting> = sightings.filter { it.observation.captive }

    /** Gives its colours to the app when the phone does not say where it is. */
    val latestRegion: String? = sightings.firstNotNullOfOrNull(Sighting::regionKey)

    /** How many species were seen for the first time that year. */
    fun newIn(year: Int): Int = species.count { it.firstDay?.year == year }

    /** The places with a photo in one of the [areas] that a map shows. */
    fun placesIn(areas: Set<GeoPoint>): List<RecordPlace> = places.filter { place -> place.sightings.any { it.area in areas } }

    fun place(uuid: String): RecordPlace? = places.firstOrNull { uuid in it }

    fun sighting(uuid: String): Sighting? = sightings.firstOrNull { it.uuid == uuid }

    fun outing(uuid: String): RecordOuting? = outings.firstOrNull { uuid in it }

    /** Every sighting of the same species, the oldest first. */
    fun sameSpecies(sighting: Sighting): List<Sighting> {
        val taxonId = sighting.card?.taxonId ?: return emptyList()
        return sightings.filter { it.card?.taxonId == taxonId }.sortedWith(compareBy(OLDEST_FIRST) { it.observation })
    }

    /** The areas of about 10 km to mark on a map, with the name of the place. Without what the user hides. */
    fun areas(of: List<Sighting>): Map<GeoPoint, String?> =
        of.filter { it.area != null }.groupBy { it.area!! }.mapValues { (_, own) -> own.firstNotNullOfOrNull(Sighting::placeName) }
}

/** What Animals shows as cards, the newest first. The map has none. */
internal fun Records.animalCards(view: AnimalsView): List<AnimalCard> = when (view) {
    AnimalsView.SPECIES -> species.map { seen -> AnimalCard(seen.sightings.firstOrNull { it.day != null } ?: seen.sightings.first(), seen) }
    AnimalsView.SIGHTINGS -> sightings.map { AnimalCard(it) }
    AnimalsView.MAP -> emptyList()
}

/** The ones with [query] in one of their names, in any language the album has. */
internal fun Records.named(cards: List<AnimalCard>, query: String): List<AnimalCard> {
    val text = SearchText(query.trim()).folded
    val inAlbums = albums.flatMap { it.entries + it.outside }
        .filter { entry -> entry.found && entry.searchOtherNames.any { it.find(text) != null } }.mapTo(HashSet()) { it.taxonId }
    return cards.filter { it.sighting.isNamed(text) || it.sighting.card?.taxonId in inAlbums }
}

/** The group a filter shows it in. Plants and all that has no group are together. */
internal val Sighting.filterGroup: String get() = group.takeIf { own -> GROUPS.any { it.first == own } } ?: OTHER_GROUP

internal const val OTHER_GROUP = "other"

/** A species is only in the year and the outing of its first time. The newest go first, and what has no part last. */
internal fun Records.animalParts(cards: List<AnimalCard>, by: AnimalGrouping): List<Pair<AnimalPart, List<AnimalCard>>> = when (by) {
    AnimalGrouping.YEAR -> cards.groupBy { it.sighting.day?.year }.toList()
        .sortedByDescending { (year) -> year ?: Int.MIN_VALUE }
        .map { (year, own) -> AnimalPart.Year(year) to own }
    AnimalGrouping.OUTING -> {
        val outingOf = outings.flatMapIndexed { i, outing -> outing.sightings.map { it.uuid to i } }.toMap()
        cards.groupBy { outingOf[it.sighting.uuid] ?: outings.size }.toSortedMap()
            .map { (i, own) -> AnimalPart.Outing(outings.getOrNull(i)) to own }
    }
}

internal fun records(
    snapshot: Snapshot,
    catalogue: Catalogue,
    hiddenFromMap: Set<String> = emptySet(),
    placeNames: Map<String, PlaceName> = emptyMap(),
    chosenGoal: ChosenGoal? = null,
): Records {
    val content = snapshot.content
    val albums = albums(snapshot, catalogue)
    val numbered = albums.associate { album -> album.regionKey to album.entries.associateBy(AlbumEntry::taxonId) }
    val named = catalogue.namedTaxa()
    val counted = snapshot.observations.filter { !it.captive && it.speciesId != null }
    // Also names captive animals.
    val loose = withoutNumber(snapshot.observations.filter { it.speciesId != null }, snapshot, catalogue, named)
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
            regionKey = guide?.regionKey,
            regionText = content.regionOf(observation)?.let(catalogue.regionTexts::get),
            first = observation.id in firsts,
            placeName = placeNames[observation.placeKey(hiddenFromMap)]?.label,
            area = observation.mapArea(hiddenFromMap),
            seriesKey = entry?.let { snapshot.seriesOf(it.taxonId, named, catalogue) },
            threatened = entry?.taxonId in catalogue.threatened,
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
        species = sightings.filter { it.card != null }.groupBy { it.card!!.taxonId }.values
            .map { own -> SeenSpecies(own.sortedWith(compareBy(OLDEST_FIRST) { it.observation })) }
            .sortedWith(compareByDescending<SeenSpecies, LocalDate?>(nullsFirst()) { it.firstDay }.thenByDescending { it.firstId }),
        goal = goal(albums, snapshot.latestRegion(), chosenGoal),
        goals = goals(albums, snapshot.latestRegion()),
        places = places,
        hiddenFromMap = hiddenFromMap,
        albums = albums,
        awards = awards(albums, sightings, places),
        countries = snapshot.observations
            .mapNotNull { it.placeIds.firstOrNull(content.placeRegions::containsKey) }.distinct().size,
        chosenGoal = chosenGoal,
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
 * The best photo of a day like [today] in another year, or else of the days around it, or else the
 * species that entered last. It is the same until tomorrow or until something new arrives.
 */
internal fun highlight(records: Records, today: LocalDate): Highlight? {
    val around = records.sightings.filter { it.card != null && it.photoUrl != null && it.day?.yearsBefore(today) != null }
    val sameDay = around.filter { it.day!!.month == today.month && it.day.dayOfMonth == today.dayOfMonth }
    sameDay.ifEmpty { around }.bestFirst().firstOrNull()
        ?.let { return Highlight(it, it.day!!.yearsBefore(today), sameDay.isNotEmpty()) }
    val newest = records.justAdded.firstOrNull()?.sightings ?: return null
    return Highlight(newest.firstOrNull { it.photoUrl != null } ?: newest.first())
}

/** How many years ago it was the week around [today]. That week can begin or end in another year. */
private fun LocalDate.yearsBefore(today: LocalDate): Int? = (today.year - year).let { listOf(it, it - 1, it + 1) }
    .firstOrNull { it > 0 && abs(daysBetween(today.minusYears(it.toLong()), this)) <= DAYS_AROUND }

private fun daysBetween(from: LocalDate, to: LocalDate) = ChronoUnit.DAYS.between(from, to).toInt()

/** The one on top of the home and the ones under it. */
private const val JUST_ADDED = 9
private const val DAYS_AROUND = 3
private const val GOAL_SERIES_SPECIES = 8
