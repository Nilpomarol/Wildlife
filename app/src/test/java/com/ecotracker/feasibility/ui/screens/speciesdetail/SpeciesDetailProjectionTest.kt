package com.wildlife.feasibility.ui.screens.speciesdetail

import com.wildlife.feasibility.data.SpeciesImage
import com.wildlife.feasibility.data.SpeciesImages
import com.wildlife.feasibility.data.SpeciesInfo
import com.wildlife.feasibility.data.testObservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeciesDetailProjectionTest {
    private val sighting = testObservation(1)
        .copy(commonName = "European robin", iconicTaxon = "Aves", photoUrl = "personal.jpg")
    private val photo =
        SpeciesImage("robin.jpg", author = "Open photographer", licence = "cc-by", sourceUrl = null)

    @Test
    fun `the reference photo and its credit come with the user's own history`() {
        val state = build(info(photo))

        assertEquals("robin.jpg", state.referencePhoto?.url)
        assertEquals("Open photographer / CC BY", state.referencePhotoCredit)
        assertEquals("personal.jpg", state.personalPhotoUrl)
        assertTrue(state.researchGrade)
    }

    @Test
    fun `a photo without a usable licence or credit is never shown`() {
        assertNull(build(info(photo.copy(licence = "cc-by-nc"))).referencePhoto)
        assertNull(build(info(photo.copy(author = null))).referencePhoto)
    }

    @Test
    fun `a species nobody described yet still has a page made from the sighting`() {
        val state = build(info = null)

        assertEquals("European robin", state.commonName)
        assertEquals("Species 42", state.scientificName)
        assertEquals("Birds", state.taxonGroup)
        assertEquals("birds", state.fallbackSilhouetteGroup)
        assertNull(state.aboutSummary)
        assertNull(state.conservationStatus)
        assertTrue(state.observed)
    }

    @Test
    fun `nothing is invented for an unknown species`() {
        val state = SpeciesDetailProjection.build(42, null, null, emptyList())

        assertEquals("Unknown species", state.commonName)
        assertNull(state.scientificName)
        assertNull(state.taxonGroup)
        assertFalse(state.observed)
    }

    @Test
    fun `off catalogue observation region is valid optional detail context`() {
        assertEquals(
            "mediterranean_europe",
            SpeciesDetailRegionSelection.select(
                installedRegionKeys = setOf("mediterranean_europe", "britain_ireland"),
                containingRegionKeys = emptyList(),
                observedRegionKeys = listOf("mediterranean_europe"),
                requestedRegionKey = "mediterranean_europe",
                currentRegionKey = "britain_ireland",
            ),
        )
    }

    @Test
    fun `detail remains available when observation has no installed region`() {
        assertNull(
            SpeciesDetailRegionSelection.select(
                installedRegionKeys = setOf("mediterranean_europe"),
                containingRegionKeys = emptyList(),
                observedRegionKeys = listOf("uninstalled_region"),
                requestedRegionKey = null,
                currentRegionKey = "mediterranean_europe",
            ),
        )
    }

    @Test
    fun `observed region wins over unrelated current catalogue context`() {
        assertEquals(
            "mediterranean_europe",
            SpeciesDetailRegionSelection.select(
                installedRegionKeys = setOf("mediterranean_europe", "britain_ireland"),
                containingRegionKeys = listOf("britain_ireland"),
                observedRegionKeys = listOf("mediterranean_europe"),
                requestedRegionKey = null,
                currentRegionKey = "britain_ireland",
            ),
        )
    }

    private fun build(info: SpeciesInfo?) =
        SpeciesDetailProjection.build(42, null, info, listOf(sighting))

    private fun info(photo: SpeciesImage?) = SpeciesInfo(
        taxonId = 42, scientificName = "Erithacus rubecula", commonName = "European robin",
        taxonClass = "Aves", family = "Muscicapidae", summary = "A small bird.",
        wikipediaUrl = null, conservationStatus = "lc", images = SpeciesImages(photo),
    )
}
