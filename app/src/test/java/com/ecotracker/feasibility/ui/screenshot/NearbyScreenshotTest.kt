package com.wildlife.feasibility.ui.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.wildlife.feasibility.CachedNearbyDiscovery
import com.wildlife.feasibility.NearbySpecies
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.navigation.WildlifeBar
import com.wildlife.feasibility.ui.navigation.WildlifeDestination
import com.wildlife.feasibility.ui.navigation.barRoom
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.nearby.NearbyActions
import com.wildlife.feasibility.ui.screens.nearby.NearbyProblem
import com.wildlife.feasibility.ui.screens.nearby.NearbyScreen
import com.wildlife.feasibility.ui.screens.nearby.NearbyUiState
import com.wildlife.feasibility.ui.screens.nearby.nearbyResults
import com.wildlife.feasibility.ui.screens.records.goal
import com.wildlife.feasibility.ui.theme.AlbumTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pictures of Nearby under the bar, with invented reports, in `app/build/screenshots/nearby-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class NearbyScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())

    private val full by lazy {
        val content = catalogue.gameContent()
        val taxa = catalogue.taxa("mediterranean_europe").map { it.taxonId }
        val seen = taxa.filter { it % 7 == 0L }.map { testObservation(it, it, 6774).copy(photoUrl = "https://photos.test/$it.jpg") }
        val albums = albums(Snapshot(null, seen, content, calculateProgress(seen, content)), catalogue)
        val reported = (taxa.filterIndexed { i, _ -> i % 40 == 3 } + taxa.filter { it % 7 == 0L }.take(5))
            .mapIndexed { i, id -> NearbySpecies(id, null, "", null, 900 / (i + 1)) }
        val answer = CachedNearbyDiscovery(41.39, 2.17, 25, 12, 1_766_100_000_000, reported, "mediterranean_europe", "Barcelona")
        val goal = goal(albums, "mediterranean_europe", null)!!
        val inGoal = goal.missing.take(2).mapIndexed { i, it -> NearbySpecies(it.taxonId, null, "", null, 6 - i) }
        NearbyUiState(
            loading = false,
            results = nearbyResults(answer.copy(species = reported + inGoal), albums.first(), goal, catalogue.images),
        )
    }
    private val nothing get() = full.copy(results = full.results!!.copy(toFind = emptyList()))
    private val before = NearbyUiState(loading = false)

    @Composable
    private fun Page(state: NearbyUiState, actions: NearbyActions = NearbyActions(), onTab: (WildlifeDestination) -> Unit = {}, onCapture: () -> Unit = {}) =
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.padding(barRoom())) { NearbyScreen(state, actions, RankLevel(Rank.Naturalist), 0.4f) }
            AlbumTheme(null) { WildlifeBar(WildlifeDestination.NEARBY, onTab, onCapture, Modifier.align(Alignment.BottomCenter)) }
        }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun states() = capture(
        "",
        mapOf(
            "full" to full,
            "old" to full.copy(problem = NearbyProblem.CONNECTION),
            "nothing-new" to nothing,
            "none" to full.copy(results = full.results!!.copy(toFind = emptyList(), found = emptyList(), radiusKm = 50)),
            "first" to before,
            "searching" to before.copy(searching = true),
            "denied" to before.copy(problem = NearbyProblem.DENIED),
            "no-album" to before.copy(problem = NearbyProblem.NO_ALBUM),
            "offline" to before.copy(problem = NearbyProblem.CONNECTION),
        ),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2600dp-xhdpi")
    fun wholePage() = capture("-whole", mapOf("full" to full))

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h740dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", mapOf("full" to full, "first" to before))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w360dp-h1500dp-xhdpi")
    fun veryLargeText() = capture("-very-large", mapOf("full" to full, "old" to full.copy(problem = NearbyProblem.DENIED)), 1.8f)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", mapOf("full" to full, "first" to before))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theBarOpensItsPagesAndTheCamera() {
        val opened = mutableListOf<String>()
        composeRule.setContent { Page(before, onTab = { opened += it.route }, onCapture = { opened += "camera" }) }
        listOf("Inici", "Animals", "Regions").forEach { composeRule.onNodeWithText(it, useUnmergedTree = true).performClick() }
        val add = composeRule.onNodeWithContentDescription("Afegeix una observació").assertHeightIsAtLeast(48.dp).performClick()
        assertEquals(listOf("home", "animals", "collection", "camera"), opened)
        val screen = composeRule.onRoot().fetchSemanticsNode().boundsInRoot
        assertEquals("in the centre", screen.center.x, add.fetchSemanticsNode().boundsInRoot.center.x, 1f)
        composeRule.onNode(androidx.compose.ui.test.isSelected()).assertIsSelected()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theMenuChangesTheDistanceAndSearchesAgain() {
        val searched = mutableListOf<Int?>()
        composeRule.setContent { Page(full, NearbyActions(onSearch = { searched += it })) }
        fun choose(text: String) {
            composeRule.onNodeWithContentDescription("Distància i cerca").performClick()
            composeRule.waitForIdle()
            if (searched.isEmpty()) captureScreenRoboImage("build/screenshots/nearby-menu.png")
            composeRule.onNodeWithText(text).performClick()
        }
        choose("10\u00A0km")
        choose("25\u00A0km")
        choose("Torna a buscar")
        assertEquals("the distance it has is not searched again", listOf<Int?>(10, 25), searched)
    }

    private fun capture(suffix: String, states: Map<String, NearbyUiState>, fontScale: Float = 1f) {
        var shown by mutableStateOf(states.values.first() to false)
        composeRule.setContent {
            key(shown) { ScaledFont(fontScale) { SystemTheme(dark = shown.second) { Page(shown.first) } } }
        }
        states.forEach { (name, state) ->
            for (dark in listOf(false, true)) {
                shown = state to dark
                composeRule.waitForIdle()
                composeRule.onRoot().capturePage("build/screenshots/nearby-$name${if (dark) "-dark" else ""}$suffix.png")
            }
        }
    }
}
