package com.wildlife.feasibility.ui.album

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.game.speciesToNextLayer
import com.wildlife.feasibility.ui.art.SvgAssetPaths
import com.wildlife.feasibility.ui.theme.AlbumColors
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumTheme

/**
 * A region's landscape, which fills in as species are found. Layers still to come are pale shapes
 * with a dashed edge. The drawing covers the space it is given and rests on its lower edge.
 *
 * Use it inside `RegionTheme(regionKey)`, which gives it its colours.
 *
 * @param layers how many of the six are reached: see `posterLayers`.
 * @param decorative true when the text next to it already says where the region stands.
 * @param newest how much of the newest layer has risen into place, from 0 to 1.
 */
@Composable
fun RegionPoster(
    regionKey: String,
    layers: Int,
    modifier: Modifier = Modifier,
    decorative: Boolean = false,
    newest: () -> Float = { 1f },
) {
    val colors = AlbumTheme.colors
    val context = LocalContext.current
    val scene = remember(regionKey) { posterScene(context, regionKey) }
    val description = if (decorative) null else {
        stringResource(R.string.poster_description, regionName(regionKey), layers)
    }
    Canvas(
        modifier
            .fillMaxSize()
            .clipToBounds()
            .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description }),
    ) { drawPoster(scene, layers, colors, newest()) }
}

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
    else -> regionKey
}

private fun DrawScope.drawPoster(scene: PosterScene, layers: Int, colors: AlbumColors, newest: Float) {
    val poster = colors.poster
    val scale = maxOf(size.width / ART_WIDTH, size.height / ART_HEIGHT)
    val hidden = size.height - ART_HEIGHT * scale
    // Low pictures leave out the sky. In landscape that would leave only ground: the sun goes there.
    val top = if (size.height < ART_HEIGHT * scale * 0.4f) hidden * 0.4f else hidden
    if (layers >= 1) drawRect(poster.sky, alpha = if (layers == 1) newest else 1f)
    withTransform({
        translate((size.width - ART_WIDTH * scale) / 2, top)
        scale(scale, scale, pivot = Offset.Zero)
    }) {
        val toCome = Stroke(1.3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 4f)))
        fun reached(position: Int, path: Path, color: Color) {
            val risen = if (position == layers) newest else 1f
            translate(top = (1 - risen) * RISE.toPx() / scale) { drawPath(path, color, alpha = risen) }
        }
        fun layer(position: Int, paths: List<Path>, color: Color) = paths.forEach { path ->
            if (layers >= position) reached(position, path, color) else {
                drawPath(path, colors.ink.copy(alpha = 0.075f))
                drawPath(path, colors.ink.copy(alpha = 0.5f), style = toCome)
            }
        }
        layer(1, listOf(scene.sun), poster.sun)
        layer(2, listOf(scene.horizon), poster.horizon)
        if (layers >= 2 && scene.snow != null) reached(2, scene.snow, poster.snow)
        layer(3, listOf(scene.land), poster.land)
        if (layers >= 3) reached(3, scene.landBand, poster.landBand)
        layer(4, listOf(scene.front), poster.front)
        if (layers >= 4 && scene.frontAccent != null) reached(4, scene.frontAccent, poster.frontAccent)
        layer(5, scene.trees, poster.trees)
        layer(6, scene.animals, poster.animals)
    }
}

private const val ART_WIDTH = 412f
private const val ART_HEIGHT = 300f

/** From how far below the newest layer comes. */
private val RISE = 30.dp

/** The shapes of one landscape, parsed once. */
private class PosterScene(
    val sun: Path,
    val horizon: Path,
    val snow: Path? = null,
    val land: Path,
    val landBand: Path,
    val front: Path,
    val frontAccent: Path? = null,
    val trees: List<Path>,
    val animals: List<Path>,
)

private val scenes = HashMap<String, PosterScene>()

private fun posterScene(context: Context, regionKey: String): PosterScene = synchronized(scenes) {
    scenes.getOrPut(regionKey) {
        when (regionKey) {
            AlbumRegions.EAST_AFRICA -> eastAfrica(context)
            AlbumRegions.CARIBBEAN -> caribbean(context)
            else -> mediterranean(context)
        }
    }
}

private fun mediterranean(context: Context) = PosterScene(
    sun = circle(300f, 96f, 44f),
    horizon = artPath("M0 176L0 150 38 124 66 140 104 104 138 134 170 116 214 158 252 146 300 162 352 138 412 154V182H0Z"),
    land = artPath("M0 172C60 166 110 176 170 170S300 176 412 168V300H0Z"),
    landBand = artPath("M0 214C70 204 130 218 210 210S340 216 412 206V218C340 228 280 220 210 222S70 218 0 226Z"),
    front = artPath("M0 300V196C40 186 92 192 132 214 172 238 190 262 262 270 320 276 370 256 412 236V300Z"),
    frontAccent = artPath("M286 300C300 276 350 252 412 250V300Z"),
    trees = pine(72f, 208f, 0.8f) + pine(150f, 232f, 0.5f),
    animals = listOfNotNull(
        animal(context, "ibex", 212f, 212f, 58f, 58f),
        animal(context, "flamingo", 334f, 206f, 30f, 54f),
    ),
)

private fun eastAfrica(context: Context) = PosterScene(
    sun = circle(118f, 112f, 54f),
    horizon = artPath("M112 192L196 140C222 122 236 98 250 88L296 86C312 98 330 126 352 140L412 164V196H112Z"),
    snow = artPath("M250 88L296 86 310 104 296 100 284 114 270 100 258 112 236 106Z"),
    land = artPath("M0 188C70 176 150 190 220 184S350 176 412 186V300H0Z"),
    landBand = artPath("M0 222C90 206 190 226 270 214S380 212 412 218V300H0Z"),
    front = artPath("M0 300V262C60 246 150 256 216 266S350 270 412 250V300Z"),
    trees = acacia(94f, 262f, 1.12f) + acacia(372f, 226f, 0.42f),
    animals = listOfNotNull(
        animal(context, "giraffe", 196f, 150f, 104f, 118f),
        animal(context, "elephant", 302f, 208f, 74f, 58f),
    ),
)

private fun caribbean(context: Context) = PosterScene(
    sun = circle(288f, 92f, 40f),
    horizon = artPath(
        "M126 190C132 150 146 138 166 138S196 152 202 176C208 128 226 104 254 104S298 130 302 172" +
            "C312 140 330 126 350 126S392 146 398 190Z",
    ),
    land = artPath("M0 184H412V300H0Z"),
    landBand = artPath("M0 222C60 214 120 228 190 220S330 226 412 216V230C330 240 260 230 190 234S60 230 0 238Z"),
    front = artPath("M0 300V232C60 226 120 240 170 262 214 280 300 284 412 268V300Z"),
    frontAccent = artPath("M0 300V262C70 256 120 270 160 300Z"),
    trees = palm(56f, 254f, 1.02f) + palm(126f, 262f, 0.72f, flipped = true),
    animals = listOfNotNull(
        animal(context, "pelican", 228f, 132f, 92f, 48f),
        animal(context, "turtle", 300f, 226f, 40f, 44f),
    ),
)

private fun circle(x: Float, y: Float, radius: Float) =
    artPath("M-1 0A1 1 0 1 1 1 0A1 1 0 1 1 -1 0Z", x, y, radius)

private fun pine(x: Float, y: Float, scale: Float) = listOf(
    "M-5 0C-3-32-4-52-10-84L-3-86C1-70 3-66 4-58 6-68 10-76 18-84L23-80C12-66 8-44 8 0Z",
    "M-52-80C-56-104-30-120 2-120S58-104 56-80C44-72 26-76 12-80-6-72-30-70-52-80Z",
).map { artPath(it, x, y, scale) }

private fun acacia(x: Float, y: Float, scale: Float) = listOf(
    "M-5 0C-3-30-6-44-16-62L-11-64C-4-54-1-48 0-40 2-52 8-60 18-68L22-65C10-54 5-40 6 0Z",
    "M-72-66C-60-84-34-92 0-92S62-84 74-66C52-58 30-64 12-60-14-56-50-56-72-66Z",
).map { artPath(it, x, y, scale) }

private fun palm(x: Float, y: Float, scale: Float, flipped: Boolean = false): List<Path> {
    val across = if (flipped) -scale else scale
    return listOf(
        artPath("M-5 0C-4-50 4-84 20-116L26-114C14-80 8-44 7 0Z", x, y, across, scale),
        artPath(
            "M0 0Q-33.4 -29.2 -60.6 13.1Q-33.4 -13.2 0 5ZM0 0Q-24.4 -52.4 -44.4 -3.4Q-24.4 -36.4 0 5Z" +
                "M0 0Q-7.8 -58.6 -14.2 -11.5Q-7.8 -42.6 0 5ZM0 0Q9.5 -57.5 17.2 -10.8Q9.5 -41.5 0 5Z" +
                "M0 0Q26.7 -50.5 48.5 -1.5Q26.7 -34.5 0 5ZM0 0Q34.9 -25.5 63.4 16.2Q34.9 -9.5 0 5Z" +
                "M0 0Q24.5 -6.4 44.6 22.5Q24.5 9.6 0 5ZM0 0Q-23.5 -6.9 -42.7 21.6Q-23.5 9.1 0 5Z",
            x + 24 * across, y - 116 * scale, across, scale,
        ),
    )
}

/** An animal from `assets/poster_animals/`, standing on the lower edge of the given space. */
private fun animal(context: Context, name: String, x: Float, y: Float, width: Float, height: Float): Path? {
    val source = SvgAssetPaths.path(context, "poster_animals/$name.svg") ?: return null
    val bounds = source.getBounds()
    val scale = minOf(width / bounds.width, height / bounds.height)
    return Path().apply {
        addPath(source)
        transform(
            Matrix().apply {
                translate(x + (width - bounds.width * scale) / 2, y + height)
                // These drawings are stored upside down.
                scale(scale, -scale)
                translate(-bounds.left, -bounds.top)
            },
        )
    }
}
