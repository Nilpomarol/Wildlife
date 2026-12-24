package com.wildlife.feasibility

import com.wildlife.feasibility.data.Observation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ObservationSyncTest {
    @Test
    fun `a subspecies is collected as its species`() {
        val copied = observation.toSyncedObservation()!!

        assertEquals(20L, copied.taxonId)
        assertEquals("subspecies", copied.taxonRank)
        assertEquals(10L, copied.collectionTaxonId)
        assertEquals("species", copied.collectionTaxonRank)
        assertEquals("Red deer", copied.label)
    }

    @Test
    fun `a genus stays a genus and falls back to its scientific name`() {
        val copied = observation.copy(speciesId = null, taxonRank = "genus", commonName = null)
            .toSyncedObservation()!!

        assertEquals(20L, copied.collectionTaxonId)
        assertEquals("genus", copied.collectionTaxonRank)
        assertEquals("Cervus elaphus hispanicus", copied.label)
    }

    @Test
    fun `an observation needs an exact time or at least a date`() {
        assertEquals(5L, observation.copy(observedAtMs = 5).toSyncedObservation()?.observedAtMs)
        assertNull(observation.copy(observedOn = null).toSyncedObservation())
    }

    private val observation = Observation(
        id = 1, uuid = "a", observedOn = "2026-05-01", observedAtMs = null, createdAtMs = null,
        updatedAtMs = 0, qualityGrade = "research", captive = false, latitude = 41.0, longitude = 2.0,
        obscured = false, placeIds = emptyList(), taxonId = 20, speciesId = 10,
        taxonRank = "subspecies", scientificName = "Cervus elaphus hispanicus",
        commonName = "Red deer", iconicTaxon = "Mammalia", photoUrl = null, photoLicence = null,
        photoAttribution = null,
    )
}
