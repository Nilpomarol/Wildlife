package com.wildlife.feasibility.ui.screens.map

import com.wildlife.feasibility.data.testObservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MapAreaTest {
    private fun at(latitude: Double?, longitude: Double?) =
        testObservation(1).copy(latitude = latitude, longitude = longitude)

    @Test
    fun `sightings close to each other share the middle of their area`() {
        val area = at(41.381, 2.171).mapArea()!!

        assertEquals(41.35f, area.latitude, 0.001f)
        assertEquals(2.15f, area.longitude, 0.001f)
        assertEquals(area, at(41.389, 2.179).mapArea())
        assertNotEquals(area, at(41.401, 2.171).mapArea())
        assertEquals("south and west", -33.95f, at(-33.92, -0.01).mapArea()!!.latitude, 0.001f)
    }

    @Test
    fun `hidden, private and impossible places are not on the map`() {
        val seen = at(41.38, 2.17)

        assertNull(seen.mapArea(hiddenFromMap = setOf(seen.uuid)))
        assertNull(at(null, null).mapArea())
        assertNull(at(120.0, 2.0).mapArea())
    }
}
