package com.wildlife.feasibility

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MainActivityLifecyclePolicyTest {
    @Test
    fun `species detail return suppresses exactly one resume projection refresh`() {
        val gate = ResumeProjectionRefreshGate()

        gate.suppressNextRefresh()

        assertFalse(gate.consumeShouldRefresh())
        assertTrue(gate.consumeShouldRefresh())
    }
}
