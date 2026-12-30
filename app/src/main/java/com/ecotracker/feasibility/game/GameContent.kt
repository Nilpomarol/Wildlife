package com.wildlife.feasibility.game

import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.data.Observation

/** The species of one regional guide and its two checklists, as iNaturalist taxon IDs. */
data class RegionGuide(
    val regionKey: String,
    val rarity: Map<Long, EncounterRarity>,
    val essentials: Set<Long>,
    val icons: Set<Long>,
)

/** Everything about the bundled guides that affects progress. */
data class GameContent(
    val guides: List<RegionGuide>,
    /** iNaturalist country place ID to region key, for all 24 regions. */
    val placeRegions: Map<Long, String>,
    /** Any other iNaturalist ID of a guide species, older or newer, to the ID its guide uses. */
    val renamedTaxa: Map<Long, Long>,
) {
    /**
     * The region where something was seen, or null at sea or when the location is private.
     *
     * Uses the country iNaturalist publishes, which stays available when the exact position of
     * a threatened species is hidden.
     */
    fun regionOf(observation: Observation): String? =
        observation.placeIds.firstNotNullOfOrNull(placeRegions::get)

    /** The guide of the region where something was seen, if that region has one. */
    fun guideOf(observation: Observation): RegionGuide? =
        regionOf(observation)?.let { region -> guides.firstOrNull { it.regionKey == region } }

    /** The species an observation adds to the collection, or its broader group until identified. */
    fun collectionTaxon(observation: Observation): Long? =
        (observation.speciesId ?: observation.taxonId)?.let { renamedTaxa[it] ?: it }

    /** Whether an observation belongs on the page of [taxonId]. */
    fun isOf(observation: Observation, taxonId: Long): Boolean =
        listOfNotNull(observation.taxonId, observation.speciesId)
            .any { it == taxonId || renamedTaxa[it] == taxonId }

    /** The entry in [guide] that this observation fills, if any. */
    fun guideTaxon(guide: RegionGuide, observation: Observation): Long? =
        // The exact taxon comes first because a guide may list a subspecies.
        sequenceOf(observation.taxonId, observation.speciesId)
            .filterNotNull()
            .map { renamedTaxa[it] ?: it }
            .firstOrNull(guide.rarity::containsKey)
}
