package com.wildlife.feasibility.ui.screens.celebration

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.CelebratedSighting
import com.wildlife.feasibility.game.Celebration
import com.wildlife.feasibility.game.GameRules
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.game.Reward
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.game.steps
import com.wildlife.feasibility.ui.album.AWARD_STARS
import com.wildlife.feasibility.ui.album.RankLevel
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

/**
 * One step of a celebration, in the form that `docs/style.md` §10.10 gives to it. The last one about sightings
 * has the goal that they completed, and the new level when the rank is the same.
 */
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
        val goal: Goal? = null,
        val level: RankLevel? = null,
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
        val goal: Goal? = null,
        val level: RankLevel? = null,
    ) : Page

    /** The Essentials or the Icons of a region, all found. After what completed them. */
    data class ListComplete(
        val regionKey: String, val icons: Boolean, val cards: List<SpeciesCardModel>, val xp: Int, val goal: Goal? = null,
    ) : Page

    /** An award that gained one or more stars. Shown in sequence after the sightings and finished lists. */
    data class NewAward(val award: AwardProgress, val from: Int) : Page

    /** Always the last one. */
    data class NewRank(val from: RankLevel, val to: RankLevel, val progress: Progress) : Page

    /** One thing that brings no new species. */
    data class Update(
        val news: SightingNews,
        val xp: List<Pair<Int, Int>>,
        /** How many times the species was found. */
        val times: Int,
        val goal: Goal? = null,
        val level: RankLevel? = null,
    ) : Sheet

    data class Updates(val news: List<SightingNews>, val goal: Goal? = null, val level: RankLevel? = null) : Sheet
}

/** @param isNew true when it has just become public, false when the community confirmed it. */
@Immutable
data class SightingNews(val sighting: Sighting, val isNew: Boolean, val xp: Int)

/** How many species of one region were found [before] the celebrated sightings, and are now. */
@Immutable
data class RegionChange(val regionKey: String, val before: Int, val found: Int, val total: Int)

/** The steps, one after another. Null while [records] do not have yet the sightings to celebrate. */
internal fun celebrationUi(celebration: Celebration, records: Records): List<CelebrationUi>? = when (celebration) {
    is Celebration.History -> listOf(past(celebration, records)).takeIf { records.sightings.size == celebration.observationCount }
    is Celebration.Sightings -> {
        val byId = records.sightings.associateBy { it.observation.id }
        val news = celebration.sightings.mapNotNull { own ->
            byId[own.observation.id]?.takeIf { it.observation == own.observation }?.let { it to own }
        }
        if (news.size < celebration.sightings.size) null else {
            val (goal, earnedAwards) = milestones(news, records)
            val lists = lists(celebration, records, goal)
            val sightingGoal = goal.takeUnless { g -> lists.any { it.goal == g } }
            val awardPages = earnedAwards
                .sortedByDescending { (if (it.isComplete) 4 else 0) + (if (it.award.regionKey != null) 2 else 0) + if (it.from == 0) 1 else 0 }
                .map { CelebrationUi.NewAward(it.award, it.from) }
            val (before, now) = celebration.levels()
            val newRank = if (now.rank > before.rank) CelebrationUi.NewRank(before, now, celebration.progress) else null
            val newLevel = now.takeIf { it.rank == before.rank && it.level > before.level }
            sightings(news, records, sightingGoal, newLevel) + lists + awardPages + listOfNotNull(newRank)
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

/** A few new Icons and Essentials by themselves, and then the rest together. A completed [goal] and a new [level] go with the last ones. */
private fun sightings(
    news: List<Pair<Sighting, CelebratedSighting>>, records: Records, goal: Goal?, level: RankLevel?,
): List<CelebrationUi> {
    val marked = news.filter { (sighting, own) -> own.isNewSpecies && sighting.card?.run { icon || essential } == true }
        .associateBy { it.first }
    val alone = marked.keys.toList().markedFirst().take(OWN_PAGES).map(marked::getValue)
    val steps = alone.map(::listOf) + listOf(news - alone.toSet()).filter { it.isNotEmpty() }
    return steps.mapIndexed { i, step ->
        val isLast = i == steps.lastIndex
        together(step, steps.drop(i + 1).flatten(), records, goal.takeIf { isLast }, level.takeIf { isLast })
    }
}

/** The Icons, then the Essentials, and the best first in each. */
private fun List<Sighting>.markedFirst() = bestFirst().sortedBy { if (it.card?.icon == true) 0 else if (it.card?.essential == true) 1 else 2 }

/** @param later what the next steps celebrate, which this one does not count yet. */
private fun together(
    news: List<Pair<Sighting, CelebratedSighting>>, later: List<Pair<Sighting, CelebratedSighting>>, records: Records,
    goal: Goal?, level: RankLevel?,
): CelebrationUi {
    val rewards = news.flatMap { it.second.ownRewards }
    val new = news.filter { it.second.isNewSpecies }.map { it.first }
    val region = regionChange(rewards, later.flatMap { it.second.rewards }, records)
    val speciesFound = records.speciesCount - later.count { it.second.isNewSpecies }
    val (only, own) = news.first()
    return when {
        news.size == 1 && new.isNotEmpty() -> CelebrationUi.NewSpecies(
            only, xpSources(rewards) { it.reason }, region, speciesFound, goal, level,
        )
        new.isNotEmpty() -> CelebrationUi.Several(
            cards = new.markedFirst().mapNotNull(Sighting::card).distinctBy(SpeciesCardModel::taxonId),
            others = others(news, new),
            outing = records.outing(only.uuid)?.takeIf { outing -> news.all { it.first.uuid in outing } },
            xp = xpSources(rewards) { if (it == RewardType.REGIONAL_RARITY) R.string.xp_less_seen else it.source },
            region = region,
            speciesFound = speciesFound,
            goal = goal,
            level = level,
        )
        news.size == 1 -> CelebrationUi.Update(
            only.news(own), xpSources(rewards) { it.reason }, records.sameSpecies(only).size, goal, level,
        )
        else -> CelebrationUi.Updates(news.map { (sighting, own) -> sighting.news(own) }, goal, level)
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

private fun lists(celebration: Celebration.Sightings, records: Records, goal: Goal?): List<CelebrationUi.ListComplete> =
    celebration.sightings.flatMap(CelebratedSighting::rewards).filter { it.type in LISTS }.mapNotNull { reward ->
        val album = records.albums.firstOrNull { it.regionKey == reward.regionKey } ?: return@mapNotNull null
        val icons = reward.type == RewardType.ICONS_COMPLETE
        CelebrationUi.ListComplete(
            album.regionKey, icons, (if (icons) album.icons else album.essentials).map(AlbumEntry::card), reward.xp,
            goal?.takeIf { !icons && it.seriesKey == null && it.regionKey == album.regionKey },
        )
    }

private data class EarnedAward(val award: AwardProgress, val from: Int) {
    val isComplete: Boolean get() = award.stars == AWARD_STARS
}

/** The goal and awards that were not there without the celebrated sightings. */
private fun milestones(news: List<Pair<Sighting, CelebratedSighting>>, records: Records): Pair<Goal?, List<EarnedAward>> {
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
    val earnedAwards = records.awards
        .map { EarnedAward(it, stars[it.award to it.regionKey] ?: 0) }
        .filter { it.award.stars > it.from }
    return goal to earnedAwards
}

private fun Album.without(taxa: Set<Long?>): Album {
    fun List<AlbumEntry>.without() = map { if (it.taxonId in taxa) it.copy(card = it.card.copy(found = false)) else it }
    return copy(
        entries = entries.without(), essentials = essentials.without(), icons = icons.without(),
        series = series.map { it.copy(entries = it.entries.without()) },
    )
}

/** Without the XP of the celebrated sightings, and with it. */
private fun Celebration.Sightings.levels(): Pair<RankLevel, RankLevel> {
    val xpBefore = (progress.xp - xp).coerceAtLeast(0)
    return RankLevel.of(GameRules().levels.steps().last { it.thresholdXp <= xpBefore }) to RankLevel.of(progress.step)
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
