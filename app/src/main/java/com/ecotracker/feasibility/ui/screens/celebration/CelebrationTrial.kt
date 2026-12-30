package com.wildlife.feasibility.ui.screens.celebration

import androidx.annotation.StringRes
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.GeneratedProgressionConfig
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.data.News
import com.wildlife.feasibility.data.NewsType
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.game.Reward
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.game.nextCelebration
import com.wildlife.feasibility.ui.album.AWARD_STARS
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.screens.profile.AwardProgress
import com.wildlife.feasibility.ui.screens.profile.steps
import com.wildlife.feasibility.ui.screens.records.Goal
import com.wildlife.feasibility.ui.screens.records.Records
import java.time.LocalDate

/** Every form of a celebration, to see it without waiting for it to happen. Only in debug builds. */
enum class CelebrationTrial(@StringRes val title: Int) {
    NEW(R.string.trial_new),
    ICON(R.string.trial_icon),
    LESS_SEEN(R.string.trial_less_seen),
    LIST_COMPLETE(R.string.trial_list_complete),
    OUTSIDE(R.string.trial_outside),
    NO_PHOTO(R.string.trial_no_photo),
    SEVERAL(R.string.trial_several),
    MANY(R.string.trial_many),
    AWARD(R.string.trial_award),
    AWARD_COMPLETE(R.string.trial_award_complete),
    REGION_STAR(R.string.trial_region_star),
    REGION_COMPLETE(R.string.trial_region_complete),
    RANK(R.string.trial_rank),
    REACHED(R.string.trial_reached),
    PAST(R.string.trial_past),
    ANOTHER(R.string.trial_another),
    CONFIRMED(R.string.trial_confirmed),
    UNIDENTIFIED(R.string.trial_unidentified),
    CAPTIVE(R.string.trial_captive),
    UPDATES(R.string.trial_updates),
}

/**
 * The celebration of the newest sighting of that kind, as it was the day it was uploaded. When there is none, the
 * sightings that are missing are invented, without a photo. Nothing is stored.
 */
internal fun celebrationTrial(trial: CelebrationTrial, snapshot: Snapshot, records: (Snapshot) -> Records): List<CelebrationUi>? {
    val content = snapshot.content
    val guide = calculateProgress(snapshot.observations, content).regions.maxBy { it.found.size }.guide
    val place = content.placeRegions.entries.first { it.value == guide.regionKey }.key
    val placeOutside = content.placeRegions.entries.first { (_, region) -> content.guides.none { it.regionKey == region } }.key
    var lastId = snapshot.observations.maxOfOrNull(Observation::id) ?: 0
    fun invent(taxonId: Long?, placeId: Long = place): Observation {
        val id = ++lastId
        return Observation(
            id = id, uuid = "trial-$id", observedOn = LocalDate.now().toString(), observedAtMs = null, createdAtMs = null,
            updatedAtMs = 0, qualityGrade = "needs_id", captive = false, latitude = null, longitude = null, obscured = false,
            placeIds = listOf(placeId), taxonId = taxonId, speciesId = taxonId, taxonRank = "species".takeIf { taxonId != null },
            scientificName = if (taxonId == null) "Anatidae" else "Species $taxonId", commonName = null, iconicTaxon = "Aves",
            photoUrl = null, photoLicence = null, photoAttribution = null,
        )
    }

    val ordinary = guide.rarity.keys - guide.essentials - guide.icons
    val own = snapshot.observations.ifEmpty { ordinary.take(SEEDS).map { invent(it) } }.sortedBy(Observation::id)
    val progress = calculateProgress(own, content)
    val found = progress.regions.first { it.guide.regionKey == guide.regionKey }.found
    val missing = (ordinary - found).toList()
    val lessSeen = missing.filter { guide.rarity[it] == EncounterRarity.RARE || guide.rarity[it] == EncounterRarity.VERY_RARE }
    val rewards = progress.rewards.groupBy(Reward::observationId)
    fun Observation.has(vararg types: RewardType) = rewards[id].orEmpty().any { it.type in types }
    val completes = arrayOf(RewardType.ESSENTIALS_COMPLETE, RewardType.ICONS_COMPLETE)
    fun Observation.isPlainlyNew() = photoUrl != null && has(RewardType.REGIONAL_DISCOVERY) &&
        has(RewardType.NEW_SPECIES) && !has(RewardType.REGIONAL_ICON, RewardType.REGIONAL_RARITY, *completes)

    fun show(all: List<Observation>, news: List<News>, historySeen: Boolean = true): List<CelebrationUi>? {
        val account = (snapshot.account ?: Account(0, "")).copy(lastFullSyncAtMs = 1, historySeen = historySeen)
        val newestFirst = all.sortedWith(compareByDescending(Observation::observedOn).thenByDescending(Observation::id))
        val celebration = nextCelebration(account, newestFirst, news) { content } ?: return null
        return celebrationUi(
            celebration, records(snapshot.copy(account = account, observations = newestFirst, progress = celebration.progress)),
        )
    }
    fun invented(sightings: List<Observation>, news: List<Observation> = sightings.takeLast(1)) =
        show(own + sightings, news.map { News(it.id, NewsType.PUBLIC) })
    fun newest(type: NewsType = NewsType.PUBLIC, matches: (Observation) -> Boolean) =
        own.lastOrNull(matches)?.let { last -> show(own.filter { it.id <= last.id }, listOf(News(last.id, type))) }

    fun plainlyNew() = newest { it.isPlainlyNew() } ?: invented(listOf(invent((missing - lessSeen.toSet()).first())))

    return when (trial) {
        CelebrationTrial.NEW -> plainlyNew()
        CelebrationTrial.ICON -> newest { it.has(RewardType.REGIONAL_ICON) && it.has(RewardType.NEW_SPECIES) && !it.has(*completes) }
            ?: invented(listOf(invent((guide.icons - found).first())))
        CelebrationTrial.LESS_SEEN ->
            newest { it.has(RewardType.REGIONAL_RARITY) && it.has(RewardType.NEW_SPECIES) && !it.has(RewardType.REGIONAL_ICON) }
                ?: invented(listOf(invent(lessSeen.first())))
        CelebrationTrial.LIST_COMPLETE -> newest { it.has(*completes) && it.has(RewardType.NEW_SPECIES) }
            ?: invented((guide.essentials - found).map { invent(it) })
        CelebrationTrial.OUTSIDE -> newest { it.has(RewardType.NEW_SPECIES) && !it.has(RewardType.REGIONAL_DISCOVERY) }
            ?: invented(listOf(invent(missing.first(), placeOutside)))
        CelebrationTrial.NO_PHOTO -> invented(listOf(invent(missing.first())))
        CelebrationTrial.SEVERAL, CelebrationTrial.MANY -> {
            // Icons and Essentials too: one of each, or more than the ones that have their own pages.
            val each = if (trial == CelebrationTrial.MANY) 4 else 1
            val new = own.filter { it.photoUrl != null && it.has(RewardType.NEW_SPECIES) && it.has(RewardType.REGIONAL_DISCOVERY) }
            val special = listOf(guide.icons, guide.essentials).flatMap { list ->
                val seen = new.filter { it.speciesId in list }.takeLast(each)
                seen + (list - found).take(each - seen.size).map { invent(it) }
            }
            val rest = new.filter { o -> content.guides.none { o.speciesId in it.icons || o.speciesId in it.essentials } }.takeLast(5)
                .takeIf { it.size == 5 } ?: missing.take(5).map { invent(it) }
            val others = own.filter { !it.has(RewardType.NEW_SPECIES) }.takeLast(2)
            invented((special + rest).filter { it !in own }, special + rest + others)
        }
        CelebrationTrial.RANK -> {
            // The last sighting that reached a level.
            var xp = 0
            val levels = GeneratedProgressionConfig.levels.drop(1)
            val reached = progress.rewards.filter { reward ->
                val before = xp
                xp += reward.xp
                levels.any { it.thresholdXp in before + 1..xp }
            }.lastOrNull()
            if (reached == null) listOf(CelebrationUi.NewRank(RankLevel(Rank.Tourist, Rank.Tourist.levels), RankLevel(Rank.Explorer), progress))
            else newest { it.id == reached.observationId }
        }
        CelebrationTrial.AWARD -> listOf(CelebrationUi.NewAward(AwardProgress(Award.Snakes, Award.Snakes.steps(1)), from = 0))
        CelebrationTrial.AWARD_COMPLETE ->
            listOf(CelebrationUi.NewAward(AwardProgress(Award.BirdsOfPrey, Award.BirdsOfPrey.steps(Award.BirdsOfPrey.levels.last())), from = 2))
        CelebrationTrial.REGION_STAR, CelebrationTrial.REGION_COMPLETE -> {
            val stars = if (trial == CelebrationTrial.REGION_COMPLETE) AWARD_STARS else 1
            val region = records(snapshot).awards.firstOrNull { it.regionKey == guide.regionKey } ?: return null
            val steps = region.steps.mapIndexed { i, step -> step.copy(done = if (i < stars) step.total else step.total / 2) }
            listOf(CelebrationUi.NewAward(region.copy(steps = steps), from = stars - 1))
        }
        CelebrationTrial.REACHED -> plainlyNew()?.filterIsInstance<CelebrationUi.NewSpecies>()?.firstOrNull()?.let { step ->
            listOf(
                step.copy(goal = Goal(guide.regionKey, null, null, emptyList()), level = RankLevel(Rank.Explorer, 2)),
                CelebrationUi.NewAward(AwardProgress(Award.AllYear, Award.AllYear.steps(8)), from = 1),
            )
        }
        CelebrationTrial.PAST -> show(own, emptyList(), historySeen = false)
        CelebrationTrial.ANOTHER -> newest { !it.captive && it.speciesId != null && !it.has(RewardType.NEW_SPECIES) }
            ?: invented(List(2) { invent(missing.first()) })
        CelebrationTrial.CONFIRMED -> newest(NewsType.RESEARCH_GRADE) { it.qualityGrade == "research" }
            ?: invent(missing.first()).copy(qualityGrade = "research").let { show(own + it, listOf(News(it.id, NewsType.RESEARCH_GRADE))) }
        CelebrationTrial.UNIDENTIFIED -> newest { !it.captive && it.speciesId == null } ?: invented(listOf(invent(null)))
        CelebrationTrial.CAPTIVE -> newest { it.captive } ?: invented(listOf(invent(missing.first()).copy(captive = true)))
        CelebrationTrial.UPDATES -> {
            val repeated = own.filter { !it.has(RewardType.NEW_SPECIES) }.takeLast(3).map { News(it.id, NewsType.PUBLIC) }
            val confirmed = own.filter { o -> o.qualityGrade == "research" && repeated.none { it.observationId == o.id } }
                .takeLast(3).map { News(it.id, NewsType.RESEARCH_GRADE) }
            if (repeated.size + confirmed.size > 1) show(own, repeated + confirmed)
            else List(3) { invent(null) }.let { invented(it, it) }
        }
    }
}

/** Species to begin with when there is no account. */
private const val SEEDS = 12
