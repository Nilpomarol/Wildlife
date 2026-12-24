package com.wildlife.feasibility.ui.screens.observations

import com.wildlife.feasibility.ObservationRegion
import com.wildlife.feasibility.ObservationRegionAssignment
import com.wildlife.feasibility.SyncedObservation
import org.junit.Assert.assertEquals
import org.junit.Test

class ObservationsProjectionTest {
    @Test
    fun `filters public history to the requested species`() {
        val state = project(
            observations = listOf(observation("robin", 42), observation("fox", 99)),
            taxonFilter = 42,
        )

        assertEquals(listOf("robin"), state.publicObservations.map { it.uuid })
    }

    @Test
    fun `unfiltered history retains public observations`() {
        val state = project(observations = listOf(observation("robin", 42)))

        assertEquals("robin", state.publicObservations.single().uuid)
        assertEquals("research", state.publicObservations.single().qualityGrade)
    }

    @Test
    fun `shows a truthful regional assignment rather than inferring progress`() {
        val state = project(
            observations = listOf(observation("robin", 42)),
            regions = mapOf(
                "robin" to ObservationRegion(
                    "robin", "mediterranean_europe", "regional-boundaries-v1",
                    ObservationRegionAssignment.LAND_POLYGON,
                ),
            ),
        )

        assertEquals("Region · Mediterranean Europe", state.publicObservations.single().regionalContext?.label)
        assertEquals(true, state.publicObservations.single().regionalContext?.countsTowardRegion)
    }

    private fun project(
        observations: List<SyncedObservation> = emptyList(),
        taxonFilter: Long? = null,
        regions: Map<String, ObservationRegion> = emptyMap(),
    ) = ObservationsProjection.build(
        observations = observations,
        account = null,
        syncing = false,
        message = null,
        taxonFilter = taxonFilter,
        regionsByObservationUuid = regions,
    )

    private fun observation(uuid: String, taxonId: Long) = SyncedObservation(
        id = taxonId, uuid = uuid, taxonId = taxonId, taxonRank = "species",
        collectionTaxonId = taxonId, collectionTaxonRank = "species", label = "Test species",
        observedAtMs = 100, latitude = null, longitude = null, obscured = false,
        createdAtMs = 101, qualityGrade = "research", photoUrl = null, confirmed = true,
    )
}
