package com.wildlife.feasibility.data

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.CataloguePhotoPolicy
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.records.records
import com.wildlife.feasibility.ui.screens.species.NoNumber
import com.wildlife.feasibility.ui.screens.species.speciesPage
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
        val speciesCounts = content.guides.associate { it.regionKey to it.rarity.size }
        val expectedCounts = mapOf(
            "mediterranean_europe" to 798,
            "temperate_europe" to 461,
            "boreal_europe" to 348,
            "eastern_europe_steppe" to 560,
            "siberia_boreal_asia" to 549,
            "maghreb_sahara" to 488,
            "sahel" to 415,
            "west_central_tropical_africa" to 549,
            "east_africa" to 925,
            "southern_africa" to 536,
            "temperate_east_asia" to 550,
            "caribbean" to 800,
            "temperate_boreal_north_america" to 555,
        )
        assertEquals(expectedCounts, speciesCounts.filterKeys { it in expectedCounts })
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
        assertEquals("temperate_europe", content.placeRegions[6753L])
        listOf(7016L, 7020L, 7278L, 7353L, 7599L, 8265L, 10282L, 10290L).forEach { placeId ->
            assertEquals("boreal_europe", content.placeRegions[placeId])
        }
        listOf(7147L, 7578L, 8241L, 8858L, 8860L, 10298L, 10302L).forEach { placeId ->
            assertEquals("eastern_europe_steppe", content.placeRegions[placeId])
        }
        listOf(7161L, 7347L).forEach { placeId ->
            assertEquals("siberia_boreal_asia", content.placeRegions[placeId])
        }
        listOf(7055L, 7133L, 7300L, 7305L, 7306L, 7312L, 9445L, 10321L).forEach { placeId ->
            assertEquals("maghreb_sahara", content.placeRegions[placeId])
        }
        listOf(6845L, 7063L, 7064L, 7074L, 7846L, 8510L, 8515L).forEach { placeId ->
            assertEquals("sahel", content.placeRegions[placeId])
        }
        listOf(
            7046L, 7054L, 7112L, 7141L, 7228L, 7487L, 7546L, 8004L,
            8356L, 8509L, 8512L, 8513L, 8514L, 8516L, 9173L, 9240L,
        ).forEach { placeId ->
            assertEquals("west_central_tropical_africa", content.placeRegions[placeId])
        }
        assertEquals("southern_africa", content.placeRegions[6986L])
        assertEquals("southern_africa", content.placeRegions[6685L])
        listOf(1L, 6712L, 7704L, 8638L, 10311L).forEach { placeId ->
            assertEquals("temperate_boreal_north_america", content.placeRegions[placeId])
        }
        listOf(6737L, 6891L, 6903L, 7613L, 7887L, 8432L, 10301L).forEach { placeId ->
            assertEquals("temperate_east_asia", content.placeRegions[placeId])
        }
        assertEquals(1696537L, content.renamedTaxa[42407L])
        val guideSpecies = content.guides.flatMap { it.rarity.keys }.toSet()
        assertTrue(guideSpecies.containsAll(content.renamedTaxa.values))
        assertTrue(content.renamedTaxa.keys.none(guideSpecies::contains))
    }

    @Test
    fun `a species renamed by iNaturalist keeps its album number`() {
        val renamed = mapOf(
            "mediterranean_europe" to mapOf(9201L to 332, 9203L to 331, 145363L to 270, 1177489L to 394, 1633756L to 601),
            "east_africa" to mapOf(9202L to 322),
            "caribbean" to mapOf(128191L to 708),
        )
        renamed.forEach { (region, expected) ->
            val numbers = catalogue.taxa(region).associate { it.taxonId to it.albumNumber }
            assertEquals(expected, expected.mapValues { (previous, _) -> numbers[content.renamedTaxa[previous]] })
        }
    }

    @Test
    fun `images rejected by eye do not come back`() {
        mapOf(41975L to "MNCN", 40522L to "Museo", 41200L to "Print").forEach { (species, rejected) ->
            assertFalse("a stuffed animal or a drawing", rejected in catalogue.images.getValue(species).photo!!.sourceUrl!!)
        }
        listOf(1510571L, 1510573L, 1510574L).forEach { giraffe ->
            assertEquals("a piece of coat pattern", "genus", catalogue.images.getValue(giraffe).silhouettes.first().shownRank)
        }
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
        assertEquals("Secretari", names[117214L])
        assertEquals("Common Coqui", names[22454L])
        assertEquals("Pit-roig", catalogue.species(13094)?.commonName)
        assertEquals("Common Coqui", catalogue.species(22454)?.commonName)
        assertNull(catalogue.species(25361)?.commonName)
    }

    @Test
    fun `every album has its numbers, series and texts in both languages`() {
        assertEquals(46, catalogue.series.size)
        assertEquals(24, catalogue.regionTexts.size)
        assertEquals("Europa mediterrània", catalogue.regionTexts.getValue("mediterranean_europe").catalan)
        val series = catalogue.series.map { it.key }.toSet()
        catalogue.guides.forEach { guide ->
            val taxa = catalogue.taxa(guide.regionKey)
            assertEquals((1..taxa.size).toList(), taxa.map { it.albumNumber }.sorted())
            assertTrue(taxa.all { it.seriesKey in series })
        }
        val robin = catalogue.taxa("mediterranean_europe").first { it.taxonId == 13094L }
        assertEquals("Pit-roig" to "European Robin", robin.catalanName to robin.englishName)
    }

    @Test
    fun `only the approved upright photos keep their top`() {
        val upright = catalogue.images.filterValues { it.photo?.upright == true }.keys

        assertEquals("Cuban flower bat and Western Antillean fruit-eating bat", setOf(41131L, 41170L), upright)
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
        fun page(taxonId: Long) = speciesPage(
            taxonId, null, "mediterranean_europe", null, catalogue.species(taxonId), snapshot, catalogue,
        )

        val album = albums(snapshot, catalogue).first { it.regionKey == "mediterranean_europe" }

        assertEquals(listOf(icon), album.entries.filter { it.found }.map { it.taxonId })
        assertTrue(album.icons.single { it.found }.card.icon)
        assertEquals("mine.jpg", album.icons.single { it.found }.card.photoUrl)
        val records = records(snapshot, catalogue)
        assertEquals(2, records.speciesCount)
        assertEquals(album.icons.single { it.found }.card, records.sightings.single { it.first && it.card?.icon == true }.card)
        assertEquals(listOf("Garden snail"), records.sightings.filter { it.card?.number == null && it.card != null }.map { it.name })

        assertEquals(listOf("Garden snail"), album.outside.map { it.card.name })
        assertNull(album.outside.single().card.number)
        assertEquals(798, album.total)

        assertEquals(album.icons.single { it.found }.card, page(icon).card)
        assertFalse("a captive animal is not a sighting", page(captive).found)
        assertTrue(page(OUTSIDE_GUIDES).found)
        assertEquals(NoNumber.INVERTEBRATE, page(OUTSIDE_GUIDES).noNumber)
        assertEquals("the snail fills in the landscape too", 1 to 2, album.found to album.inLandscape)
    }

    private companion object {
        const val OUTSIDE_GUIDES = 999_999_999L
    }
}
