package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.ui.album.ArtPieces
import com.wildlife.feasibility.ui.album.CardPieces
import com.wildlife.feasibility.ui.album.ControlPieces
import com.wildlife.feasibility.ui.album.ListPieces
import com.wildlife.feasibility.ui.album.readLandShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pictures of every Àlbum piece, in `app/build/screenshots/album-*.png`. Without internet, bundled
 * animals stand in for the silhouettes and plain colours for the photos.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AlbumPiecesScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1900dp-xhdpi")
    fun phone() = capture("")

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h1900dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en")

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2600dp-xhdpi")
    fun largeText() = capture("-large", fontScale = 1.4f)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h3600dp-xhdpi")
    fun veryLargeText() = capture("-very-large", fontScale = 1.8f)

    private fun capture(suffix: String, fontScale: Float = 1f) {
        val pages = listOf<Pair<String, @Composable () -> Unit>>(
            "art" to { ArtPieces() }, "cards" to { CardPieces() }, "controls" to { ControlPieces() },
            "lists" to { ListPieces() },
        )
        readLandShapes(ApplicationProvider.getApplicationContext())
        var shown by mutableStateOf(pages.first() to false)
        composeRule.setContent {
            key(shown) { ScaledFont(fontScale) { AlbumTheme(dark = shown.second) { shown.first.second() } } }
        }
        for (page in pages) for (dark in listOf(false, true)) {
            shown = page to dark
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage(
                "build/screenshots/album-${page.first}-${if (dark) "dark" else "light"}$suffix.png",
            )
        }
    }
}
