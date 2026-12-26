package com.wildlife.feasibility.game

import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.placeKey
import com.wildlife.feasibility.data.testObservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OutingsTest {
    private var nextId = 1L

    private fun seen(day: String?, at: Pair<Double, Double>?, hour: Int? = null, obscured: Boolean = false) =
        testObservation(nextId++).copy(
            observedOn = day, latitude = at?.first, longitude = at?.second, obscured = obscured,
            observedAtMs = hour?.let { it * 3_600_000L },
        )

    private fun ids(outings: List<Outing>) = outings.map { outing -> outing.sightings.map(Observation::id) }

    @Test
    fun `home is where most months have sightings, not most sightings`() {
        val holiday = List(20) { seen("2025-08-0${it % 9 + 1}", KENYA) }
        val months = listOf("2025-01-05", "2025-01-06", "2025-03-01").map { seen(it, BARCELONA) }
        assertNull("two months are not enough", findHome(holiday + months))

        val home = findHome(holiday + months + seen("2026-01-05", TERRASSA))!!
        assertEquals(BARCELONA.first, home.latitude, 0.3)
        assertNull(
            "hidden places never decide it",
            findHome(months + seen("2026-01-05", TERRASSA, obscured = true) + seen("2026-02-05", null)),
        )
    }

    @Test
    fun `near home an outing is one day in one place`() {
        val sightings = listOf(
            seen("2026-05-01", BARCELONA), seen("2026-05-02", BARCELONA),
            seen("2026-05-02", 41.45 to 2.17), seen("2026-05-02", 41.52 to 2.17), // Each 8 km from the last.
            seen("2026-05-02", 41.38 to 1.80),
        )
        for (home in listOf(HOME, null)) {
            val outings = findOutings(sightings, home)
            assertEquals(setOf(listOf(1L), listOf(2L, 3L, 4L), listOf(5L)), ids(outings).toSet())
            assertTrue(outings.none { it.isTrip })
        }
    }

    @Test
    fun `away from home days join until two days pass or the user is back`() {
        val outings = findOutings(
            listOf(
                seen("2026-07-01", KENYA), seen("2026-07-03", TANZANIA), seen("2026-07-06", TANZANIA),
                seen("2026-07-07", BARCELONA), seen("2026-07-08", ROSES),
            ),
            HOME,
        )
        assertEquals(listOf(listOf(5L), listOf(4L), listOf(3L), listOf(1L, 2L)), ids(outings))
        assertEquals(listOf(false, false, false, true), outings.map(Outing::isTrip))
        assertTrue("a day away is not a trip", outings[0].away)
    }

    @Test
    fun `until home is known, days in a row in places far apart are a trip`() {
        val outings = findOutings(
            listOf(
                seen("2026-07-01", KENYA), seen("2026-07-01", TANZANIA), seen("2026-07-03", TANZANIA),
                seen("2026-07-06", BARCELONA), seen("2026-07-07", TERRASSA),
            ),
            home = null,
        )
        assertEquals(setOf(listOf(1L, 2L, 3L), listOf(4L), listOf(5L)), ids(outings).toSet())
        assertEquals(listOf(true), outings.map(Outing::isTrip).filter { it })
    }

    @Test
    fun `a night at home splits two days away, if the times are known`() {
        fun weekend(evening: Int?) = findOutings(
            listOf(seen("2026-05-02", ROSES, 10), seen("2026-05-02", BARCELONA, evening), seen("2026-05-03", ROSES, 9)), HOME,
        )
        assertEquals(3, weekend(evening = 21).size)
        assertEquals("before leaving", 2, weekend(evening = 7).size)
        assertEquals("nobody knows when", 2, weekend(evening = null).size)
    }

    @Test
    fun `hidden places join the outing of their day and never split one`() {
        val outings = findOutings(
            listOf(
                seen("2026-07-01", KENYA), seen("2026-07-03", KENYA),
                seen("2026-07-02", null), seen("2026-07-03", BARCELONA, obscured = true),
                seen("2026-05-01", BARCELONA), seen("2026-05-01", ROSES), seen("2026-05-01", TERRASSA, obscured = true),
                seen("2026-03-01", null), seen("2026-03-01", KENYA, obscured = true), seen(null, BARCELONA),
            ),
            HOME,
        )
        assertEquals(setOf(listOf(1L, 3L, 2L, 4L), listOf(5L, 7L), listOf(6L), listOf(8L, 9L)), ids(outings).toSet())
        assertTrue(outings.last().away)
        assertFalse(outings.last().isTrip)
    }

    @Test
    fun `an outing is named after the smallest area that has one or two names`() {
        val names = mapOf(
            BARCELONA to PlaceName("", "ca", "Barcelona", "Barcelona", "Catalunya", "Espanya"),
            TERRASSA to PlaceName("", "ca", "Terrassa", "Barcelona", "Catalunya", "Espanya"),
            ROSES to PlaceName("", "ca", "Roses", "Girona", "Catalunya", "Espanya"),
            KENYA to PlaceName("", "ca", null, null, "Narok", "Kenya"),
            TANZANIA to PlaceName("", "ca", null, null, "Arusha", "Tanzània"),
        ).mapKeys { (at) -> seen("2026-07-01", at).placeKey()!! }
        fun places(vararg at: Pair<Double, Double>, obscured: Boolean = false, hidden: Boolean = false): List<String> {
            val sightings = at.map { seen("2026-07-01", it, obscured = obscured) }
            return outingPlaces(
                Outing(sightings, away = true), names, sightings.map { it.uuid }.toSet().takeIf { hidden }.orEmpty(),
            )
        }
        assertEquals(listOf("Roses"), places(ROSES, ROSES))
        assertEquals("the most seen first", listOf("Terrassa", "Roses"), places(ROSES, TERRASSA, TERRASSA))
        assertEquals(listOf("Barcelona", "Girona"), places(BARCELONA, TERRASSA, ROSES))
        assertEquals(listOf("Narok"), places(KENYA))
        assertEquals(listOf("Espanya", "Kenya", "Tanzània"), places(BARCELONA, ROSES, KENYA, TANZANIA))
        assertEquals(emptyList<String>(), places(0.0 to 0.0))
        assertEquals("never an approximate place", emptyList<String>(), places(ROSES, obscured = true))
        assertEquals("nor one the user hides", emptyList<String>(), places(ROSES, hidden = true))
    }

    private companion object {
        val BARCELONA = 41.38 to 2.17
        val TERRASSA = 41.56 to 2.01
        val ROSES = 42.26 to 3.17
        val KENYA = -1.40 to 35.10
        val TANZANIA = -2.40 to 34.80
        val HOME = Home(BARCELONA.first, BARCELONA.second)
    }
}
