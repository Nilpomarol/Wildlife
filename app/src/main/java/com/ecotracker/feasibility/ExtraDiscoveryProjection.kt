package com.wildlife.feasibility

import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.game.GameContent

/** A region where a species was seen although that version of its guide does not list it. */
data class ExtraDiscoveryContext(
    val regionKey: String,
    val regionName: String,
    val catalogueVersion: String,
)

object ExtraDiscoveryProjection {
    /**
     * The species found outside the guides, with the regions they are extra in. A species can be
     * extra in one region and part of the guide of another. Sightings in a region without a guide,
     * or without a public region, make no such claim.
     */
    fun contextsByTaxon(
        observations: List<Observation>,
        content: GameContent,
        guides: List<InstalledRegionalCatalogue>,
    ): Map<Long, List<ExtraDiscoveryContext>> {
        val contexts = guides.associate {
            it.regionKey to ExtraDiscoveryContext(it.regionKey, it.displayName, it.version)
        }
        return observations
            .filter { !it.captive && it.speciesId != null }
            .mapNotNull { observation ->
                val guide = content.guideOf(observation) ?: return@mapNotNull null
                if (content.guideTaxon(guide, observation) != null) return@mapNotNull null
                content.collectionTaxon(observation)!! to contexts.getValue(guide.regionKey)
            }
            .groupBy({ it.first }, { it.second })
            .mapValues { (_, regions) -> regions.distinct().sortedBy(ExtraDiscoveryContext::regionName) }
    }
}
