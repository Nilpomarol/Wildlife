package com.wildlife.feasibility.ui.screenshot

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.data.SpeciesImage
import com.wildlife.feasibility.ui.screens.account.AccountLinkScreen
import com.wildlife.feasibility.ui.screens.account.AccountLinkUiState
import com.wildlife.feasibility.ui.screens.speciesdetail.SpeciesDetailObservation
import com.wildlife.feasibility.ui.screens.speciesdetail.SpeciesDetailScreen
import com.wildlife.feasibility.ui.screens.speciesdetail.SpeciesDetailUiState
import com.wildlife.feasibility.ui.screens.speciesdetail.SpeciesRegionalContext
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Output lands in `app/build/screenshots/species-*.png` and `account-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpeciesAndAccountScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h1400dp-xhdpi")
    fun species() {
        val image = File.createTempFile("photo", ".png").apply {
            val bitmap = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).drawColor(Color.rgb(90, 110, 80))
            outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        val photo = SpeciesImage(
            // Coil reads a Windows drive letter as part of the path.
            url = "file://${image.invariantSeparatorsPath.substringAfter(':')}", author = "Open photographer", licence = "cc-by-sa",
            sourceUrl = "https://example.test",
        )
        val seen = SpeciesDetailObservation("one", 1_755_300_000_000, "research", null)
        val robin = SpeciesDetailUiState(
            taxonId = 1, commonName = "European robin", scientificName = "Erithacus rubecula",
            taxonGroup = "Birds", familyName = "Muscicapidae", conservationStatus = "lc",
            aboutSummary = "A small bird found across Europe.", referencePhoto = photo,
            fallbackSilhouetteGroup = "birds", observations = listOf(seen, seen.copy("two", null)),
            regionalContext = SpeciesRegionalContext(
                "Mediterranean Europe", EncounterRarity.COMMON, setOf("essentials"),
            ),
        )
        val snail = SpeciesDetailUiState(
            taxonId = 2, commonName = "Garden snail", scientificName = "Cornu aspersum",
            taxonGroup = "Molluscs", observations = listOf(seen),
        )
        capture(
            "species-1-guide" to { Species(robin) },
            "species-2-guide-not-seen" to {
                Species(robin.copy(observations = emptyList(), referencePhoto = null))
            },
            "species-3-outside-guide-offline" to {
                Species(
                    snail.copy(
                        updateMessage =
                            "iNaturalist could not be reached, so some information may be missing.",
                    ),
                )
            },
            "species-4-outside-guide" to {
                Species(
                    snail.copy(
                        familyName = "Helicidae", referencePhoto = photo.copy(licence = "cc0"),
                        aboutSummary = "A land snail known from gardens.",
                        wikipediaUrl = "https://example.test",
                    ),
                )
            },
            "species-5-error" to {
                Species(snail.copy(errorMessage = "Species details could not be read."))
            },
            "species-6-large-text" to { LargeText { Species(robin) } },
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
    fun account() = capture(
        "account-1-start" to { Link(AccountLinkUiState()) },
        "account-2-not-found" to {
            Link(
                AccountLinkUiState(
                    username = "naturalsit",
                    message = "iNaturalist has no user called “naturalsit”. Check the spelling and try again.",
                ),
            )
        },
        "account-3-linked" to { Link(AccountLinkUiState(account = Account(42, "naturalist"))) },
        "account-4-large-text" to { LargeText { Link(AccountLinkUiState()) } },
    )

    /** An image that cannot be loaded gives way to the next, and can be tried again. */
    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
    fun missingPhoto() {
        composeRule.setContent {
            StillTheme {
                Species(
                    SpeciesDetailUiState(
                        taxonId = 1, commonName = "European robin", fallbackSilhouetteGroup = "birds",
                        referencePhoto = SpeciesImage(
                            url = "file:///missing.jpg", author = "Someone", licence = "cc0",
                            sourceUrl = null,
                        ),
                    ),
                )
            }
        }
        composeRule.waitUntil(10_000) {
            runCatching { composeRule.onNodeWithText("Try again").assertExists() }.isSuccess
        }
        composeRule.onNodeWithText("Reference photo").assertDoesNotExist()
        composeRule.onRoot().captureRoboImage("build/screenshots/species-7-photo-failed.png")
    }

    private fun capture(vararg scenes: Pair<String, @Composable () -> Unit>) {
        var scene by mutableStateOf(scenes.first().second)
        composeRule.setContent { StillTheme { scene() } }
        scenes.forEach { (name, content) ->
            scene = content
            composeRule.waitForIdle()
            Thread.sleep(300) // Coil loads the local test photo in the background.
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage("build/screenshots/$name.png")
        }
    }

    @Composable
    private fun Species(state: SpeciesDetailUiState) = SpeciesDetailScreen(
        state = state,
        onBack = {}, onOpenTaxon = {}, onOpenObservation = {}, onSeeAllObservations = {},
        onOpenUrl = {}, onRetry = {}, onRetryObservationDensity = {},
    )

    @Composable
    private fun Link(state: AccountLinkUiState) = AccountLinkScreen(
        state = state,
        onBack = {}, onUsernameChange = {}, onLink = {}, onDone = {}, onOpenPublicProfile = {},
        onUnlink = {},
    )

    @Composable
    private fun LargeText(content: @Composable () -> Unit) = CompositionLocalProvider(
        LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f), content,
    )
}
