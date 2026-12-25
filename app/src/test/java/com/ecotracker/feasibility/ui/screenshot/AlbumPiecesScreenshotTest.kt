package com.wildlife.feasibility.ui.screenshot

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.core.graphics.drawable.toDrawable
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.Fetcher
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.ui.album.ArtPieces
import com.wildlife.feasibility.ui.album.CardPieces
import com.wildlife.feasibility.ui.album.ControlPieces
import com.wildlife.feasibility.ui.art.SvgAssetPaths
import com.wildlife.feasibility.ui.theme.AlbumTheme
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Before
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

    private val context = ApplicationProvider.getApplicationContext<android.app.Application>()

    @Before
    fun useSampleImages() = Coil.setImageLoader(
        ImageLoader.Builder(context)
            .dispatcher(Dispatchers.Main.immediate)
            .allowHardware(false)
            .components { add(Fetcher.Factory<Uri> { uri, _, _ -> SampleImage(uri.toString()) }) }
            .build(),
    )

    @After
    fun forgetSampleImages() = Coil.reset()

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
        )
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

    private inner class SampleImage(private val url: String) : Fetcher {
        override suspend fun fetch(): DrawableResult {
            val bitmap = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            if ("phylopic" in url) {
                val name = listOf("ibex", "flamingo", "pelican", "turtle")[url.hashCode().mod(4)]
                val shape = SvgAssetPaths.path(context, "poster_animals/$name.svg")!!
                val bounds = shape.getBounds()
                val scale = 500 / maxOf(bounds.width, bounds.height)
                canvas.translate(256 - bounds.center.x * scale, 256 + bounds.center.y * scale)
                canvas.scale(scale, -scale)
                canvas.drawPath(shape.asAndroidPath(), paint)
            } else {
                val hue = url.hashCode().mod(360).toFloat()
                paint.shader = LinearGradient(
                    0f, 0f, 512f, 512f,
                    android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.35f, 0.75f)),
                    android.graphics.Color.HSVToColor(floatArrayOf(hue, 0.6f, 0.4f)),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawPaint(paint)
            }
            return DrawableResult(bitmap.toDrawable(context.resources), isSampled = false, DataSource.MEMORY)
        }
    }
}
