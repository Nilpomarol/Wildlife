package com.wildlife.feasibility.ui.screens.observations

import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.RegionGuide
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ObservationsProjectionTest {
    private val content = GameContent(
        guides = listOf(
            RegionGuide("med", mapOf(42L to EncounterRarity.COMMON), emptySet(), emptySet()),
        ),
        placeRegions = mapOf(1L to "med", 2L to "andes"),
        renamedTaxa = mapOf(77L to 42L),
    )

    @Test
    fun `every sighting says where it counts or why it does not`() {
        val state = project(
            testObservation(1, 42, 1),
            testObservation(2, 42, 2),
            testObservation(3, 42, 1).copy(captive = true),
            testObservation(4),
            testObservation(5, 42, 500),
        )

        assertEquals(
            listOf(
                "Region · Mediterranean Europe" to true,
                "Andes · No guide yet" to false,
                "Not counted · Captive or cultivated" to false,
                "No region · Location not public" to false,
                "No region · Open sea or unlisted" to false,
            ),
            state.publicObservations.map {
                it.regionalContext!!.label to it.regionalContext!!.countsTowardRegion
            },
        )
    }

    @Test
    fun `an undated and unidentified sighting is still listed`() {
        val shown = project(
            testObservation(1, null).copy(observedOn = null, scientificName = null),
        ).publicObservations.single()

        assertEquals("Unidentified", shown.label)
        assertNull(shown.observedAtMs)
    }

    private fun project(vararg observations: Observation) =
        ObservationsProjection.build(
            observations.toList(), content,
            mapOf("med" to "Mediterranean Europe", "andes" to "Andes"),
            account = null,
        )
}
