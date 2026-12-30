package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.screens.capture.CaptureActions
import com.wildlife.feasibility.ui.screens.capture.CaptureProblem
import com.wildlife.feasibility.ui.screens.capture.CaptureScreen
import com.wildlife.feasibility.ui.screens.capture.CaptureUiState
import com.wildlife.feasibility.ui.screens.capture.SharedPhotoUi
import com.wildlife.feasibility.ui.screens.capture.doubt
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
        SharedPhotoUi("content://photos/$it", LocalDateTime.of(2026, 12, 24, 10, 42 + it), 41.47, 2.08)
    }
    private val bare = photos.map { it.copy(takenAt = null, latitude = null, longitude = null) }

    private val states = mapOf(
        "start" to CaptureUiState(),
        "no-account" to CaptureUiState(accountLinked = false, locationAllowed = false),
        "opening" to CaptureUiState(opening = 3),
        "opening-more" to CaptureUiState(photos.take(1), opening = 2, place = TOWN),
        "one" to CaptureUiState(photos.take(1), place = TOWN),
        "two" to CaptureUiState(photos.take(2)),
        "many" to CaptureUiState(List(9) { photos[0].copy(uri = "content://photos/$it") }, place = TOWN),
        "doubt" to CaptureUiState(listOf(photos[0], photos[1].copy(latitude = 41.6)), place = TOWN),
        "hidden" to CaptureUiState(photos.map { it.copy(latitude = null, longitude = null) }, locationAllowed = false),
        "ready" to CaptureUiState(photos, place = TOWN),
        "missing" to CaptureUiState(bare, accountLinked = false, problem = CaptureProblem.NOT_OPENED),
        "again" to CaptureUiState(problem = CaptureProblem.CHOOSE_AGAIN),
        "not-installed" to CaptureUiState(photos, notInstalled = true),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun phone() = capture("", states.keys, themes = listOf(false, true))

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h640dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", listOf("no-account", "ready", "missing", "hidden", "not-installed"))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2300dp-xhdpi", fontScale = 1.8f)
    fun veryLargeText() = capture("-very-large", listOf("no-account", "ready", "missing", "hidden", "not-installed"))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", listOf("start", "ready", "missing", "not-installed"))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun everyButtonDoesItsPart() {
        val done = mutableListOf<String>()
        var state by mutableStateOf(CaptureUiState(accountLinked = false))
        val actions = CaptureActions(
            onChoose = { done += "choose" }, onRemove = { done += "remove $it" }, onShare = { done += "share" },
            onFirst = { done += "first $it" }, onAllowLocation = { done += "allow" },
            onLink = { done += "link" }, onInstall = { done += "install" }, onWebsite = { done += "website" },
        )
        composeRule.setContent { CaptureScreen(state, actions) }
        fun press(text: String, scrolls: Boolean = false) =
            composeRule.onNode(hasText(text) and hasClickAction()).run { if (scrolls) performScrollTo() else this }.performClick()
        press("Tria les fotos")
        press("Enllaça", scrolls = true)

        state = CaptureUiState(photos)
        composeRule.onNodeWithContentDescription("Treu la foto 2").performClick()
        composeRule.onNodeWithText("Primera").assertExists()
        composeRule.onNodeWithContentDescription("Mostra la foto 3").performClick()
        press("Posa-la primera", scrolls = true)
        press("Continua a iNaturalist")
        press("Afegeix fotos", scrolls = true)

        state = CaptureUiState(photos.map { it.copy(latitude = null) }, locationAllowed = false)
        press("Permet-ho", scrolls = true)

        state = CaptureUiState(photos, notInstalled = true)
        composeRule.onNodeWithText("Instal·la l’app").performClick()
        composeRule.onNodeWithText("Fes servir el web").performClick()
        assertEquals(
            listOf(
                "choose", "link", "remove content://photos/1", "first content://photos/2", "share", "choose", "allow", "install", "website",
            ),
            done,
        )
    }

    @Test
    @Config(sdk = [34])
    fun photosOfOtherDaysOrPlacesMayBeOfOtherAnimals() {
        assertNull(doubt(emptyList()))
        assertNull(doubt(photos + bare))
        assertEquals(R.string.share_other_days, doubt(photos + photos.first().copy(takenAt = LocalDateTime.of(2026, 12, 25, 10, 42))))
        assertEquals(R.string.share_other_places, doubt(photos + photos.first().copy(latitude = 41.49)))
        assertNull("a few steps", doubt(photos + photos.first().copy(latitude = 41.472)))
    }

    private companion object {
        const val TOWN = "Sant Cugat del Vallès"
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
                .capturePage("build/screenshots/share-$name${if (dark) "-dark" else ""}$suffix.png")
        }
    }
}
