package com.wildlife.feasibility.ui.screens.records

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.ChosenGoal
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.collection.daysText
import com.wildlife.feasibility.ui.screens.collection.monthsText
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecordsTest {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()

    private fun records(vararg sightings: Observation, hide: Set<String> = emptySet(), chosen: ChosenGoal? = null): Records {
        val newestFirst = sightings.sortedByDescending(Observation::observedOn)
        return records(
            Snapshot(null, newestFirst, content, calculateProgress(newestFirst, content)), catalogue, hide,
            placeNames = mapOf("41.40,2.20" to "Barcelona", "37.00,-6.40" to "Doñana")
                .mapValues { (key, name) -> PlaceName(key, "ca", name, null, null, null) },
            chosenGoal = chosen,
        )
    }

    private var lastId = 0L

    private fun seen(day: String?, taxonId: Long? = ROBIN, south: Boolean = false, photo: Boolean = true): Observation {
        val id = ++lastId
        return testObservation(id, taxonId, SPAIN).copy(
            observedOn = day, latitude = if (south) 37.0 else 41.4, longitude = if (south) -6.4 else 2.2,
            photoUrl = "https://photos.test/$id/medium.jpg".takeIf { photo },
        )
    }

    /** Months enough to know where home is. */
    private fun atHome() = arrayOf(seen("2024-01-05"), seen("2024-02-05"), seen("2024-03-05"))

    @Test
    fun `the first of a species is the oldest, and what entered last is the newest upload`() {
        val newer = seen("2025-05-01")
        val older = seen("2020-05-01")
        val lynx = seen("2019-01-01", LYNX)
        val undated = seen(null)
        val records = records(newer, older, lynx, undated)

        assertEquals(setOf(older.uuid, lynx.uuid), records.sightings.filter(Sighting::first).map(Sighting::uuid).toSet())
        assertEquals("an old photo can be the last to enter", listOf(LYNX, ROBIN), records.justAdded.map { it.taxonId })
        assertEquals(3, records.sameSpecies(records.sighting(newer.uuid)!!).size)
        assertNull("without a date it is in no outing", records.outing(undated.uuid))
        assertEquals("Pit-roig", records.sighting(newer.uuid)?.name)
    }

    @Test
    fun `captive and unidentified animals are in the outing but are not cards`() {
        val captive = seen("2025-05-01", LYNX).copy(captive = true)
        val unknown = seen("2025-05-01").copy(speciesId = null, scientificName = "Erithacus")
        val outing = records(captive, unknown, seen("2025-05-01")).outings.single()

        assertEquals(3, outing.sightings.size)
        assertEquals(1, outing.speciesCount)
        assertEquals(listOf("Linx ibèric", "Erithacus"), outing.sightings.filter { it.card == null }.map { it.name })
        assertTrue(outing.sightings.first { it.uuid == unknown.uuid }.nameIsScientific)
        assertFalse(outing.new.any { it.observation.captive })
    }

    @Test
    fun `a place joins its visits, and only what has an exact public place`() {
        val visits = arrayOf(seen("2024-01-05", LYNX), seen("2024-01-05"), seen("2025-01-05"), seen("2026-06-05"))
        val approximate = seen("2024-01-05").copy(obscured = true)
        val private = seen("2024-01-05").copy(latitude = null, longitude = null)
        val hidden = seen("2024-01-05")
        val records = records(seen("2025-06-05", south = true), approximate, private, hidden, *visits, hide = setOf(hidden.uuid))

        assertEquals(listOf("Barcelona", "Doñana"), records.places.map(RecordPlace::name))
        val place = records.places.first()
        assertEquals(visits.map { it.uuid }.toSet(), place.sightings.map(Sighting::uuid).toSet())
        assertEquals("the one with an approximate place has no name", null, records.place(approximate.uuid))
        assertEquals(3, place.outings.size)
        assertEquals(listOf(3, 0, 0, 0, 0, 1), place.months.take(6))
        assertEquals(listOf(ROBIN to 3, LYNX to 1), place.species.map { (best, times) -> best.card!!.taxonId to times })

        assertEquals(listOf(hidden.uuid), records.hidden.map(Sighting::uuid))
        assertEquals(listOf(private.uuid), records.private.map(Sighting::uuid))
        assertEquals(listOf(approximate.uuid), records.approximate.map(Sighting::uuid))
        assertEquals("the approximate one is on the map", listOf(5, 1), records.onMap.map { it.size })
    }

    @Test
    fun `memories follow their order, one for each outing`() {
        val trip = (1..6).map { seen("2024-07-0$it", if (it == 2) LYNX else HOOPOE, south = true) }
        val anniversary = seen("2023-12-26", HOOPOE)
        val latest = seen("2026-12-20")
        val records = records(*atHome(), *trip.toTypedArray(), anniversary, latest)
        val memories = memories(records, LocalDate.of(2026, 12, 26))

        assertEquals(listOf(MemoryKind.ANNIVERSARY, MemoryKind.TRIP, MemoryKind.LATEST), memories.map(Memory::kind))
        assertEquals(3, memories[0].years)
        assertEquals("the icon has the large photo", LYNX, memories[1].main.card?.taxonId)
        assertEquals(listOf(HOOPOE), memories[1].others.map { it.card?.taxonId })
        assertEquals(listOf("Doñana"), memories[1].outing.places)
    }

    @Test
    fun `without an anniversary or a trip there is an icon and a place from long ago`() {
        val records = records(
            *atHome(), seen("2026-05-03", LYNX),
            seen("2022-06-01", HOOPOE, south = true), seen("2022-06-01", south = true), seen("2022-06-01", IBEX, south = true),
            seen("2026-12-20"),
        )
        val memories = memories(records, LocalDate.of(2026, 12, 25))
        assertEquals(listOf(MemoryKind.ICON, MemoryKind.LONG_AGO, MemoryKind.LATEST), memories.map(Memory::kind))
        assertEquals(4, memories[1].years)
        assertEquals(emptyList<Memory>(), memories(records(), LocalDate.of(2026, 12, 25)))
    }

    @Test
    fun `the goal is the Essentials of the last region, and then its fullest series`() {
        val album = content.guides.first { it.regionKey == MEDITERRANEAN }
        val start = records(seen("2025-05-01")).goal!!
        assertNull(start.series)
        assertEquals(album.essentials.size, start.entries.size)

        val next = records(*album.essentials.map { seen("2025-05-01", it) }.toTypedArray()).goal!!
        assertTrue(next.series != null && next.entries.size >= 8 && next.missing.isNotEmpty())
        assertNull("nothing seen where there is an album", records().goal)
    }

    @Test
    fun `a chosen goal stays until it is complete, also in another region`() {
        val album = catalogue.taxa(MEDITERRANEAN).groupBy { it.seriesKey }.entries.first { it.value.size in 2..20 }
        val chosen = ChosenGoal(MEDITERRANEAN, album.key)
        fun goal(vararg seen: Observation) = records(*seen, chosen = chosen).goal!!

        val begun = seen("2025-05-01", album.value.first().taxonId)
        assertEquals(album.key, goal(begun).seriesKey)
        assertEquals("a trip does not change it", album.key, goal(seen("2025-06-01").copy(placeIds = listOf(KENYA)), begun).seriesKey)
        assertNull("complete", goal(*album.value.map { seen("2025-05-01", it.taxonId) }.toTypedArray()).seriesKey)
    }

    @Test
    fun `photos fill rows of about the same height`() {
        assertEquals(listOf(0..1, 2..4, 5..5), photoRows(listOf(1.5f, 1.5f, 0.7f, 0.7f, 1.5f, 1f), 2.5f))
        assertEquals(emptyList<IntRange>(), photoRows(emptyList(), 2.5f))
    }

    @Test
    fun `dates do not repeat what is the same`() {
        val catalan = java.util.Locale.forLanguageTag("ca")
        fun day(month: Int, day: Int) = LocalDate.of(2026, month, day)
        assertTrue(Regex("7 d’agost del? 2026").matches(daysText(day(8, 7), day(8, 7), catalan)))
        assertTrue(Regex("29 d’agost.*4 de setembre.*2026").containsMatchIn(daysText(day(8, 29), day(9, 4), catalan)))
        assertTrue(Regex("agost.*setembre.*2026").containsMatchIn(monthsText(day(8, 29), day(9, 4), catalan)))
        assertFalse(monthsText(day(8, 14), day(8, 19), catalan).contains("–"))
    }

    private companion object {
        const val MEDITERRANEAN = "mediterranean_europe"
        const val ROBIN = 13094L
        const val HOOPOE = 20969L
        const val LYNX = 41975L
        const val IBEX = 42350L
        const val SPAIN = 6774L
        const val KENYA = 7042L
    }
}
