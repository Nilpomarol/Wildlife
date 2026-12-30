package com.wildlife.feasibility.game

import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.GeneratedProgressionConfig
import com.wildlife.feasibility.ProgressionLevel
import com.wildlife.feasibility.data.Observation
import java.time.LocalDate
import java.time.temporal.IsoFields

enum class RewardType {
    OBSERVATION,
    NEW_SPECIES,
    RESEARCH_GRADE,
    REGIONAL_DISCOVERY,
    REGIONAL_RARITY,
    REGIONAL_ICON,
    ESSENTIALS_COMPLETE,
    ICONS_COMPLETE,
}

/** XP earned by one observation. [regionKey] is set for regional rewards only. */
data class Reward(
    val type: RewardType,
    val xp: Int,
    val observationId: Long,
    val regionKey: String? = null,
)

/** What has been found of one regional guide. */
data class RegionProgress(val guide: RegionGuide, val found: Set<Long>) {
    val essentialsFound: Int get() = guide.essentials.count(found::contains)
    val iconsFound: Int get() = guide.icons.count(found::contains)
}

/**
 * One of the three levels of a rank. The code calls it a step, because a [ProgressionLevel] is the rank.
 *
 * @param step from 1.
 */
data class RankStep(val level: ProgressionLevel, val step: Int, val thresholdXp: Int)

/** Every rank in its steps, at equal parts of its XP. The last rank leads nowhere, so it has only one. */
fun List<ProgressionLevel>.steps(): List<RankStep> = flatMapIndexed { i, level ->
    val span = getOrNull(i + 1)?.let { it.thresholdXp - level.thresholdXp }
        ?: return@flatMapIndexed listOf(RankStep(level, 1, level.thresholdXp))
    List(RANK_STEPS) { RankStep(level, it + 1, level.thresholdXp + span * it / RANK_STEPS) }
}

const val RANK_STEPS = 3

data class Progress(
    val xp: Int,
    val step: RankStep,
    /** The next one, of this rank or of the one after it. Null at the end. */
    val nextStep: RankStep?,
    val speciesCount: Int,
    val regions: List<RegionProgress>,
    /** Oldest upload first. Adds up to [xp]. */
    val rewards: List<Reward>,
) {
    /** The rank. */
    val level: ProgressionLevel get() = step.level
    val xpToNextStep: Int? get() = nextStep?.let { it.thresholdXp - xp }
    val stepFraction: Float
        get() = nextStep?.let {
            (xp - step.thresholdXp).toFloat() / (it.thresholdXp - step.thresholdXp)
        } ?: 1f
}

/** XP values and level thresholds, by default the ones in `catalogues/progression.yaml`. */
data class GameRules(
    /** For the first, second... sighting of one species in the same week, then nothing. */
    val observation: List<Int> = GeneratedProgressionConfig.repeatObservationXp,
    val newSpecies: Int = GeneratedProgressionConfig.firstSpeciesXp,
    val researchGrade: Int = GeneratedProgressionConfig.researchGradeXp,
    val regionalDiscovery: Int = GeneratedProgressionConfig.regionalDiscoveryXp,
    val regionalRarity: Map<EncounterRarity, Int> = GeneratedProgressionConfig.rarityXp,
    val regionalIcon: Int = GeneratedProgressionConfig.regionalIconDiscoveryXp,
    val essentialsComplete: Int = GeneratedProgressionConfig.regionalEssentialsXp,
    val iconsComplete: Int = GeneratedProgressionConfig.regionalIconsXp,
    val levels: List<ProgressionLevel> = GeneratedProgressionConfig.levels,
)

/**
 * Works out the whole game state from the user's observations. Nothing is remembered between
 * calls, so corrected identifications and deleted observations are always reflected.
 *
 * Captive and cultivated organisms do not count towards anything.
 */
fun calculateProgress(
    observations: List<Observation>,
    content: GameContent,
    rules: GameRules = GameRules(),
): Progress {
    val rewards = mutableListOf<Reward>()
    val species = mutableSetOf<Long>()
    val sightingsPerWeek = mutableMapOf<Pair<Long, String?>, Int>()
    val foundByRegion = content.guides.associate { it.regionKey to mutableSetOf<Long>() }
    val guides = content.guides.associateBy(RegionGuide::regionKey)

    // Upload order, so that adding an old photo never takes a reward from a newer one.
    for (observation in observations.filterNot(Observation::captive).sortedBy(Observation::id)) {
        fun reward(type: RewardType, xp: Int, regionKey: String? = null) {
            if (xp > 0) rewards += Reward(type, xp, observation.id, regionKey)
        }

        val speciesId = observation.speciesId
        val earlierThisWeek = if (speciesId == null) {
            0
        } else {
            val week = speciesId to observation.week()
            sightingsPerWeek.getOrDefault(week, 0).also { sightingsPerWeek[week] = it + 1 }
        }
        reward(RewardType.OBSERVATION, rules.observation.getOrElse(earlierThisWeek) { 0 })
        if (speciesId != null && species.add(speciesId)) {
            reward(RewardType.NEW_SPECIES, rules.newSpecies)
        }
        if (observation.qualityGrade == "research") {
            reward(RewardType.RESEARCH_GRADE, rules.researchGrade)
        }

        val guide = guides[content.regionOf(observation)] ?: continue
        val taxon = content.guideTaxon(guide, observation) ?: continue
        val found = foundByRegion.getValue(guide.regionKey)
        if (!found.add(taxon)) continue
        reward(RewardType.REGIONAL_DISCOVERY, rules.regionalDiscovery, guide.regionKey)
        val rarityXp = rules.regionalRarity[guide.rarity.getValue(taxon)] ?: 0
        reward(RewardType.REGIONAL_RARITY, rarityXp, guide.regionKey)
        if (taxon in guide.icons) {
            reward(RewardType.REGIONAL_ICON, rules.regionalIcon, guide.regionKey)
            if (found.containsAll(guide.icons)) {
                reward(RewardType.ICONS_COMPLETE, rules.iconsComplete, guide.regionKey)
            }
        }
        if (taxon in guide.essentials && found.containsAll(guide.essentials)) {
            reward(RewardType.ESSENTIALS_COMPLETE, rules.essentialsComplete, guide.regionKey)
        }
    }

    val xp = rewards.sumOf(Reward::xp)
    val steps = rules.levels.steps()
    val step = steps.indexOfLast { xp >= it.thresholdXp }
    return Progress(
        xp = xp,
        step = steps[step],
        nextStep = steps.getOrNull(step + 1),
        speciesCount = species.size,
        regions = content.guides.map { RegionProgress(it, foundByRegion.getValue(it.regionKey)) },
        rewards = rewards,
    )
}

/** Week it was seen, such as `2026-W18`. Undated sightings share one "week". */
private fun Observation.week(): String? = observedOn
    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    ?.let { "${it.get(IsoFields.WEEK_BASED_YEAR)}-W${it.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}" }
