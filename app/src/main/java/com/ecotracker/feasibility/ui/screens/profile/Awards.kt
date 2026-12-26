package com.wildlife.feasibility.ui.screens.profile

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.Reward
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.screens.collection.Album
import com.wildlife.feasibility.ui.screens.records.RecordPlace
import com.wildlife.feasibility.ui.screens.records.Sighting

/** How far the user is with one award, and where or with what they got the furthest. */
@Immutable
data class AwardProgress(
    val award: Award,
    val done: Int,
    val total: Int,
    /** Only for the two pages that each region has. */
    val regionKey: String? = null,
    val series: CatalogueText? = null,
    val place: RecordPlace? = null,
    val species: Sighting? = null,
) {
    val earned: Boolean get() = done >= total
}

/** The rules of `docs/ui_architecture.md` §6.6. The earned ones first, then the closest. */
internal fun awards(albums: List<Album>, sightings: List<Sighting>, places: List<RecordPlace>): List<AwardProgress> =
    buildList {
        for (album in albums.filter { it.found > 0 }.ifEmpty { albums.take(1) }) {
            add(AwardProgress(Award.Essentials, album.essentials.count { it.found }, album.essentials.size, album.regionKey))
            add(AwardProgress(Award.Icons, album.icons.count { it.found }, album.icons.size, album.regionKey))
        }

        val series = albums.flatMap(Album::series).filter { it.total >= SERIES_SPECIES && it.found > 0 }.maxByOrNull { it.found }
        add(AwardProgress(Award.TenOfASeries, minOf(series?.found ?: 0, SERIES_SPECIES), SERIES_SPECIES, series = series?.series?.name))

        // Without a name, a "place" is the whole region.
        val place = places.filter { it.name != null }.maxByOrNull { it.seasons }
        add(AwardProgress(Award.FourSeasons, place?.seasons ?: 0, 4, place = place))

        val cards = sightings.filter { it.card != null }
        add(AwardProgress(Award.AllFiveGroups, cards.map(Sighting::group).filter(String::isNotEmpty).distinct().size, 5))

        val friends = cards.filter { it.day != null }.groupBy { it.card!!.taxonId }.values.maxByOrNull { it.years }
        add(AwardProgress(Award.OldFriends, minOf(friends?.years ?: 0, FRIEND_YEARS), FRIEND_YEARS, species = friends?.first()))
    }.sortedByDescending { it.done.toFloat() / it.total }

/** Winter is December to February, and so on. */
private val RecordPlace.seasons: Int
    get() = months.withIndex().filter { it.value > 0 }.distinctBy { (it.index + 1) % 12 / 3 }.size

private val List<Sighting>.years: Int get() = distinctBy { it.day!!.year }.size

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
        RewardType.REGIONAL_ICON -> R.string.xp_icons
        RewardType.ESSENTIALS_COMPLETE -> R.string.xp_essentials_pages
        RewardType.ICONS_COMPLETE -> R.string.xp_icons_pages
    }

private const val SERIES_SPECIES = 10
private const val FRIEND_YEARS = 3
