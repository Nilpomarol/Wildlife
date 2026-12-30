package com.wildlife.feasibility.ui.screens.species

import com.wildlife.feasibility.ObservationDensityCell
import com.wildlife.feasibility.ui.album.GeoPoint
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.SpeciesInfo
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.collection.albums
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpeciesPageTest {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()

    private fun snapshot(sightings: List<Observation>) =
        Snapshot(null, sightings, content, calculateProgress(sightings, content))

    private fun page(
        taxonId: Long,
        vararg sightings: Observation,
        requested: String? = null,
        current: String? = null,
        info: SpeciesInfo? = catalogue.species(taxonId),
        hidden: Set<String> = emptySet(),
        names: Map<String, PlaceName> = emptyMap(),
    ) = speciesPage(taxonId, "Label", requested, current, info, snapshot(sightings.toList()), catalogue, hidden, names)

    @Test
    fun `a found species has the card of its album and the user's story`() {
        val sightings = listOf(
            testObservation(2, ROBIN, SPAIN).copy(observedOn = "2026-05-12", photoUrl = "new.jpg"),
            testObservation(1, ROBIN, SPAIN).copy(observedOn = "2024-01-02", latitude = 41.38, longitude = 2.16),
        )
        val page = page(ROBIN, *sightings.toTypedArray(), names = BARCELONA)
        val album = albums(snapshot(sightings), catalogue).first { it.regionKey == MEDITERRANEAN }

        assertEquals(album.entries.first { it.taxonId == ROBIN }.card, page.card)
        assertEquals(LocalDate.of(2024, 1, 2), page.first?.day)
        assertEquals("Barcelona", page.first?.placeName)
        assertEquals(listOf(1, 0, 0, 0, 1), page.months.take(5))
        assertEquals("Erithacus rubecula", page.scientificName)
        assertEquals(1, page.series?.found)
        assertNull(page.noNumber)
    }

    @Test
    fun `a sighting counts only in its region, and the page says there are others`() {
        val inKenya = testObservation(1, HOOPOE, KENYA)
        val missing = page(HOOPOE, inKenya, requested = MEDITERRANEAN)
        assertFalse(missing.found)
        assertTrue(missing.sightings.isEmpty())
        assertEquals(listOf(inKenya.uuid), missing.elsewhere.map { it.uuid })
        // Not opened from an album, it is about where it was seen.
        assertTrue(page(HOOPOE, inKenya, current = MEDITERRANEAN).found)
    }

    @Test
    fun `a species without a number has a reason`() {
        assertEquals(NoNumber.OUTSIDE_CATALOGUE, page(UNLISTED, testObservation(1, UNLISTED, SPAIN)).noNumber)
        assertEquals(NoNumber.OUTSIDE_CATALOGUE, page(UNLISTED).noNumber)
        assertEquals(NoNumber.UNKNOWN_REGION, page(ROBIN, testObservation(1, ROBIN)).noNumber)
        val genus = testObservation(1, null, SPAIN).copy(taxonId = 13093, taxonRank = "genus")
        assertEquals(NoNumber.NOT_IDENTIFIED, page(13093, genus).noNumber)

        val inAustralia = page(ROBIN, testObservation(1, ROBIN, AUSTRALIA), current = MEDITERRANEAN)
        assertEquals(NoNumber.REGION_WITHOUT_ALBUM, inAustralia.noNumber)
        assertTrue(inAustralia.found)
        assertNull(inAustralia.regionKey)
        assertEquals("Pit-roig", inAustralia.card.name)
    }

    @Test
    fun `places that iNaturalist or the user hides have no name`() {
        val seen = testObservation(1, ROBIN, SPAIN).copy(latitude = 41.38, longitude = 2.16)
        val open = page(ROBIN, seen, names = BARCELONA)
        assertEquals("Barcelona", open.first?.placeName)

        val obscured = page(ROBIN, seen.copy(obscured = true), names = BARCELONA)
        assertNull(obscured.first?.placeKey)
        assertTrue(obscured.someApproximate)
        assertEquals(1, obscured.areas.size)

        val hidden = page(ROBIN, seen, hidden = setOf(seen.uuid), names = BARCELONA)
        assertNull(hidden.first?.placeName)
        assertTrue(hidden.areas.isEmpty())
    }

    @Test
    fun `only reusable photos and real threats are shown`() {
        val robin = catalogue.species(ROBIN)!!
        val photo = robin.images.photo!!
        fun with(licence: String, author: String?) = page(
            ROBIN, info = robin.copy(images = robin.images.copy(photo = photo.copy(licence = licence, author = author))),
        )
        assertEquals("Ann / CC BY", with("cc-by", "Ann").referenceCredit)
        assertNull(with("cc-by-nc", "Ann").referencePhoto)
        assertNull(with("cc-by", null).referencePhoto)

        assertNull(page(ROBIN, info = robin.copy(conservationStatus = "lc")).conservation)
        assertEquals("VU", page(ROBIN, info = robin.copy(conservationStatus = "vu")).conservation)
        assertNull("another list", catalogue.species(BLACK_STORK)!!.conservationStatus)
        assertNotNull(catalogue.species(LYNX)!!.conservationStatus)
    }

    @Test
    fun `nothing is invented for a species nobody describes`() {
        val page = page(UNLISTED, info = null)
        assertEquals("Label", page.card.name)
        assertFalse(page.found)
        assertNull(page.scientificName)
        assertNull(page.family)
        assertNull(page.regionKey)
        assertNull(page.silhouette)
    }

    @Test
    fun `the map shows nearly all the places where others see it, and all the user's`() {
        val corners = listOf(GeoPoint(-30f, 27f), GeoPoint(35f, 47f))
        val own = listOf(GeoPoint(2f, 41f))
        assertEquals(own, CommonAreas(corners).inView(own))
        assertEquals(corners, CommonAreas(corners, emptyList()).inView(emptyList()))

        val iberia = List(48) { ObservationDensityCell(37.0 + it % 6, -6.0 + it % 8, 1 + it % 4) }
        val areas = commonAreas(iberia + ObservationDensityCell(28.0, -30.0, 1) + ObservationDensityCell(46.0, 34.0, 1))
        val inView = CommonAreas(corners, areas).inView(own)
        assertEquals(-6f to 2f, inView.minOf { it.longitude } to inView.maxOf { it.longitude })
        assertEquals(37f to 42f, inView.minOf { it.latitude } to inView.maxOf { it.latitude })

        // What is drawn outside of the region does not count, and one alone still shows next to thousands.
        val outside = commonAreas(iberia + List(99) { ObservationDensityCell(60.0, 30.0, 2000) })
        assertEquals(inView, CommonAreas(corners, outside).inView(own))
        assertEquals(own, CommonAreas(corners, outside.takeLast(9)).inView(own))
    }

    @Test
    fun `where there are more is a later step, however many there are`() {
        fun steps(vararg counts: Int) = commonAreas(counts.map { ObservationDensityCell(41.0, 2.0, it) }).map { it.step }
        assertEquals(List(9) { 0 }, steps(1, 1, 1, 1, 1, 1, 1, 1, 1))
        assertEquals(listOf(0, 1), steps(1, 2))
        val many = steps(*IntArray(100) { (it + 1) * (it + 1) })
        assertEquals((0..4).toList(), many.distinct())
        assertEquals(7, many.count { it == 4 })
        assertEquals(emptyList<Int>(), steps())
    }

    private companion object {
        val BARCELONA = mapOf("41.38,2.16" to PlaceName("41.38,2.16", "ca", "Barcelona", null, null, null))
        const val ROBIN = 13094L
        const val HOOPOE = 20969L
        const val LYNX = 41975L
        const val BLACK_STORK = 4736L
        const val UNLISTED = 999_999_999L
        const val SPAIN = 6774L
        const val KENYA = 7042L
        const val AUSTRALIA = 6744L
        const val MEDITERRANEAN = "mediterranean_europe"
    }
}
