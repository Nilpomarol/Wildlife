package com.wildlife.feasibility.ui.screens.profile

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.collection.face
import com.wildlife.feasibility.ui.screens.nearby.NearbyResults
import com.wildlife.feasibility.ui.screens.nearby.Reported
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.records
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StatisticsTest {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()
    private val today = LocalDate.of(2026, 12, 26)
    private var lastId = 0L

    private fun seen(day: String?, taxonId: Long? = ROBIN, place: Long = SPAIN) =
        testObservation(++lastId, taxonId, place).copy(observedOn = day)

    private fun records(vararg sightings: Observation): Records {
        val newestFirst = sightings.sortedByDescending(Observation::observedOn)
        return records(Snapshot(null, newestFirst, content, calculateProgress(newestFirst, content)), catalogue)
    }

    @Test
    fun `species grow from the January of the first year until today`() {
        val growth = statistics(
            records(seen("2025-03-10"), seen("2025-04-10"), seen("2026-02-01", HOOPOE), seen("2025-01-01", LYNX).copy(captive = true)),
            today,
        ).growth
        assertEquals(YearMonth.of(2025, 1) to 0, growth.first())
        assertEquals(YearMonth.of(2025, 3) to 1, growth[2])
        assertEquals(YearMonth.of(2026, 12) to 2, growth.last())
        assertEquals(24, growth.size)
        assertTrue(statistics(records(), today).growth.isEmpty())
    }

    @Test
    fun `a species counts once a month, all years together`() {
        val groups = statistics(
            records(seen("2025-03-10"), seen("2026-03-11"), seen("2026-03-11", HOOPOE), seen("2026-05-01", LYNX), seen(null, HOOPOE)),
            today,
        ).groups
        assertEquals(listOf(0, 0, 2, 0, 0, 0, 0, 0, 0, 0, 0, 0), groups[0].second)
        assertEquals(1, groups[1].second[4])
        assertEquals(3, groups.sumOf { it.second.sum() })
    }

    @Test
    fun `the regulars were seen at least three times`() {
        val seen = List(4) { seen("2025-03-1$it", HOOPOE) } + List(3) { seen("2025-03-1$it") } + List(2) { seen("2025-03-1$it", LYNX) }
        val regulars = statistics(records(*seen.toTypedArray()), today).regulars
        assertEquals(listOf(HOOPOE to 4, ROBIN to 3), regulars.map { it.first.card!!.taxonId to it.second })
    }

    @Test
    fun `years, best days and species seen once`() {
        val records = records(
            seen("2024-03-10"), seen("2026-03-10"), seen("2026-03-10", HOOPOE), seen("2026-03-10", LYNX), seen(null, KESTREL),
        )
        val statistics = statistics(records, today)
        assertEquals(listOf(2024 to 1, 2025 to 0, 2026 to 2), statistics.years)
        assertEquals(listOf(LocalDate.of(2026, 3, 10) to 2), statistics.bestDays.map { it.day to it.new })
        assertEquals(setOf(HOOPOE, LYNX, KESTREL), records.seenOnce.mapTo(HashSet()) { it.card.taxonId })
    }

    @Test
    fun `a series has the drawing of one of its own species`() {
        val vultures = records(seen("2025-05-01", KESTREL)).goals.single { it.seriesKey != null && it.entries.any { entry -> entry.taxonId == KESTREL } }
        assertEquals(true, vultures.entries.face.silhouette?.exact)
        assertTrue(vultures.entries.face.essential || vultures.entries.face.icon)
    }

    @Test
    fun `steps are round and in order`() {
        assertEquals(listOf(0, 1, 2, 3, 4), listOf(0, 1, 10, 40, 100).map { heatStep(it, 100) })
        assertEquals(listOf(5, 5, 10, 25, 50, 250), listOf(3, 24, 49, 96, 240, 1200).map(::gridStep))
    }

    @Test
    fun `goals close to the user go first, only with a search of this month`() {
        val records = records(
            seen("2025-05-01"), seen("2025-05-01", HOOPOE), seen("2025-05-01", LYNX),
            seen("2024-05-01", catalogue.taxa("east_africa").first().taxonId, KENYA),
        )
        val last = records.goals.last { it.regionKey == "mediterranean_europe" }
        fun nearby(month: Int, year: Int) = NearbyResults(
            "mediterranean_europe", 25, month, LocalDate.of(year, month, 1),
            last.missing.take(2).map { Reported(it, 1, false, null) }, emptyList(),
        )

        val choices = goalChoices(records, nearby(12, 2026), today)
        assertEquals(listOf("mediterranean_europe", "east_africa"), choices.map { it.first().goal.regionKey })
        assertEquals("the Essentials stay on top", null, choices[0][0].goal.seriesKey)
        assertEquals(last.seriesKey to 2, choices[0][1].let { it.goal.seriesKey to it.nearby })
        assertEquals(listOf(true), choices.flatten().map { it.chosen }.filter { it })
        for (old in listOf(nearby(11, 2026), nearby(12, 2025), null)) {
            assertTrue(goalChoices(records, old, today).flatten().all { it.nearby == 0 })
        }
    }

    private companion object {
        const val ROBIN = 13094L
        const val HOOPOE = 20969L
        const val KESTREL = 472766L
        const val LYNX = 41975L
        const val SPAIN = 6774L
        const val KENYA = 7042L
    }
}
