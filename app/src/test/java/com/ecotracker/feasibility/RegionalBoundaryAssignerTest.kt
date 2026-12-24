package com.wildlife.feasibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RegionalBoundaryAssignerTest {
    private val square = listOf(
        listOf(
            BoundaryPoint(0.0, 0.0), BoundaryPoint(2.0, 0.0),
            BoundaryPoint(2.0, 2.0), BoundaryPoint(0.0, 2.0), BoundaryPoint(0.0, 0.0),
        ),
    )

    @Test fun `a position inside one region belongs to it`() {
        assertEquals("east_africa", assigner("east_africa").regionAt(1.0, 1.0))
    }

    @Test fun `overlapping regions give no answer`() {
        assertNull(assigner("east_africa", "southern_africa").regionAt(1.0, 1.0))
    }

    @Test fun `sea, undefined land and impossible positions have no region`() {
        assertNull(assigner("east_africa").regionAt(20.0, 20.0))
        assertNull(assigner(null).regionAt(1.0, 1.0))
        assertNull(assigner("east_africa").regionAt(Double.NaN, 1.0))
    }

    private fun assigner(vararg regionKeys: String?) =
        RegionalBoundaryAssigner(regionKeys.map { RegionalBoundaryFeature(it, listOf(square)) })
}
