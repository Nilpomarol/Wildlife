package com.wildlife.feasibility.ui.screens.profile

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.Reward
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.screens.collection.Album
import com.wildlife.feasibility.ui.screens.collection.AlbumEntry
import com.wildlife.feasibility.ui.screens.map.mapArea
import com.wildlife.feasibility.ui.screens.records.RecordPlace
import com.wildlife.feasibility.ui.screens.records.Sighting
import com.wildlife.feasibility.ui.screens.records.bestFirst
import java.time.LocalDate

/** What one star needs. [name] only when the stars of an award are about different things. */
@Immutable
data class AwardStep(val done: Int, val total: Int, @StringRes val name: Int? = null) {
    val won: Boolean get() = done >= total.coerceAtLeast(1)
    val part: Float get() = done.toFloat() / total.coerceAtLeast(1)
}

/** A species that an award counts or still needs, and the region of its card. */
@Immutable
data class AwardSpecies(val card: SpeciesCardModel, val regionKey: String?)

/** How far the user is with one award, and where or with what they got the furthest. */
@Immutable
data class AwardProgress(
    val award: Award,
    /** One for each star. */
    val steps: List<AwardStep>,
    /** Only for the award of a region. */
    val regionKey: String? = null,
    /** The ones that count, the best first. */
    val species: List<AwardSpecies> = emptyList(),
    /** The ones that the next star needs, when it is a list of species. */
    val missing: List<AwardSpecies> = emptyList(),
    val place: RecordPlace? = null,
    val friend: Sighting? = null,
    val day: LocalDate? = null,
    val year: Int? = null,
    /** How many sightings there are in each month. */
    val months: List<Int> = emptyList(),
    val regions: List<CatalogueText> = emptyList(),
) {
    val stars: Int = steps.count(AwardStep::won)
    val next: AwardStep? = steps.filterNot(AwardStep::won).maxByOrNull(AwardStep::part)
}

/** The same count for every star. */
internal fun Award.steps(done: Int) = levels.map { AwardStep(done, it) }

/** The rules of `docs/ui_architecture.md` §6.6, in the order of the page. */
internal fun awards(albums: List<Album>, sightings: List<Sighting>, places: List<RecordPlace>): List<AwardProgress> {
    val seen = sightings.filter { it.card != null }
    val species = seen.oneOfEach()
    fun count(award: Award, own: List<Sighting>) = AwardProgress(award, award.steps(own.size), species = own.map(Sighting::forAward))
    return Award.entries.flatMap { award ->
        when (award) {
            Award.Region -> albums.filter { it.found > 0 }.ifEmpty { albums.take(1) }.map(Album::award)
            Award.AllYear -> {
                val months = List(12) { month -> sightings.count { it.day?.monthValue == month + 1 } }
                listOf(AwardProgress(award, award.steps(months.count { it > 0 }), months = months))
            }
            Award.OldFriends -> {
                val friends = seen.filter { it.day != null }.groupBy { it.card!!.taxonId }.values
                    .map { own -> own.bestFirst().first() to own.distinctBy { it.day!!.year }.size }.sortedByDescending { it.second }
                listOf(AwardProgress(
                    award, award.steps(friends.firstOrNull()?.second ?: 0), friend = friends.firstOrNull()?.first,
                    species = friends.filter { it.second > 1 }.map { it.first.forAward() },
                ))
            }
            Award.EveryWeek -> listOf(AwardProgress(award, award.steps(longestRun(sightings.mapNotNull(Sighting::day)))))
            // Where the exact place is hidden, iNaturalist gives a random one.
            Award.NewCorners -> listOf(AwardProgress(
                award, award.steps(sightings.filterNot { it.observation.obscured }.mapNotNull { it.observation.mapArea() }.distinct().size),
            ))
            Award.GreatYear -> {
                val best = seen.filter { it.day != null }.groupBy { it.card!!.taxonId }.values.map { own -> own.minBy { it.day!! } }
                    .groupBy { it.day!!.year }.maxByOrNull { it.value.size }
                listOf(count(award, best?.value.orEmpty().bestFirst()).copy(year = best?.key))
            }
            Award.NightWatch -> listOf(count(award, seen.filter { it.hour?.let { hour -> hour >= 21 || hour < 5 } == true }.oneOfEach()))
            Award.EarlyBird -> listOf(count(award, seen.filter { it.hour in 5..8 }.oneOfEach()))
            Award.FavouriteSpot -> {
                // Without a name, a "place" is the whole region.
                val place = places.filter { it.name != null && it.species.isNotEmpty() }.maxByOrNull { it.species.size }
                listOf(count(award, place?.species.orEmpty().map { it.first }).copy(place = place))
            }
            Award.BigDay -> {
                val best = seen.filter { it.day != null }.groupBy { it.day }.mapValues { it.value.oneOfEach() }.maxByOrNull { it.value.size }
                listOf(count(award, best?.value.orEmpty()).copy(day = best?.key))
            }
            Award.RarelySeen -> listOf(count(award, seen.filter { it.card!!.rarity in RARE }.oneOfEach()))
            Award.Threatened -> listOf(count(award, species.filter(Sighting::threatened)))
            Award.Confirmed -> listOf(AwardProgress(award, award.steps(sightings.count(Sighting::confirmed))))
            Award.Travels -> {
                val regions = sightings.mapNotNull(Sighting::regionText).distinct()
                listOf(AwardProgress(award, award.steps(regions.size), regions = regions))
            }
            else -> listOf(count(award, species.filter { award in it.kinds }))
        }
    }
}

/** The ones with the most stars first, and then the closest to the next one. */
internal fun List<AwardProgress>.closestFirst(): List<AwardProgress> =
    sortedWith(compareByDescending(AwardProgress::stars).thenByDescending { it.next?.part ?: 1f })

/** Each of its three stars is about one thing, and they can come in any order. */
private fun Album.award(): AwardProgress {
    fun List<AlbumEntry>.of(found: Boolean) = filter { it.found == found }.map { AwardSpecies(it.card, regionKey) }
    val lists = listOf(R.string.essentials to essentials, R.string.icons to icons)
    val award = AwardProgress(
        Award.Region,
        listOf(AwardStep(found, REGION_SPECIES, R.string.award_region_species)) +
            lists.map { (name, own) -> AwardStep(own.count(AlbumEntry::found), own.size, name) },
        regionKey, species = entries.of(found = true),
    )
    return award.copy(missing = lists.firstOrNull { it.first == award.next?.name }?.second?.of(found = false).orEmpty())
}

/** The most weeks in a row, from Monday to Sunday, with one of these [days]. */
private fun longestRun(days: List<LocalDate>): Int {
    var run = 0
    var before = Long.MIN_VALUE
    // Day 0 was a Thursday.
    return days.map { Math.floorDiv(it.toEpochDay() + 3, 7L) }.distinct().sorted().maxOfOrNull { week ->
        run = if (week == before + 1) run + 1 else 1
        before = week
        run
    } ?: 0
}

/** The hour where it was seen. */
private val Sighting.hour: Int? get() = observation.observedTime?.substringBefore(':')?.toIntOrNull()

/** The awards that count it for the animal it is, by the series of the catalogue: a wide one, and maybe one inside it. */
private val Sighting.kinds: List<Award>
    get() = listOfNotNull(kind, WITHIN.entries.firstOrNull { seriesKey in it.value }?.key)

private val Sighting.kind: Award?
    get() = when (group) {
        "birds" -> BIRDS.entries.firstOrNull { seriesKey in it.value }?.key ?: Award.LandBirds
        "mammals" -> if (seriesKey == "cete") Award.MarineMammals else Award.Mammals
        "reptiles" -> Award.Reptiles
        "amphibians" -> Award.Amphibians
        "fish" -> Award.Fish
        else -> null
    }

private fun List<Sighting>.oneOfEach() = groupBy { it.card!!.taxonId }.values.map { it.bestFirst().first() }.bestFirst()

private fun Sighting.forAward() = AwardSpecies(card!!, regionKey)

private val BIRDS = mapOf(
    Award.BirdsOfPrey to setOf("rapd", "noct"),
    Award.WaterBirds to setOf("anec", "garsa", "grua", "limi"),
    Award.Seabirds to setOf("gavi", "mari"),
)
private val WITHIN = mapOf(
    Award.Kingfishers to setOf("blau"),
    Award.Carnivores to setOf("carn"),
    Award.Hoofed to setOf("ungu"),
    Award.Snakes to setOf("serp"),
    Award.Turtles to setOf("tort"),
)
private val RARE = setOf(EncounterRarity.RARE, EncounterRarity.VERY_RARE)

/**
 * The XP by what earned it, the most first. It adds up to the total. The bonus of species that fewer
 * people see is counted with the discoveries it belongs to, unless [nameOf] tells them apart.
 */
internal fun xpSources(
    rewards: List<Reward>, nameOf: (RewardType) -> Int = { it.source },
): List<Pair<Int, Int>> =
    rewards.groupBy { nameOf(it.type) }.map { (source, own) -> source to own.sumOf(Reward::xp) }.sortedByDescending { it.second }

@get:StringRes
internal val RewardType.source: Int
    get() = when (this) {
        RewardType.OBSERVATION -> R.string.xp_sightings
        RewardType.NEW_SPECIES -> R.string.xp_new_species
        RewardType.RESEARCH_GRADE -> R.string.xp_confirmed
        RewardType.REGIONAL_DISCOVERY, RewardType.REGIONAL_RARITY -> R.string.xp_regional
        RewardType.REGIONAL_ICON, RewardType.ESSENTIALS_COMPLETE, RewardType.ICONS_COMPLETE -> R.string.xp_icons
    }

private const val REGION_SPECIES = 25
