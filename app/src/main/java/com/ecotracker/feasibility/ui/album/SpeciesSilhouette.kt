package com.wildlife.feasibility.ui.album

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Dimension
import coil.size.Size
import coil.transform.Transformation
import com.wildlife.feasibility.data.SpeciesImages
import com.wildlife.feasibility.ui.art.SvgOrigin
import com.wildlife.feasibility.ui.art.rememberSvgAssetPath
import com.wildlife.feasibility.ui.art.withFittedPath
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import kotlin.math.roundToInt

/** @param exact true when the drawing is of that very species, not of a relative. */
data class Silhouette(val url: String, val exact: Boolean)

/** The closest silhouette the catalogue has. */
fun SpeciesImages.silhouette(): Silhouette? =
    silhouettes.firstOrNull()?.let { Silhouette(it.thumbnailUrl, exact = it.shownRank == "species") }

/**
 * The shape of an animal. An exact one is solid and any other is pale with an outline. Without one,
 * or if it is not on the phone, it is the pale drawing of its [group]. It is never empty.
 *
 * It says nothing to screen readers: whatever contains it says whether the species is found.
 */
@Composable
fun SpeciesSilhouette(
    silhouette: Silhouette?,
    group: String,
    modifier: Modifier = Modifier,
    color: Color = AlbumTheme.colors.silhouette,
) {
    var failed by remember(silhouette?.url) { mutableStateOf(false) }
    if (silhouette == null || failed) {
        GroupSilhouette(group, modifier, color)
        return
    }
    val outline = with(LocalDensity.current) { AlbumDimens.SilhouetteOutline.toPx() }
    val context = LocalContext.current
    AsyncImage(
        model = remember(silhouette, outline) {
            ImageRequest.Builder(context)
                .data(silhouette.url)
                .apply { if (!silhouette.exact) transformations(PaleShape(outline)) }
                .build()
        },
        contentDescription = null,
        modifier = modifier,
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(color),
        onError = { failed = true },
    )
}

@Composable
private fun GroupSilhouette(group: String, modifier: Modifier, color: Color) {
    val path = rememberSvgAssetPath("taxon-glyphs/$group.svg")
    Canvas(modifier) {
        withFittedPath(path, SvgOrigin.POTRACE) { shape, scale ->
            drawPath(shape, color, alpha = PALE)
            // The line is twice as wide because only its inner half is drawn.
            clipPath(shape) {
                drawPath(shape, color, style = Stroke(2 * AlbumDimens.SilhouetteOutline.toPx() / scale))
            }
        }
    }
}

/** Makes a solid shape pale, with an outline of [outlinePx] on the screen along its inner edge. */
internal class PaleShape(private val outlinePx: Float) : Transformation {
    override val cacheKey = "pale-shape-$outlinePx"

    override suspend fun transform(input: Bitmap, size: Size): Bitmap {
        val width = input.width
        val height = input.height
        val shown = minOf(size.width.scaleOf(width), size.height.scaleOf(height))
        val line = (outlinePx / shown).roundToInt().coerceAtLeast(1)
        val pixels = IntArray(width * height)
        input.getPixels(pixels, 0, width, 0, 0, width, height)
        val solid = IntArray(pixels.size) { pixels[it] ushr 24 }
        val inside = shrink(solid, width, height, line)
        for (i in pixels.indices) {
            val edge = solid[i] - inside[i]
            val alpha = edge + PALE * solid[i] * (255 - edge) / 255
            pixels[i] = (alpha.roundToInt() shl 24) or 0xFFFFFF
        }
        return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888)
    }

    private fun Dimension.scaleOf(pixels: Int): Float =
        if (this is Dimension.Pixels) px.toFloat() / pixels else 1f
}

/** The part of the shape that is at least [line] pixels away from its edge. */
private fun shrink(alpha: IntArray, width: Int, height: Int, line: Int): IntArray {
    val rows = IntArray(alpha.size)
    for (y in 0 until height) for (x in 0 until width) {
        rows[y * width + x] = if (x < line || x + line >= width) 0 else {
            (-line..line).minOf { alpha[y * width + x + it] }
        }
    }
    return IntArray(alpha.size) { i ->
        val y = i / width
        if (y < line || y + line >= height) 0 else (-line..line).minOf { rows[i + it * width] }
    }
}

private const val PALE = 0.26f
