package com.wildlife.feasibility

import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.RegionGuide
import org.junit.Assert.assertEquals
import org.junit.Test

class ExtraDiscoveryProjectionTest {
    private val content = GameContent(
        guides = listOf(
            RegionGuide("med", mapOf(7L to EncounterRarity.COMMON), emptySet(), emptySet()),
            RegionGuide("africa", mapOf(42L to EncounterRarity.COMMON), emptySet(), emptySet()),
        ),
        placeRegions = mapOf(1L to "med", 2L to "africa", 3L to "andes"),
        renamedTaxa = mapOf(70L to 7L),
    )
    private val guides = listOf(
        InstalledRegionalCatalogue("med", "Mediterranean Europe", "2026.1"),
        InstalledRegionalCatalogue("africa", "East Africa", "2026.2"),
    )

    @Test
    fun `a species can be extra in one region and in the guide of another`() {
        val result = ExtraDiscoveryProjection.contextsByTaxon(
            listOf(testObservation(1, 42, 1), testObservation(2, 42, 1), testObservation(3, 42, 2)),
            content, guides,
        )

        assertEquals(
            mapOf(42L to listOf(ExtraDiscoveryContext("med", "Mediterranean Europe", "2026.1"))),
            result,
        )
    }

    @Test
    fun `only wild identified species in a region with a guide can be extra`() {
        val result = ExtraDiscoveryProjection.contextsByTaxon(
            listOf(
                testObservation(1, 7, 1),
                testObservation(2, 70, 1),
                testObservation(3, 42, 1).copy(captive = true),
                testObservation(4, null, 1).copy(taxonId = 99, taxonRank = "genus"),
                testObservation(5, 42, 3),
                testObservation(6, 42),
            ),
            content, guides,
        )

        assertEquals(emptyMap<Long, List<ExtraDiscoveryContext>>(), result)
    }
}
