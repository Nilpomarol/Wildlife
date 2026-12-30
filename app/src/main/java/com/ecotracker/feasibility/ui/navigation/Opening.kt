package com.wildlife.feasibility.ui.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination

/**
 * How the main pages open. Pressing the bar changes of tab, and each tab keeps its place. A link to one
 * of them opens it over the page with the link, like any other page, so that Back returns there.
 */
fun NavController.openTab(tab: WildlifeDestination) {
    if (currentDestination?.route == tab.route) return
    // What links have opened over a tab is not part of it.
    while (!isTab()) popBackStack()
    if (currentDestination?.route == tab.route) return
    if (tab == WildlifeDestination.HOME) {
        popBackStack(tab.route, inclusive = false, saveState = true)
        return
    }
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
    // The tab shows the region that was open last.
    currentBackStackEntry?.savedStateHandle?.regionBefore = null
}

/** A link to a main page. From Home it is the same as its tab, because Back from a tab goes to Home. */
fun NavController.openFromLink(page: WildlifeDestination, again: Boolean = false) {
    if (currentDestination?.route == WildlifeDestination.HOME.route) openTab(page)
    else navigate(page.route) { launchSingleTop = !again }
}

/**
 * A link to the page of a region.
 *
 * @param open the region that was open, which opens again when Back returns to the page with the link.
 */
fun NavController.openRegion(regionKey: String, open: String?) {
    val here = currentDestination?.route == WildlifeDestination.REGIONS.route
    // The page that asks which one to open shows it itself. The same goes for touching a link twice.
    if (here && (open == null || open == regionKey)) return
    if (currentDestination?.route != WildlifeDestination.HOME.route) {
        currentBackStackEntry?.savedStateHandle?.regionBefore = open
    }
    openFromLink(WildlifeDestination.REGIONS, again = here)
}

/** The region that was open when a link of this page opened another one. */
var SavedStateHandle.regionBefore: String?
    get() = get(REGION)
    set(value) = set(REGION, value)

private const val REGION = "region_before"

/** Home, or a page just over it that is a tab. */
private fun NavController.isTab(): Boolean {
    val home = WildlifeDestination.HOME.route
    val route = currentDestination?.route
    return route == null || route == home ||
        previousBackStackEntry?.destination?.route == home && WildlifeDestination.entries.any { it.route == route }
}
