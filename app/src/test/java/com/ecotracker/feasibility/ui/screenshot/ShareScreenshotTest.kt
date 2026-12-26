package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.screens.capture.CaptureActions
import com.wildlife.feasibility.ui.screens.capture.CaptureProblem
import com.wildlife.feasibility.ui.screens.capture.CaptureScreen
import com.wildlife.feasibility.ui.screens.capture.CaptureUiState
import com.wildlife.feasibility.ui.screens.capture.SharedPhotoUi
import com.wildlife.feasibility.ui.screens.capture.missing
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pictures of the page for sharing photos, in `app/build/screenshots/share-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ShareScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    private val photos = List(3) {
        SharedPhotoUi("content://photos/$it", LocalDateTime.of(2026, 12, 24, 10, 42 + it), hasLocation = true)
    }
    private val bare = photos.map { it.copy(takenAt = null, hasLocation = false) }

    private val states = mapOf(
        "start" to CaptureUiState(),
        "no-account" to CaptureUiState(accountLinked = false),
        "opening" to CaptureUiState(opening = true),
        "one" to CaptureUiState(photos.take(1)),
        "two" to CaptureUiState(photos.take(2)),
        "ready" to CaptureUiState(photos),
        "missing" to CaptureUiState(bare, accountLinked = false, problem = CaptureProblem.NOT_OPENED),
        "again" to CaptureUiState(problem = CaptureProblem.CHOOSE_AGAIN),
        "not-installed" to CaptureUiState(photos, notInstalled = true),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1150dp-xhdpi")
    fun phone() = capture("", states.keys, themes = listOf(false, true))

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h1100dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", listOf("no-account", "missing", "not-installed"))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2300dp-xhdpi", fontScale = 1.8f)
    fun veryLargeText() = capture("-very-large", listOf("no-account", "missing", "not-installed"))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", listOf("start", "ready", "not-installed"))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun everyButtonDoesItsPart() {
        val done = mutableListOf<String>()
        var state by mutableStateOf(CaptureUiState(accountLinked = false))
        val actions = CaptureActions(
            onChoose = { done += "choose" }, onRemove = { done += "remove $it" }, onShare = { done += "share" },
            onLink = { done += "link" }, onInstall = { done += "install" }, onWebsite = { done += "website" },
        )
        composeRule.setContent { CaptureScreen(state, actions) }
        fun press(text: String) {
            composeRule.onNode(hasScrollAction()).performScrollToNode(hasText(text))
            composeRule.onNodeWithText(text).performClick()
        }
        press("Tria les fotos")
        press("Enllaça")

        state = CaptureUiState(photos)
        composeRule.onNodeWithContentDescription("Treu la foto 2").performClick()
        press("Continua a iNaturalist")
        press("Afegeix fotos")

        state = CaptureUiState(photos, notInstalled = true)
        composeRule.onNodeWithText("Instal·la l’app").performClick()
        composeRule.onNodeWithText("Fes servir el web").performClick()
        assertEquals(
            listOf("choose", "link", "remove content://photos/1", "share", "choose", "install", "website"), done,
        )
    }

    @Test
    @Config(sdk = [34])
    fun onePhotoWithDateAndPlaceIsEnough() {
        assertNull(missing(emptyList()))
        assertNull(missing(bare + photos.first()))
        assertEquals(R.string.share_missing_both, missing(bare))
        assertEquals(R.string.share_missing_date, missing(bare + bare.first().copy(hasLocation = true)))
        assertEquals(R.string.share_missing_location, missing(bare + photos.first().copy(hasLocation = false)))
    }

    private fun capture(
        suffix: String, names: Collection<String>, themes: List<Boolean> = listOf(false),
    ) {
        var shown by mutableStateOf(names.first() to false)
        composeRule.setContent {
            key(shown) {
                SystemTheme(dark = shown.second) { CaptureScreen(states.getValue(shown.first), CaptureActions()) }
            }
        }
        for (name in names) for (dark in themes) {
            shown = name to dark
            composeRule.waitForIdle()
            // A sheet is a window of its own, over the page.
            composeRule.onAllNodes(isRoot()).onLast()
                .captureRoboImage("build/screenshots/share-$name${if (dark) "-dark" else ""}$suffix.png")
        }
    }
}
