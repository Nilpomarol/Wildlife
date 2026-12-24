package com.wildlife.feasibility.ui.screens.map

import com.wildlife.feasibility.ui.components.RegionalCollectionMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompletedRegionFilterTest {
    private val started = RegionalMapProgress("a", "A", 3, 800, essentialsComplete = true, iconsComplete = false)

    @Test
    fun `with no completed region the filter still compares a map property`() {
        // MapLibre rejects a comparison of two plain values and then draws the layer everywhere.
        val filter = completedRegionFilter(listOf(started), RegionalCollectionMark.ICON).toArray()

        assertEquals("==", filter[0])
        assertTrue(filter[1] is Array<*>)
        assertEquals(listOf("get", "region"), (filter[1] as Array<*>).toList())
    }

    @Test
    fun `only completed regions are matched`() {
        val filter = completedRegionFilter(
            listOf(started, started.copy(regionKey = "b", iconsComplete = true)),
            RegionalCollectionMark.ICON,
        ).toArray().toList()

        assertEquals("match", filter[0])
        assertTrue("b" in filter)
        assertTrue("a" !in filter)
    }
}
