package com.wildlife.feasibility.ui.screens.nearby

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.CachedNearbyDiscovery
import com.wildlife.feasibility.NearbyDiscoveryStore
import com.wildlife.feasibility.NearbySpecies
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.records.Goal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NearbyTest {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val album = run {
        val content = catalogue.gameContent()
        val robin = listOf(testObservation(1, ROBIN, 6774))
        albums(Snapshot(null, robin, content, calculateProgress(robin, content)), catalogue).first { it.regionKey == REGION }
    }

    private fun seen(taxonId: Long, times: Int, licence: String? = null) = NearbySpecies(
        taxonId, "name", "Name", "birds", times, "https://inat.test/$taxonId.jpg", "(c) Anna Roca", licence,
    )

    private fun answer(vararg species: NearbySpecies) =
        CachedNearbyDiscovery(41.3874, 2.1686, 25, 12, 1_766_700_000_000, species.toList(), REGION)

    @Test
    fun `the goal goes first, then the most reported, and what the user has is apart`() {
        val lynx = album.entries.first { it.taxonId == LYNX }
        val results = nearbyResults(
            answer(seen(ROBIN, 900), seen(HOOPOE, 40), seen(999_999, 800), seen(LYNX, 2)),
            album, Goal(REGION, null, null, listOf(lynx)), catalogue.images,
        )
        assertEquals(listOf(LYNX, HOOPOE), results.toFind.map { it.entry.taxonId })
        assertEquals(listOf(true, false), results.toFind.map(Reported::inGoal))
        assertEquals(listOf(ROBIN), results.found.map { it.taxonId })
        results.toFind.forEach { assertTrue("${it.photo}", it.photo!!.credit.contains(" / ")) }
    }

    @Test
    fun `only a photo with an open licence stands in for the one of the catalogue`() {
        fun photo(licence: String?) =
            nearbyResults(answer(seen(HOOPOE, 1, licence)), album, null, images = emptyMap()).toFind.single().photo
        assertEquals("Anna Roca / CC-BY", photo("cc-by")?.credit)
        assertNull(photo("cc-by-nc"))
        assertNull(photo(null))
    }

    @Test
    fun `the last search is stored with a rounded place and its region`() {
        val store = NearbyDiscoveryStore(ApplicationProvider.getApplicationContext())
        store.save(answer(seen(HOOPOE, 40, "cc-by")))
        val stored = store.load()!!
        assertEquals(41.39, stored.latitude, 1e-9)
        assertEquals(2.17, stored.longitude, 1e-9)
        assertEquals(answer(seen(HOOPOE, 40, "cc-by")).copy(latitude = stored.latitude, longitude = stored.longitude), stored)
    }

    private companion object {
        const val REGION = "mediterranean_europe"
        const val ROBIN = 13094L
        const val HOOPOE = 20969L
        const val LYNX = 41975L
    }
}
