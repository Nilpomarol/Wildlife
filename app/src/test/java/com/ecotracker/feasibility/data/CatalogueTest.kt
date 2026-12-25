package com.wildlife.feasibility.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.CataloguePhotoPolicy
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.collection.collectionState
import com.wildlife.feasibility.ui.screens.explore.exploreState
import com.wildlife.feasibility.ui.screens.shell.shellState
import com.wildlife.feasibility.ui.screens.speciesdetail.speciesDetailState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Reads the real bundled guides, so broken content fails here rather than on a phone. */
@RunWith(AndroidJUnit4::class)
class CatalogueTest {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()

    @Test
    fun `every guide has complete checklists made of its own species`() {
        assertEquals(
            mapOf("mediterranean_europe" to 798, "east_africa" to 925, "caribbean" to 800),
            content.guides.associate { it.regionKey to it.rarity.size },
        )
        content.guides.forEach { guide ->
            assertEquals(10, guide.essentials.size)
            assertEquals(5, guide.icons.size)
            assertTrue(guide.rarity.keys.containsAll(guide.essentials + guide.icons))
        }
    }

    @Test
    fun `countries cover all regions and renames lead to guide species`() {
        assertEquals(24, content.placeRegions.values.toSet().size)
        assertEquals("mediterranean_europe", content.placeRegions[6774L])
        val guideSpecies = content.guides.flatMap { it.rarity.keys }.toSet()
        assertTrue(guideSpecies.containsAll(content.renamedTaxa.values))
        assertTrue(content.renamedTaxa.keys.none(guideSpecies::contains))
    }

    @Test
    fun `every guide species has a name, a page and only credited images`() {
        val species = catalogue.guides.flatMap { catalogue.taxa(it.regionKey) }.distinctBy { it.taxonId }
        assertEquals(catalogue.speciesCount, species.size)
        species.forEach { taxon ->
            val info = catalogue.species(taxon.taxonId)!!
            assertEquals(taxon.scientificName, info.scientificName)
            assertTrue(taxon.commonName.isNotBlank())
        }
        val images = catalogue.images.values.flatMap { listOfNotNull(it.photo) + it.silhouettes }
        assertTrue(images.size > species.size)
        images.forEach { assertTrue(it.url, it.url.startsWith("https://") && it.licence.isNotBlank()) }
        val photos = catalogue.images.values.mapNotNull { it.photo }
        assertTrue(photos.all { CataloguePhotoPolicy.creditedUrl(it.url, it.author, it.licence) != null })
        assertNull(catalogue.species(-1))
    }

    @Test
    fun `names are Catalan, or else English`() {
        val names = catalogue.guides.flatMap { catalogue.taxa(it.regionKey) }.associate { it.taxonId to it.commonName }
        assertEquals("Pit-roig", names[13094L])
        assertEquals("Secretarybird", names[117214L])
        assertEquals("Pit-roig", catalogue.species(13094)?.commonName)
        assertEquals("Secretarybird", catalogue.species(117214)?.commonName)
        assertNull(catalogue.species(25361)?.commonName)
    }

    /** One sighting of each kind, shown by every screen, which must all agree. */
    @Test
    fun `all screens tell the same story`() {
        val guide = catalogue.taxa("mediterranean_europe")
        val icon = catalogue.achievements("mediterranean_europe").first { it.label == "icons" }.taxonIds.first()
        val captive = guide.first { it.taxonId != icon }.taxonId
        val observations = listOf(
            testObservation(3, icon, 6774).copy(photoUrl = "mine.jpg"),
            testObservation(2, OUTSIDE_GUIDES, 6774)
                .copy(commonName = "Garden snail", iconicTaxon = "Mollusca", observedOn = "2026-05-11"),
            testObservation(1, captive, 6774).copy(captive = true, observedOn = "2026-05-10"),
        )
        val snapshot = Snapshot(
            Account(1, "robin"), observations, content, calculateProgress(observations, content),
        )
        fun page(taxonId: Long) = speciesDetailState(
            taxonId, null, "mediterranean_europe", null, catalogue.species(taxonId), snapshot, catalogue,
        )

        val collection = collectionState(snapshot, catalogue)
        val explore = exploreState(snapshot, catalogue, "mediterranean_europe", null)
        val shell = shellState(snapshot, catalogue, "mediterranean_europe")

        assertEquals(setOf(icon, OUTSIDE_GUIDES), collection.entries.map { it.taxonId }.toSet())
        assertEquals(2, shell.collectionEntries)
        assertEquals(1, explore.observedCount)
        assertEquals(setOf(icon), explore.observedRegionalTaxa)
        assertEquals(1, shell.regionalProgress?.observedSpecies)
        assertEquals(1, shell.regionalProgress?.iconsObserved)
        assertEquals(snapshot.progress.xp, explore.totalXp)
        assertEquals(icon, shell.latestDiscovery?.taxonId)
        assertEquals("Mediterranean Europe", shell.latestDiscovery?.regionSeenIn)

        assertEquals(listOf("Garden snail"), explore.extraDiscoveries.map { it.commonName })
        val snail = collection.entries.single { it.taxonId == OUTSIDE_GUIDES }
        assertEquals("Garden snail", snail.label)
        assertEquals("Mediterranean Europe", snail.extraDiscoveryContexts.single().regionName)

        assertEquals(setOf("icons"), page(icon).regionalContext?.achievementLabels)
        assertTrue(page(icon).observed)
        assertFalse("a captive animal is not a sighting", page(captive).observed)
        assertEquals("Molluscs", page(OUTSIDE_GUIDES).taxonGroup)
        assertNull(page(OUTSIDE_GUIDES).regionalContext)
    }

    private companion object {
        const val OUTSIDE_GUIDES = 999_999_999L
    }
}
