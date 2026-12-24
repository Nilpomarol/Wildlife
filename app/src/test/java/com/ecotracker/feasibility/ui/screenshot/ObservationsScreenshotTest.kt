package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.VerifiedAccount
import com.wildlife.feasibility.ui.screens.observations.ObservationsScreen
import com.wildlife.feasibility.ui.screens.observations.ObservationsUiState
import com.wildlife.feasibility.ui.screens.observations.PublicObservationUi
import com.wildlife.feasibility.ui.screens.observations.RegionalContextUi
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the observation ledger across the states that change its shape.
 *
 * Output lands in `app/build/screenshots/observations-*.png`.
 *
 * Photo URLs are deliberately absent: Coil cannot reach the network under Robolectric, so
 * every plate renders its empty-specimen fallback — which is the branch worth reviewing
 * anyway.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ObservationsScreenshotTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
    fun phoneViewport() = captureAll(suffix = "")

    /** Tall viewport, so the whole ledger is visible in one image. */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h1800dp-xhdpi")
    fun fullPage() = captureAll(suffix = "-full")

    /** The largest supported type, where the tallies are under most pressure. */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h1800dp-xhdpi")
    fun largeFont() {
        composeRule.setContent {
            StillTheme {
                ScaledFont(1.5f) { Ledger(ObservationsScenarios.busy) }
            }
        }
        composeRule.waitForIdle()
        composeRule.onRoot().captureRoboImage("build/screenshots/observations-busy-large-font.png")
    }

    private fun captureAll(suffix: String) {
        var scenario by mutableStateOf(ObservationsScenarios.all.first())
        composeRule.setContent {
            StillTheme { Ledger(scenario.second) }
        }
        ObservationsScenarios.all.forEach { next ->
            scenario = next
            composeRule.waitForIdle()
            composeRule.onRoot()
                .captureRoboImage("build/screenshots/observations-${next.first}$suffix.png")
        }
    }
}

/**
 * The screen with every callback inert. The captures are about what the ledger *says*, so
 * nothing here needs to do anything when pressed.
 */
@Composable
private fun Ledger(state: ObservationsUiState) {
    ObservationsScreen(
        state = state,
        onBack = null,
        onSync = {},
        onOpenObservation = {},
    )
}

/** Saturday 23 August 2025, so nothing in the ledger drifts with the calendar. */
private const val FIXED_MS = 1_755_907_200_000L

private object ObservationsScenarios {

    private val account = VerifiedAccount(1L, "ranger", FIXED_MS)

    private fun record(uuid: String, label: String, grade: String, region: RegionalContextUi?) =
        PublicObservationUi(
            uuid = uuid,
            taxonId = if (label == "Unidentified") null else 42,
            label = label,
            observedAtMs = FIXED_MS,
            qualityGrade = grade,
            photoUrl = null,
            location = null,
            place = "Delta de l'Ebre",
            regionalContext = region,
        )

    val busy = ObservationsUiState(
        account = account,
        publicObservations = listOf(
            record("a", "Common kingfisher", "research", RegionalContextUi("Region · Mediterranean Europe", true)),
            record("b", "Eurasian jay", "needs_id", RegionalContextUi("Not counted · Region uncertain", false)),
            record("c", "Unidentified", "needs_id", null),
        ),
    )

    val all = listOf(
        "1-unlinked" to ObservationsUiState(),
        "2-empty" to ObservationsUiState(account = account),
        "3-busy" to busy,
        "4-error" to busy.copy(message = "Could not check iNaturalist: try again later"),
        "5-species" to busy.copy(
            taxonFilter = 42, publicObservations = busy.publicObservations.take(1),
        ),
    )
}
