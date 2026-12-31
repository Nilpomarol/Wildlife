package com.wildlife.feasibility.ui.album

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.withSaveLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.POSTER_LAYER_SPECIES
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.game.speciesToNextLayer
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import com.wildlife.feasibility.ui.theme.Tones
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * A region's landscape, which takes its colours as species are found. The layers still to come are
 * there in one quiet tone. It covers the space it is given.
 *
 * @param layers how many of the six are reached: see `posterLayers`.
 * @param decorative true when the text next to it already says where the region stands.
 */
@Composable
fun RegionPoster(
    regionKey: String,
    layers: Int,
    modifier: Modifier = Modifier,
    decorative: Boolean = false,
) {
    val context = LocalContext.current
    val toCome = AlbumTheme.colors.toCome
    val description = if (decorative) null else {
        stringResource(R.string.poster_description, regionName(regionKey), layers)
    }
    BoxWithConstraints(
        modifier.fillMaxSize().then(if (description == null) Modifier else Modifier.semantics { contentDescription = description }),
    ) {
        val scale = maxOf(constraints.maxWidth / ART_WIDTH.toFloat(), constraints.maxHeight / ART_HEIGHT.toFloat())
        val sample = if (scale <= 0.25f) 4 else if (scale <= 0.5f) 2 else 1
        val region = regionKey.takeIf { it in LANDSCAPE_REGIONS } ?: AlbumRegions.MEDITERRANEAN
        val key = listOf(region, layers, toCome, sample)
        fun draw() = drawnLandscapes[key] ?: drawLandscape(context, region, layers, toCome, sample).also { drawnLandscapes.put(key, it) }
        val now = LocalInspectionMode.current
        val picture by produceState(if (now) draw() else drawnLandscapes[key], key) { value = withContext(Dispatchers.Default) { draw() } }
        picture?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

/**
 * The whole landscape where the phone is, for a page that has nothing to show yet. It is grey until
 * there is something of the user in it, and then takes its colours from left to right.
 *
 * It changes only the finished picture, so it works with any drawing.
 *
 * @param color how much of it has its colours, from 0 to 1.
 */
@Composable
fun RegionLandscape(modifier: Modifier = Modifier, color: Float = 0f) {
    val shown by animateFloatAsState(color, tween(AlbumMotion.CARD_TURN_MS), label = "color")
    RegionPoster(
        LocalAppRegion.current ?: AlbumRegions.MEDITERRANEAN, layers = 6, modifier.greyUntil { shown }, decorative = true,
    )
}

private fun Modifier.greyUntil(color: () -> Float) = drawWithContent {
    val part = color()
    if (part >= 1f) return@drawWithContent drawContent()
    val whole = Rect(Offset.Zero, size)
    drawIntoCanvas { canvas ->
        canvas.withSaveLayer(whole, Grey) { drawContent() }
        if (part > 0f) {
            canvas.withSaveLayer(whole, Paint()) {
                drawContent()
                val edge = Brush.horizontalGradient(
                    (part - SOFT_EDGE).coerceAtLeast(0f) to Color.Black, (part + SOFT_EDGE).coerceAtMost(1f) to Color.Transparent,
                )
                drawRect(edge, blendMode = BlendMode.DstIn)
            }
        }
    }
}

/** Pale, so that it does not look like a dark day. */
private val Grey = Paint().apply {
    colorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    alpha = 0.45f
}
private const val SOFT_EDGE = 0.03f

/** Says what fills in the next layer. It never shows a percentage. */
@Composable
fun RegionPosterCaption(speciesFound: Int, modifier: Modifier = Modifier) {
    val missing = speciesToNextLayer(speciesFound)
    val text = if (missing == null) stringResource(R.string.poster_complete) else {
        val next = stringArrayResource(R.array.poster_layers)[posterLayers(speciesFound)]
        pluralStringResource(R.plurals.poster_next_layer, missing, missing, next)
    }
    Text(text, modifier, style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
}

/** The region's name, or its key while it has no text of its own. */
@Composable
fun regionName(regionKey: String): String = when (regionKey) {
    AlbumRegions.MEDITERRANEAN -> stringResource(R.string.region_mediterranean_europe)
    AlbumRegions.EAST_AFRICA -> stringResource(R.string.region_east_africa)
    AlbumRegions.CARIBBEAN -> stringResource(R.string.region_caribbean)
    AlbumRegions.TEMPERATE_EUROPE -> stringResource(R.string.region_temperate_europe)
    AlbumRegions.BOREAL_EUROPE -> stringResource(R.string.region_boreal_europe)
    AlbumRegions.EASTERN_EUROPE_STEPPE -> stringResource(R.string.region_eastern_europe_steppe)
    AlbumRegions.SIBERIA_BOREAL_ASIA -> stringResource(R.string.region_siberia_boreal_asia)
    AlbumRegions.MAGHREB_SAHARA -> stringResource(R.string.region_maghreb_sahara)
    AlbumRegions.SAHEL -> stringResource(R.string.region_sahel)
    AlbumRegions.WEST_CENTRAL_TROPICAL_AFRICA -> stringResource(R.string.region_west_central_tropical_africa)
    AlbumRegions.SOUTHERN_AFRICA -> stringResource(R.string.region_southern_africa)
    AlbumRegions.TEMPERATE_EAST_ASIA -> stringResource(R.string.region_temperate_east_asia)
    AlbumRegions.NORTH_AMERICA -> stringResource(R.string.region_temperate_boreal_north_america)
    else -> regionKey
}

/** Where each picture is `assets/landscapes/REGION/1.webp` to `6.webp`, from the sky to the plants in front. */
private const val LANDSCAPES = "landscapes"
private const val ART_WIDTH = 1440
private const val ART_HEIGHT = 600
internal const val LANDSCAPE_RATIO = ART_WIDTH / ART_HEIGHT.toFloat()

/** Where to look, from -1 at the left to 1 at the right, when only a narrow part of it fits. The middle, unless it is here. */
internal val LANDSCAPE_FOCUS = mapOf(
    AlbumRegions.MEDITERRANEAN to 0.17f, AlbumRegions.TEMPERATE_EUROPE to -0.69f,
    AlbumRegions.CARIBBEAN to 0.34f, AlbumRegions.SOUTHERN_AFRICA to 0.2f,
    AlbumRegions.NORTH_AMERICA to -0.5f, AlbumRegions.TEMPERATE_EAST_ASIA to 0.7f,
    AlbumRegions.BOREAL_EUROPE to -0.83f, AlbumRegions.EASTERN_EUROPE_STEPPE to 0.62f,
    AlbumRegions.SIBERIA_BOREAL_ASIA to 0.61f, AlbumRegions.MAGHREB_SAHARA to 0.53f,
    AlbumRegions.SAHEL to -0.61f, AlbumRegions.WEST_CENTRAL_TROPICAL_AFRICA to 0.59f,
)

/** All the layers in one picture, [sample] times smaller than they are stored. The ones still to come keep only their light. */
private fun drawLandscape(context: Context, regionKey: String, layers: Int, toCome: Tones, sample: Int): ImageBitmap {
    val whole = android.graphics.Rect(0, 0, ART_WIDTH / sample, ART_HEIGHT / sample)
    val picture = Bitmap.createBitmap(whole.width(), whole.height(), Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(picture)
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG)
    for (layer in 1..POSTER_LAYER_SPECIES.size) {
        paint.colorFilter = if (layer <= layers) null else ColorFilter.colorMatrix(toCome.matrix()).asAndroidColorFilter()
        val shapes = context.assets.open("$LANDSCAPES/$regionKey/$layer.webp").use { BitmapFactory.decodeStream(it, null, options) }
        canvas.drawBitmap(shapes ?: continue, null, whole, paint)
    }
    return picture.asImageBitmap()
}

private fun Tones.matrix(): ColorMatrix {
    fun row(from: Float, to: Float) = floatArrayOf((to - from) * 0.213f, (to - from) * 0.715f, (to - from) * 0.072f, 0f, from * 255)
    return ColorMatrix(row(dark.red, light.red) + row(dark.green, light.green) + row(dark.blue, light.blue) + floatArrayOf(0f, 0f, 0f, 1f, 0f))
}

/** The ones that were drawn last, by their size in kilobytes. */
private val drawnLandscapes = object : LruCache<List<Any>, ImageBitmap>(16 * 1024) {
    override fun sizeOf(key: List<Any>, value: ImageBitmap) = value.width * value.height * 4 / 1024
}

internal val LANDSCAPE_REGIONS = setOf(
    AlbumRegions.MEDITERRANEAN, AlbumRegions.EAST_AFRICA, AlbumRegions.CARIBBEAN,
    AlbumRegions.TEMPERATE_EUROPE, AlbumRegions.SOUTHERN_AFRICA, AlbumRegions.TEMPERATE_EAST_ASIA,
    AlbumRegions.NORTH_AMERICA, AlbumRegions.BOREAL_EUROPE, AlbumRegions.EASTERN_EUROPE_STEPPE,
    AlbumRegions.SIBERIA_BOREAL_ASIA, AlbumRegions.MAGHREB_SAHARA,
    AlbumRegions.SAHEL, AlbumRegions.WEST_CENTRAL_TROPICAL_AFRICA,
)
