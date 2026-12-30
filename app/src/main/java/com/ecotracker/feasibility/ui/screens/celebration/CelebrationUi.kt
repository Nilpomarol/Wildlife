package com.wildlife.feasibility.ui.screens.celebration

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.GeneratedProgressionConfig
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.CelebratedSighting
import com.wildlife.feasibility.game.Celebration
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.game.Reward
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.ui.album.AWARD_STARS
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.screens.collection.Album
import com.wildlife.feasibility.ui.screens.collection.AlbumEntry
import com.wildlife.feasibility.ui.screens.profile.AwardProgress
import com.wildlife.feasibility.ui.screens.profile.awards
import com.wildlife.feasibility.ui.screens.profile.source
import com.wildlife.feasibility.ui.screens.profile.xpSources
import com.wildlife.feasibility.ui.screens.records.Goal
import com.wildlife.feasibility.ui.screens.records.RecordOuting
import com.wildlife.feasibility.ui.screens.records.RecordPlace
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.Sighting
import com.wildlife.feasibility.ui.screens.records.bestFirst
import com.wildlife.feasibility.ui.screens.records.goal

/** One step of a celebration, in the form that `docs/style.md` §10.10 gives to it. */
@Immutable
sealed interface CelebrationUi {
    /** A page of its own. */
    sealed interface Page : CelebrationUi

    /** A sheet over the current screen. */
    sealed interface Sheet : CelebrationUi

    /** Everything found before linking. */
    data class Past(
        val sightings: Int,
        val species: Int,
        val countries: Int,
        /** Null when no sighting has a date. */
        val since: Int?,
        /** The best ones, each of another species. */
        val photos: List<SpeciesCardModel>,
        /** The ones with something found, the most first. */
        val regions: List<Album>,
        val progress: Progress,
    ) : Page

    /** The first sighting of a species. */
    data class NewSpecies(
        val sighting: Sighting,
        val xp: List<Pair<Int, Int>>,
        val region: RegionChange?,
        /** In the whole collection, for a sighting that changes no region. */
        val speciesFound: Int,
        val reached: List<Reached>,
    ) : Page

    /** Several things at once, with at least one new species. */
    data class Several(
        /** Every new species, first the Icons and the Essentials that have no page of their own. */
        val cards: List<SpeciesCardModel>,
        /** The rest: a plural text and its number. */
        val others: List<Pair<Int, Int>>,
        /** Null when they are not all from the same one. */
        val outing: RecordOuting?,
        val xp: List<Pair<Int, Int>>,
        val region: RegionChange?,
        val speciesFound: Int,
        val reached: List<Reached>,
    ) : Page

    /** The Essentials or the Icons of a region, all found. After what completed them. */
    data class ListComplete(
        val regionKey: String, val icons: Boolean, val cards: List<SpeciesCardModel>, val xp: Int, val reached: List<Reached>,
    ) : Page

    /** An award that is new, has all its stars or is of a region. The best one of all that was reached. */
    data class NewAward(val award: AwardProgress, val from: Int) : Page

    /** Always the last one. */
    data class NewRank(val from: Rank, val to: Rank, val progress: Progress) : Page

    /** One thing that brings no new species. */
    data class Update(
        val news: SightingNews,
        val xp: List<Pair<Int, Int>>,
        /** How many times the species was found. */
        val times: Int,
        val reached: List<Reached>,
    ) : Sheet

    data class Updates(val news: List<SightingNews>, val reached: List<Reached>) : Sheet
}

/** @param isNew true when it has just become public, false when the community confirmed it. */
@Immutable
data class SightingNews(val sighting: Sighting, val isNew: Boolean, val xp: Int)

/** How many species of one region were found [before] the celebrated sightings, and are now. */
@Immutable
data class RegionChange(val regionKey: String, val before: Int, val found: Int, val total: Int)

/** Something that took more than one sighting. */
@Immutable
sealed interface Reached {
    /** One star more than [from], or several at once. */
    data class AwardEarned(val award: AwardProgress, val from: Int = award.stars - 1) : Reached
    data class GoalReached(val goal: Goal) : Reached
}

/** The steps, one after another. Null while [records] do not have yet the sightings to celebrate. */
internal fun celebrationUi(celebration: Celebration, records: Records): List<CelebrationUi>? = when (celebration) {
    is Celebration.History -> listOf(past(celebration, records)).takeIf { records.sightings.size == celebration.observationCount }
    is Celebration.Sightings -> {
        val byId = records.sightings.associateBy { it.observation.id }
        val news = celebration.sightings.mapNotNull { own ->
            byId[own.observation.id]?.takeIf { it.observation == own.observation }?.let { it to own }
        }
        if (news.size < celebration.sightings.size) null else {
            val all = reached(news, records)
            // The page of a finished list says it, unless it was the last star.
            val inLists = lists(celebration, records, all).flatMap { it.reached }.toSet()
            val best = all.filterIsInstance<Reached.AwardEarned>()
                .filter { it.isComplete || it !in inLists && (it.from == 0 || it.award.regionKey != null) }
                .maxByOrNull { (if (it.isComplete) 2 else 0) + if (it.award.regionKey != null) 1 else 0 }
            val reached = all - setOfNotNull(best)
            val lists = lists(celebration, records, reached)
            sightings(news, records, reached - inLists) + lists +
                listOfNotNull(best?.let { CelebrationUi.NewAward(it.award, it.from) }, newRank(celebration))
        }
    }
}

private fun past(celebration: Celebration.History, records: Records) = CelebrationUi.Past(
    sightings = celebration.observationCount,
    species = records.speciesCount,
    countries = records.countries,
    since = records.sightings.mapNotNull { it.day?.year }.minOrNull(),
    photos = records.sightings.filter { it.photoUrl != null }.bestFirst().mapNotNull(Sighting::card)
        .distinctBy(SpeciesCardModel::taxonId).take(PAST_PHOTOS),
    regions = records.albums.filter { it.found > 0 }.sortedByDescending(Album::found),
    progress = celebration.progress,
)

/** A few new Icons and Essentials by themselves, and then the rest together. What they [reached] goes with the last ones. */
private fun sightings(
    news: List<Pair<Sighting, CelebratedSighting>>, records: Records, reached: List<Reached>,
): List<CelebrationUi> {
    val marked = news.filter { (sighting, own) -> own.isNewSpecies && sighting.card?.run { icon || essential } == true }
        .associateBy { it.first }
    val alone = marked.keys.toList().markedFirst().take(OWN_PAGES).map(marked::getValue)
    val steps = alone.map(::listOf) + listOf(news - alone.toSet()).filter { it.isNotEmpty() }
    return steps.mapIndexed { i, step ->
        together(step, steps.drop(i + 1).flatten(), records, if (i == steps.lastIndex) reached else emptyList())
    }
}

/** The Icons, then the Essentials, and the best first in each. */
private fun List<Sighting>.markedFirst() = bestFirst().sortedBy { if (it.card?.icon == true) 0 else if (it.card?.essential == true) 1 else 2 }

/** @param later what the next steps celebrate, which this one does not count yet. */
private fun together(
    news: List<Pair<Sighting, CelebratedSighting>>, later: List<Pair<Sighting, CelebratedSighting>>, records: Records,
    reached: List<Reached>,
): CelebrationUi {
    val rewards = news.flatMap { it.second.ownRewards }
    val new = news.filter { it.second.isNewSpecies }.map { it.first }
    val region = regionChange(rewards, later.flatMap { it.second.rewards }, records)
    val speciesFound = records.speciesCount - later.count { it.second.isNewSpecies }
    val (only, own) = news.first()
    return when {
        news.size == 1 && new.isNotEmpty() -> CelebrationUi.NewSpecies(
            only, xpSources(rewards) { it.reason }, region, speciesFound, reached,
        )
        new.isNotEmpty() -> CelebrationUi.Several(
            cards = new.markedFirst().mapNotNull(Sighting::card).distinctBy(SpeciesCardModel::taxonId),
            others = others(news, new),
            outing = records.outing(only.uuid)?.takeIf { outing -> news.all { it.first.uuid in outing } },
            xp = xpSources(rewards) { if (it == RewardType.REGIONAL_RARITY) R.string.xp_less_seen else it.source },
            region = region,
            speciesFound = speciesFound,
            reached = reached,
        )
        news.size == 1 -> CelebrationUi.Update(
            only.news(own), xpSources(rewards) { it.reason }, records.sameSpecies(only).size, reached,
        )
        else -> CelebrationUi.Updates(news.map { (sighting, own) -> sighting.news(own) }, reached)
    }
}

private fun Sighting.news(own: CelebratedSighting) = SightingNews(this, own.isNew, own.ownRewards.sumOf(Reward::xp))

/** The XP of a finished list is on the page of that list. */
private val CelebratedSighting.ownRewards: List<Reward> get() = rewards.filter { it.type !in LISTS }

private val CelebratedSighting.isNewSpecies: Boolean get() = rewards.any { it.type == RewardType.NEW_SPECIES }

/** What is not a new species. */
private fun others(news: List<Pair<Sighting, CelebratedSighting>>, new: List<Sighting>): List<Pair<Int, Int>> =
    news.filter { it.first !in new }.groupingBy { (sighting, own) ->
        when {
            !own.isNew -> R.plurals.celebration_more_confirmed
            sighting.observation.captive -> R.plurals.celebration_more_captive
            sighting.observation.speciesId == null -> R.plurals.celebration_more_unidentified
            else -> R.plurals.celebration_more_sightings
        }
    }.eachCount().toList()

/** In the region that changed the most. */
private fun regionChange(rewards: List<Reward>, later: List<Reward>, records: Records): RegionChange? {
    fun List<Reward>.discoveries() = filter { it.type == RewardType.REGIONAL_DISCOVERY }.groupingBy { it.regionKey }.eachCount()
    val (regionKey, new) = rewards.discoveries().maxByOrNull { it.value } ?: return null
    val album = records.albums.firstOrNull { it.regionKey == regionKey } ?: return null
    val found = album.found - (later.discoveries()[regionKey] ?: 0)
    return RegionChange(album.regionKey, found - new, found, album.total)
}

private fun lists(celebration: Celebration.Sightings, records: Records, reached: List<Reached>): List<CelebrationUi.ListComplete> =
    celebration.sightings.flatMap(CelebratedSighting::rewards).filter { it.type in LISTS }.mapNotNull { reward ->
        val album = records.albums.firstOrNull { it.regionKey == reward.regionKey } ?: return@mapNotNull null
        val icons = reward.type == RewardType.ICONS_COMPLETE
        CelebrationUi.ListComplete(
            album.regionKey, icons, (if (icons) album.icons else album.essentials).map(AlbumEntry::card), reward.xp,
            reached.filter {
                when (it) {
                    is Reached.AwardEarned -> it.award.regionKey == album.regionKey
                    is Reached.GoalReached -> !icons && it.goal.seriesKey == null && it.goal.regionKey == album.regionKey
                }
            },
        )
    }

/** The awards and the goal that were not there without the celebrated sightings. */
private fun reached(news: List<Pair<Sighting, CelebratedSighting>>, records: Records): List<Reached> {
    val new = news.filter { it.second.isNew }.mapTo(HashSet()) { it.first }
    val confirmed = news.filterNot { it.second.isNew }.mapTo(HashSet()) { it.first }
    val discovered = news.filter { (_, own) -> own.rewards.any { it.type == RewardType.REGIONAL_DISCOVERY } }
        .groupBy({ it.first.regionKey }, { it.first.card?.taxonId })
    val albums = records.albums.map { album -> discovered[album.regionKey]?.let { album.without(it.toSet()) } ?: album }
    val sightings = (records.sightings - new).map {
        if (it in confirmed) it.copy(observation = it.observation.copy(qualityGrade = "needs_id")) else it
    }
    val places = records.places.mapNotNull { place -> (place.sightings - new).ifEmpty { null }?.let { RecordPlace(it, emptyList()) } }
    val stars = awards(albums, sightings, places).associate { (it.award to it.regionKey) to it.stars }

    val goal = goal(albums, sightings.firstNotNullOfOrNull(Sighting::regionKey), records.chosenGoal)?.takeIf { before ->
        val now = records.albums.first { it.regionKey == before.regionKey }.entries.filter(AlbumEntry::found).mapTo(HashSet(), AlbumEntry::taxonId)
        before.entries.all { it.taxonId in now }
    }
    return listOfNotNull(goal?.let(Reached::GoalReached)) +
        records.awards.map { Reached.AwardEarned(it, stars[it.award to it.regionKey] ?: 0) }.filter { it.award.stars > it.from }
}

private val Reached.AwardEarned.isComplete: Boolean get() = award.stars == AWARD_STARS

private fun Album.without(taxa: Set<Long?>): Album {
    fun List<AlbumEntry>.without() = map { if (it.taxonId in taxa) it.copy(card = it.card.copy(found = false)) else it }
    return copy(
        entries = entries.without(), essentials = essentials.without(), icons = icons.without(),
        series = series.map { it.copy(entries = it.entries.without()) },
    )
}

private fun newRank(celebration: Celebration.Sightings): CelebrationUi.NewRank? {
    val now = celebration.progress.level
    val before = GeneratedProgressionConfig.levels.last { it.thresholdXp <= (celebration.progress.xp - celebration.xp).coerceAtLeast(0) }
    return if (before.thresholdXp >= now.thresholdXp) null
    else CelebrationUi.NewRank(Rank.of(before.key), Rank.of(now.key), celebration.progress)
}

/** Why one sighting brought XP. */
@get:StringRes
private val RewardType.reason: Int
    get() = when (this) {
        RewardType.OBSERVATION -> R.string.xp_one_sighting
        RewardType.NEW_SPECIES -> R.string.xp_one_new_species
        RewardType.RESEARCH_GRADE -> R.string.xp_one_confirmed
        RewardType.REGIONAL_DISCOVERY -> R.string.xp_one_regional
        RewardType.REGIONAL_RARITY -> R.string.xp_one_less_seen
        RewardType.REGIONAL_ICON -> R.string.xp_one_icon
        RewardType.ESSENTIALS_COMPLETE, RewardType.ICONS_COMPLETE -> source
    }

private val LISTS = setOf(RewardType.ESSENTIALS_COMPLETE, RewardType.ICONS_COMPLETE)
private const val PAST_PHOTOS = 8
/** Icons and Essentials with a page each. More of them would be too many pages in a row. */
private const val OWN_PAGES = 3
