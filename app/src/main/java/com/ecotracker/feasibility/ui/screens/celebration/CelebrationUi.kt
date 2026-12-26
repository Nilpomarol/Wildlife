package com.wildlife.feasibility.ui.screens.celebration

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.CelebratedSighting
import com.wildlife.feasibility.game.Celebration
import com.wildlife.feasibility.game.Reward
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.screens.profile.source
import com.wildlife.feasibility.ui.screens.profile.xpSources
import com.wildlife.feasibility.ui.screens.records.RecordOuting
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.Sighting
import com.wildlife.feasibility.ui.screens.records.bestFirst

/** What a [Celebration] shows, in the form that `docs/style.md` §10.10 gives to it. */
@Immutable
sealed interface CelebrationUi {
    /** A full orange page. */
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
        /** Species found in each region with an album, the most first. */
        val regions: List<Pair<String, Int>>,
        val rank: Rank,
        val xp: Int,
    ) : Page

    /** The first sighting of a species, and nothing else. */
    data class NewSpecies(
        val sighting: Sighting,
        /** Where its album has it. Null for a species outside the catalogue. */
        val seriesKey: String?,
        val xp: List<Pair<Int, Int>>,
        val change: AlbumChange?,
        /** In the whole collection, for a sighting that changes no album. */
        val speciesFound: Int,
    ) : Page

    /** Several things at once, with at least one new species. */
    data class Several(
        val newSpecies: Int,
        /** Up to three of the new species. */
        val cards: List<Sighting>,
        /** The rest: a plural text and its number. */
        val others: List<Pair<Int, Int>>,
        /** Null when they are not all from the same one. */
        val outing: RecordOuting?,
        val xp: List<Pair<Int, Int>>,
        val totalXp: Int,
        val change: AlbumChange?,
        val speciesFound: Int,
    ) : Page

    /** One thing that brings no new species. */
    data class Update(
        val news: SightingNews,
        val xp: List<Pair<Int, Int>>,
        /** How many times the species was found. */
        val times: Int,
    ) : Sheet

    data class Updates(val news: List<SightingNews>, val totalXp: Int) : Sheet
}

/** @param isNew true when it has just become public, false when the community confirmed it. */
@Immutable
data class SightingNews(val sighting: Sighting, val isNew: Boolean, val xp: Int)

/** What the celebrated sightings did to one album. */
@Immutable
data class AlbumChange(
    val regionKey: String,
    val found: Int,
    /** The landscape has gained at least one layer. */
    val newLayer: Boolean,
    /** The page that is now complete. */
    val completed: CompletedPage? = null,
)

@Immutable
data class CompletedPage(val icons: Boolean, val cards: List<SpeciesCardModel>)

/** Null while [records] do not have yet the sightings to celebrate. */
internal fun celebrationUi(celebration: Celebration, records: Records): CelebrationUi? = when (celebration) {
    is Celebration.History -> past(celebration, records).takeIf { records.sightings.size == celebration.observationCount }
    is Celebration.Sightings -> {
        val byId = records.sightings.associateBy { it.observation.id }
        val news = celebration.sightings.mapNotNull { own ->
            byId[own.observation.id]?.takeIf { it.observation == own.observation }?.let { it to own }
        }
        if (news.size < celebration.sightings.size) null else sightings(celebration, news, records)
    }
}

private fun past(celebration: Celebration.History, records: Records) = CelebrationUi.Past(
    sightings = celebration.observationCount,
    species = records.speciesCount,
    countries = records.countries,
    since = records.sightings.mapNotNull { it.day?.year }.minOrNull(),
    photos = records.sightings.filter { it.photoUrl != null }.bestFirst().mapNotNull(Sighting::card)
        .distinctBy(SpeciesCardModel::taxonId).take(PAST_PHOTOS),
    regions = records.foundIn.toList().filter { it.second > 0 }.sortedByDescending { it.second },
    rank = Rank.of(celebration.progress.level.key),
    xp = celebration.progress.xp,
)

private fun sightings(
    celebration: Celebration.Sightings, news: List<Pair<Sighting, CelebratedSighting>>, records: Records,
): CelebrationUi {
    val rewards = celebration.sightings.flatMap(CelebratedSighting::rewards)
    val new = news.filter { (_, own) -> own.rewards.any { it.type == RewardType.NEW_SPECIES } }.map { it.first }
    val (only, own) = news.first()
    return when {
        news.size == 1 && new.isNotEmpty() -> CelebrationUi.NewSpecies(
            sighting = only,
            seriesKey = records.albums.firstOrNull { it.regionKey == only.regionKey }
                ?.entries?.firstOrNull { it.taxonId == only.card?.taxonId }?.seriesKey,
            xp = xpSources(rewards) { it.reason },
            change = albumChange(rewards, records),
            speciesFound = records.speciesCount,
        )
        new.isNotEmpty() -> CelebrationUi.Several(
            newSpecies = new.size,
            cards = new.bestFirst().take(NEW_CARDS),
            others = others(news, new),
            outing = records.outing(only.uuid)?.takeIf { outing -> news.all { it.first.uuid in outing } },
            xp = xpSources(rewards) { if (it == RewardType.REGIONAL_RARITY) R.string.xp_less_seen else it.source },
            totalXp = celebration.xp,
            change = albumChange(rewards, records),
            speciesFound = records.speciesCount,
        )
        news.size == 1 -> CelebrationUi.Update(
            SightingNews(only, own.isNew, own.xp), xpSources(rewards) { it.reason }, records.sameSpecies(only).size,
        )
        else -> CelebrationUi.Updates(news.map { (sighting, own) -> SightingNews(sighting, own.isNew, own.xp) }, celebration.xp)
    }
}

/** What the three cards leave out. */
private fun others(news: List<Pair<Sighting, CelebratedSighting>>, new: List<Sighting>): List<Pair<Int, Int>> {
    val rest = news.filter { it.first !in new }.groupingBy { (sighting, own) ->
        when {
            !own.isNew -> R.plurals.celebration_more_confirmed
            sighting.observation.captive -> R.plurals.celebration_more_captive
            sighting.observation.speciesId == null -> R.plurals.celebration_more_unidentified
            else -> R.plurals.celebration_more_sightings
        }
    }.eachCount()
    return (listOf(R.plurals.celebration_more_species to new.size - NEW_CARDS) + rest.toList()).filter { it.second > 0 }
}

/** In the album that changed the most. A completed page is more than any number of species. */
private fun albumChange(rewards: List<Reward>, records: Records): AlbumChange? {
    val byRegion = rewards.filter { it.regionKey != null }.groupBy { it.regionKey!! }
    fun List<Reward>.has(type: RewardType) = any { it.type == type }
    val (regionKey, own) = byRegion.maxWithOrNull(
        compareBy(
            { it.value.has(RewardType.ESSENTIALS_COMPLETE) || it.value.has(RewardType.ICONS_COMPLETE) },
            { it.value.size },
        ),
    ) ?: return null
    val album = records.albums.firstOrNull { it.regionKey == regionKey } ?: return null
    val before = album.found - own.count { it.type == RewardType.REGIONAL_DISCOVERY }
    return AlbumChange(
        regionKey, album.found,
        newLayer = posterLayers(album.found) > posterLayers(before),
        completed = when {
            own.has(RewardType.ESSENTIALS_COMPLETE) -> CompletedPage(icons = false, album.essentials.map { it.card })
            own.has(RewardType.ICONS_COMPLETE) -> CompletedPage(icons = true, album.icons.map { it.card })
            else -> null
        },
    )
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
        RewardType.ESSENTIALS_COMPLETE -> R.string.xp_one_essentials_page
        RewardType.ICONS_COMPLETE -> R.string.xp_one_icons_page
    }

private const val NEW_CARDS = 3
private const val PAST_PHOTOS = 8
