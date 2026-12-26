package com.wildlife.feasibility.ui.screens.profile

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AwardsTest {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()
    private val guide = content.guides.first { it.regionKey == MEDITERRANEAN }
    private var lastId = 0L

    private fun seen(day: String, taxonId: Long? = ROBIN) = testObservation(++lastId, taxonId, SPAIN)
        .copy(observedOn = day, latitude = 41.4, longitude = 2.2)

    private fun records(sightings: List<Observation>, named: Boolean = true): Records = records(
        Snapshot(null, sightings.sortedByDescending(Observation::observedOn), content, calculateProgress(sightings, content)),
        catalogue,
        placeNames = if (named) mapOf("41.40,2.20" to PlaceName("41.40,2.20", "ca", "Barcelona", null, null, null)) else emptyMap(),
    )

    private fun award(award: Award, sightings: List<Observation>, named: Boolean = true) =
        records(sightings, named).awards.single { it.award == award }

    @Test
    fun `with nothing found there is one region and nothing earned`() {
        val awards = records(emptyList()).awards
        assertEquals(Award.entries.toSet(), awards.map { it.award }.toSet())
        assertEquals(6, awards.size)
        assertTrue(awards.all { it.done == 0 && !it.earned })
        assertNull(awards.single { it.award == Award.TenOfASeries }.series)
    }

    @Test
    fun `a finished page is earned and goes first`() {
        val awards = records(guide.icons.map { seen("2025-05-01", it) }).awards
        assertEquals(Award.Icons to MEDITERRANEAN, awards.first().let { it.award to it.regionKey })
        assertTrue(awards.first().earned)
        assertEquals(awards, awards.sortedByDescending { it.done.toFloat() / it.total })
    }

    @Test
    fun `ten species must be of one series`() {
        val series = catalogue.taxa(MEDITERRANEAN).groupBy { it.seriesKey }.values.filter { it.size >= 10 }
        val nine = series.first().take(9).map { seen("2025-05-01", it.taxonId) }
        val other = seen("2025-05-01", series.last().last().taxonId)
        assertEquals(9, award(Award.TenOfASeries, nine + other).done)
        assertTrue(award(Award.TenOfASeries, nine + seen("2025-05-01", series.first()[9].taxonId)).earned)
    }

    @Test
    fun `the four seasons need one place with a name, and count animals of any kind`() {
        // December and January are the same winter.
        val three = listOf(seen("2024-01-05"), seen("2024-12-05"), seen("2025-04-05"), seen("2023-07-05").copy(captive = true))
        assertEquals(3, award(Award.FourSeasons, three).done)
        val four = three + seen("2025-10-05", null)
        assertTrue(award(Award.FourSeasons, four).earned)
        assertEquals("Barcelona", award(Award.FourSeasons, four).place?.name)
        assertEquals("a whole region is not a place", 0, award(Award.FourSeasons, four, named = false).done)
    }

    @Test
    fun `the five groups and the old friends leave out captive animals`() {
        val groups = catalogue.taxa(MEDITERRANEAN).distinctBy { it.taxonClass }.map { seen("2025-05-01", it.taxonId) }
        assertTrue(award(Award.AllFiveGroups, groups).earned)
        assertEquals(1, award(Award.AllFiveGroups, listOf(seen("2025-05-01"), groups[0].copy(id = ++lastId, captive = true))).done)

        val years = listOf(seen("2023-05-01"), seen("2024-05-01"), seen("2024-06-01"))
        assertEquals(2, award(Award.OldFriends, years).done)
        assertFalse(award(Award.OldFriends, years + seen("2025-05-01").copy(captive = true)).earned)
        assertTrue(award(Award.OldFriends, years + seen("2025-05-01")).earned)
    }

    @Test
    fun `the XP sources add up to the total with the bonus in its discoveries`() {
        val progress = calculateProgress(guide.rarity.keys.take(60).map { seen("2025-05-01", it) }, content)
        assertTrue(progress.rewards.any { it.type == RewardType.REGIONAL_RARITY })
        val sources = xpSources(progress.rewards)
        assertEquals(progress.xp, sources.sumOf { it.second })
        assertEquals(sources.size, sources.distinctBy { it.first }.size)
        assertEquals(sources, sources.sortedByDescending { it.second })
    }

    private companion object {
        const val MEDITERRANEAN = "mediterranean_europe"
        const val ROBIN = 13094L
        const val SPAIN = 6774L
    }
}
