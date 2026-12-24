package com.wildlife.feasibility.ui.screens.map

import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.RegionGuide
import com.wildlife.feasibility.game.RegionProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalObservationMapProjectionTest {
    @Test
    fun `nearby observations are aggregated into a coarse privacy cell`() {
        val map = PersonalObservationMapProjection.build(
            listOf(
                observation("one", 41.381, 2.171, "needs_id", obscured = false),
                observation("two", 41.389, 2.179, "research", obscured = true),
            ),
        )

        assertEquals(1, map.cells.size)
        assertEquals(2, map.cells.single().observationCount)
        assertEquals(1, map.cells.single().researchGradeCount)
        assertEquals(1, map.cells.single().obscuredCount)
        assertEquals(2, map.mappedObservationCount)
    }

    @Test
    fun `missing and invalid coordinates remain visible in the map summary`() {
        val map = PersonalObservationMapProjection.build(
            listOf(
                observation("mapped", 41.38, 2.17, "needs_id"),
                observation("missing", null, null, "needs_id"),
                observation("invalid", 120.0, 2.0, "needs_id"),
            ),
        )

        assertEquals(1, map.mappedObservationCount)
        assertEquals(2, map.unavailableLocationCount)
    }

    @Test
    fun `user hidden observations are excluded without becoming unavailable`() {
        val map = PersonalObservationMapProjection.build(
            observations = listOf(
                observation("visible", 41.38, 2.17, "needs_id"),
                observation("hidden", null, null, "research"),
            ),
            hiddenObservationUuids = setOf("hidden"),
        )

        assertEquals(1, map.mappedObservationCount)
        assertEquals(1, map.hiddenObservationCount)
        assertEquals(0, map.unavailableLocationCount)
        assertEquals(false, map.observations.first { it.uuid == "hidden" }.mapVisible)
    }

    @Test
    fun `a single cell receives a non zero viewport`() {
        val map = PersonalObservationMapProjection.build(
            listOf(observation("one", 41.38, 2.17, "research")),
        )

        assertTrue(map.maxLatitude > map.minLatitude)
        assertTrue(map.maxLongitude > map.minLongitude)
    }

    @Test
    fun `an unnamed sighting is presented as unidentified`() {
        val map = PersonalObservationMapProjection.build(
            listOf(observation("one", 41.38, 2.17, "needs_id").copy(scientificName = null)),
        )

        assertEquals("Unidentified observation", map.cells.single().latestLabel)
    }

    @Test
    fun `a region shows its completion and finished checklists`() {
        val guide = RegionGuide(
            "med", (1L..4L).associateWith { EncounterRarity.COMMON },
            essentials = setOf(1), icons = setOf(1, 2),
        )
        val progress = RegionProgress(guide, found = setOf(1)).toMapProgress("Mediterranean")

        assertEquals(0.25f, progress.completionFraction)
        assertTrue(progress.essentialsComplete)
        assertFalse(progress.iconsComplete)
    }

    private fun observation(
        uuid: String,
        latitude: Double?,
        longitude: Double?,
        qualityGrade: String,
        obscured: Boolean = false,
    ) = testObservation(uuid.hashCode().toLong()).copy(
        uuid = uuid, latitude = latitude, longitude = longitude, obscured = obscured,
        qualityGrade = qualityGrade,
    )
}
