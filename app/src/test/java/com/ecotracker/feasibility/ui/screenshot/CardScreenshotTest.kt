package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.screens.profile.AwardsScreen
import com.wildlife.feasibility.ui.screens.profile.ProfileScreen
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.screens.records.records
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pictures of the profile and the awards with invented sightings, in `app/build/screenshots/card-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CardScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()

    private fun state(sightings: List<Observation>, login: String? = "ocell"): RecordsUiState {
        val newestFirst = sightings.sortedByDescending(Observation::observedOn)
        val progress = calculateProgress(newestFirst, content)
        return RecordsUiState(
            loading = false, login = login, downloaded = true, today = LocalDate.of(2026, 12, 26),
            rank = Rank.of(progress.level.key), rankProgress = progress.levelFraction, progress = progress,
            records = records(
                Snapshot(null, newestFirst, content, progress), catalogue,
                placeNames = mapOf("41.40,2.20" to PlaceName("41.40,2.20", "ca", "Sant Cugat del Vallès", null, null, null)),
            ),
        )
    }

    /** One of every [step] species of a region, on days spread over three years. */
    private fun seen(region: String, place: Long, step: Int, firstId: Long, extra: Set<Long> = emptySet()): List<Observation> {
        val taxa = catalogue.taxa(region).map { it.taxonId }
        return (taxa.filterIndexed { i, _ -> i % step == 0 } + extra).distinct().mapIndexed { i, taxonId ->
            testObservation(firstId + i, taxonId, place).copy(
                observedOn = LocalDate.of(2024, 1, 5).plusDays(i * 1080L / (taxa.size / step + extra.size)).toString(),
                latitude = 41.4, longitude = 2.2, photoUrl = "https://photos.test/${firstId + i}/medium.jpg",
            )
        }
    }

    private val icons = content.guides.first { it.regionKey == "mediterranean_europe" }.icons
    private val full by lazy { state(seen("mediterranean_europe", SPAIN, 12, 1, icons) + seen("east_africa", KENYA, 40, 1_000)) }
    private val few by lazy { state(seen("mediterranean_europe", SPAIN, 200, 1)) }
    private val explorer by lazy { state(seen("mediterranean_europe", SPAIN, 100, 1)) }
    private val none by lazy { state(emptyList()) }

    private class Shot(val name: String, val content: @Composable () -> Unit)

    private fun profile(name: String, title: Rank? = null, state: () -> RecordsUiState) =
        Shot(name) { state().let { ProfileScreen(it, title ?: it.rank, RecordsActions()) } }

    private val main = listOf(
        profile("profile", Rank.Naturalist) { full }, Shot("awards") { AwardsScreen(full, RecordsActions()) },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2100dp-xhdpi")
    fun phone() = capture("", main + profile("explorer") { explorer })

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun others() = capture(
        "",
        listOf(
            profile("none") { none }, profile("not-linked") { none.copy(login = null) }, profile("few") { few },
            profile("loading") { RecordsUiState() }, profile("failed") { RecordsUiState(loading = false, failed = true) },
            Shot("awards-none") { AwardsScreen(none, RecordsActions()) },
        ),
        themes = listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h2100dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", main, themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h4800dp-xhdpi")
    fun veryLargeText() = capture("-very-large", main, 1.8f, listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", main, themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun everythingLeadsSomewhere() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            ProfileScreen(
                full, full.rank,
                RecordsActions(
                    onSettings = { opened += "settings" }, onBack = { opened += "back" }, onPlaces = { opened += "places" },
                    onAwards = { opened += "awards" }, onRegion = { opened += it }, onGoal = { opened += "goal" },
                ),
            )
        }
        val page = composeRule.onAllNodes(hasScrollToIndexAction()).onFirst()
        composeRule.onNodeWithContentDescription("Configuració").performClick()
        composeRule.onNodeWithContentDescription("Enrere").performClick()
        page.performScrollToNode(hasText("països"))
        composeRule.onNodeWithText("països").performClick()
        composeRule.onNodeWithText("espècies").assertHasNoClickAction()
        page.performScrollToNode(hasText("El teu objectiu"))
        composeRule.onNodeWithText("Totes").performClick()
        page.performScrollToNode(hasText("Pàgina d’icones"))
        composeRule.onNodeWithText(" de ${full.records!!.awards.size}", substring = true).performClick()
        composeRule.onAllNodesWithText("Pàgina d’icones").onFirst().performClick()
        page.performScrollToNode(hasText("D’on ve l’experiència"))
        assertEquals(listOf("settings", "back", "places", "goal", "awards", "mediterranean_europe"), opened)
    }

    private fun capture(suffix: String, shots: List<Shot>, fontScale: Float = 1f, themes: List<Boolean> = listOf(false, true)) {
        var shown by mutableStateOf(shots.first() to false)
        composeRule.setContent {
            key(shown) { ScaledFont(fontScale) { SystemTheme(dark = shown.second) { shown.first.content() } } }
        }
        for (shot in shots) for (dark in themes) {
            shown = shot to dark
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage("build/screenshots/card-${shot.name}${if (dark) "-dark" else ""}$suffix.png")
        }
    }

    private companion object {
        const val SPAIN = 6774L
        const val KENYA = 7042L
    }
}
