package com.wildlife.feasibility.ui.screenshot

import android.app.Application
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.core.graphics.drawable.toDrawable
import androidx.test.core.app.ApplicationProvider
import coil.Coil
import coil.ImageLoader
import coil.decode.DataSource
import coil.fetch.DrawableResult
import coil.fetch.Fetcher
import com.wildlife.feasibility.ui.art.SvgAssetPaths
import kotlinx.coroutines.Dispatchers
import org.junit.rules.ExternalResource

/** Without internet, bundled animals stand in for the silhouettes and plain colours for the photos. */
class SampleImages : ExternalResource() {
    private val context get() = ApplicationProvider.getApplicationContext<Application>()

    override fun before() = Coil.setImageLoader(
        ImageLoader.Builder(context)
            .dispatcher(Dispatchers.Main.immediate)
            .allowHardware(false)
            .components { add(Fetcher.Factory<Uri> { uri, _, _ -> SampleImage(uri.toString()) }) }
            .build(),
    )

    override fun after() = Coil.reset()

    private inner class SampleImage(private val url: String) : Fetcher {
        override suspend fun fetch(): DrawableResult {
            val bitmap = Bitmap.createBitmap(if ("phylopic" in url) SIDE else SIDE * 3 / 2, SIDE, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            if ("phylopic" in url) {
                val name = listOf("birds", "mammals", "fish", "reptiles")[url.hashCode().mod(4)]
                val shape = SvgAssetPaths.path(context, "taxon-glyphs/$name.svg")!!
                val bounds = shape.getBounds()
                val scale = 0.97f * SIDE / maxOf(bounds.width, bounds.height)
                canvas.translate(SIDE / 2 - bounds.center.x * scale, SIDE / 2 + bounds.center.y * scale)
                canvas.scale(scale, -scale)
                canvas.drawPath(shape.asAndroidPath(), paint)
            } else {
                val hue = url.hashCode().mod(360).toFloat()
                paint.shader = LinearGradient(
                    0f, 0f, SIDE.toFloat(), SIDE.toFloat(),
                    Color.HSVToColor(floatArrayOf(hue, 0.35f, 0.75f)),
                    Color.HSVToColor(floatArrayOf(hue, 0.6f, 0.4f)),
                    Shader.TileMode.CLAMP,
                )
                canvas.drawPaint(paint)
            }
            return DrawableResult(bitmap.toDrawable(context.resources), isSampled = false, DataSource.MEMORY)
        }
    }

    private companion object {
        const val SIDE = 256
    }
}

/** Shows [content] as on a phone in light or dark mode. */
@Composable
fun SystemTheme(dark: Boolean, content: @Composable () -> Unit) {
    val now = LocalConfiguration.current
    val configuration = Configuration(now).apply {
        val night = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
        uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
    }
    CompositionLocalProvider(LocalConfiguration provides configuration, content = content)
}

/**
 * Renders at a larger type scale without changing the layout density.
 *
 * Robolectric's qualifiers cannot express a font scale, so it is provided directly. The
 * device density is left where the qualifier put it: scaling both would shrink the whole
 * page rather than testing what large type does to it.
 */
@Composable
fun ScaledFont(scale: Float, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, scale),
        content = content,
    )
}
