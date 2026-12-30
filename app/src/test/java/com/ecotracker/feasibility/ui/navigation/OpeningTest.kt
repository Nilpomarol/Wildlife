package com.wildlife.feasibility.ui.navigation

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.ui.navigation.WildlifeDestination.ANIMALS
import com.wildlife.feasibility.ui.navigation.WildlifeDestination.HOME
import com.wildlife.feasibility.ui.navigation.WildlifeDestination.NEARBY
import com.wildlife.feasibility.ui.navigation.WildlifeDestination.REGIONS
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OpeningTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var nav: NavHostController

    @Before
    fun open() = compose.setContent {
        nav = rememberNavController()
        NavHost(nav, HOME.route) {
            WildlifeDestination.entries.forEach { composable(it.route) {} }
            composable("species") {}
            composable("profile") {}
            composable("map") {}
        }
    }

    @Test
    fun `Back from a link returns to the page with the link`() {
        go { openTab(ANIMALS) }
        go { navigate("species") }
        go { openRegion("caribbean", "east_africa") }

        assertEquals(listOf(REGIONS.route, "species", ANIMALS.route, HOME.route), wayBack())
    }

    @Test
    fun `Back from the profile's map returns to the profile`() {
        go { navigate("profile") }
        go { openFromLink(ANIMALS) }
        // The same link touched twice.
        go { openFromLink(ANIMALS) }

        assertEquals(listOf(ANIMALS.route, "profile", HOME.route), wayBack())
    }

    @Test
    fun `Back goes through the regions that were opened, each as it was`() {
        go { openTab(REGIONS) }
        go { navigate("map") }
        go { openRegion("caribbean", "east_africa") }
        go { openRegion("caribbean", "caribbean") }
        go { navigate("map") }
        go { openRegion("east_africa", "caribbean") }

        go { popBackStack() }
        assertEquals("caribbean", nav.currentBackStackEntry!!.savedStateHandle.regionBefore)
        go { popBackStack() }
        go { popBackStack() }
        assertEquals("map", at())
        assertEquals("east_africa", nav.currentBackStackEntry!!.savedStateHandle.regionBefore)
        assertEquals(listOf("map", REGIONS.route, HOME.route), wayBack())
    }

    @Test
    fun `choosing the first region does not leave a page without one`() {
        go { openTab(REGIONS) }
        go { openRegion("caribbean", null) }

        assertEquals(listOf(REGIONS.route, HOME.route), wayBack())
    }

    @Test
    fun `a tab comes back as it was, without what links opened over it`() {
        go { openTab(ANIMALS) }
        go { currentBackStackEntry!!.savedStateHandle["place"] = 7 }
        go { navigate("species") }
        go { openRegion("caribbean", "east_africa") }
        go { openTab(NEARBY) }
        assertEquals(NEARBY.route, at())

        go { openTab(ANIMALS) }
        assertEquals(ANIMALS.route, at())
        assertEquals(7, nav.currentBackStackEntry!!.savedStateHandle.get<Int>("place"))
        assertEquals(listOf(ANIMALS.route, HOME.route), wayBack())
    }

    @Test
    fun `the Home button goes to Home from everywhere, and the tabs still keep their place`() {
        go { openFromLink(ANIMALS) }
        go { currentBackStackEntry!!.savedStateHandle["place"] = 7 }
        go { openTab(HOME) }
        assertEquals(HOME.route, at())

        go { openTab(NEARBY) }
        go { openTab(HOME) }
        go { navigate("profile") }
        go { openFromLink(REGIONS) }
        go { openTab(HOME) }
        assertEquals(listOf(HOME.route), wayBack())

        go { openTab(ANIMALS) }
        assertEquals(7, nav.currentBackStackEntry!!.savedStateHandle.get<Int>("place"))
    }

    private fun go(step: NavHostController.() -> Unit) {
        compose.runOnIdle { nav.step() }
        compose.waitForIdle()
    }

    private fun at() = nav.currentDestination?.route

    /** The open page and those that Back goes through. */
    private fun wayBack(): List<String?> = buildList {
        add(at())
        while (nav.previousBackStackEntry != null) {
            go { popBackStack() }
            add(at())
        }
    }
}
