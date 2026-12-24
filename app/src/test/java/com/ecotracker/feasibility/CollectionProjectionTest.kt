package com.wildlife.feasibility

import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.GameContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CollectionProjectionTest {
    private val content = GameContent(emptyList(), emptyMap(), renamedTaxa = mapOf(77L to 42L))

    @Test
    fun `subspecies and renamed species join their species`() {
        val subspecies = testObservation(3).copy(
            taxonId = 43, taxonRank = "subspecies", commonName = "Iberian robin",
            photoUrl = "newest.jpg", qualityGrade = "needs_id",
        )
        val robin = testObservation(2).copy(commonName = "European robin", photoUrl = "older.jpg")
        val renamed = testObservation(1, speciesId = 77)

        val entry = CollectionProjection.species(listOf(subspecies, robin, renamed), content).single()

        assertEquals(42L, entry.taxonId)
        assertEquals("European robin", entry.label)
        assertEquals(3, entry.observationCount)
        assertEquals("uuid-3", entry.latestObservationUuid)
        assertEquals("newest.jpg", entry.photoUrl)
        assertEquals("research", entry.bestQualityGrade)
        assertFalse(entry.awaitingSpeciesIdentification)
    }

    @Test
    fun `sightings without a species wait for one`() {
        val beetle = testObservation(1, speciesId = null)
            .copy(taxonId = 99, taxonRank = "genus", scientificName = "Carabus", observedOn = null)
        val unknown = testObservation(2, speciesId = null).copy(scientificName = null)
        val alsoUnknown = testObservation(3, speciesId = null).copy(scientificName = null)

        val entries = CollectionProjection.species(listOf(beetle, unknown, alsoUnknown), content)

        assertEquals(listOf("Carabus", "Unidentified", "Unidentified"), entries.map { it.label })
        assertTrue(entries.all { it.awaitingSpeciesIdentification })
        assertNull(entries.first().latestObservedAtMs)
    }

    @Test
    fun `captive and cultivated organisms are not collected`() {
        assertEquals(
            emptyList<CollectionSpecies>(),
            CollectionProjection.species(listOf(testObservation(1).copy(captive = true)), content),
        )
    }
}
