package com.wildlife.feasibility.ui.art

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import java.util.concurrent.ConcurrentHashMap

/**
 * Parses the single-path SVG art bundled in `assets/` into Compose [Path]s, which can be tinted and
 * fitted inside a Canvas without loading an image for every card.
 */
object SvgAssetPaths {

    private val cache = ConcurrentHashMap<String, Path>()
    private val missing = ConcurrentHashMap.newKeySet<String>()

    private val pathData = Regex("""<path[^>]*?\sd="([^"]+)"""", RegexOption.DOT_MATCHES_ALL)

    /**
     * Returns the parsed path for an asset, or null when the asset is absent or
     * unparseable. Results are cached for the process lifetime; the art is bundled and
     * immutable, so a miss is permanent and is remembered too.
     */
    fun path(context: Context, assetPath: String): Path? {
        cache[assetPath]?.let { return it }
        if (assetPath in missing) return null
        val parsed = runCatching {
            val svg = context.assets.open(assetPath).bufferedReader().use { it.readText() }
            val d = pathData.find(svg)?.groupValues?.get(1) ?: return@runCatching null
            PathParser().parsePathString(d).toPath()
        }.getOrNull()
        if (parsed == null) {
            missing.add(assetPath)
            return null
        }
        cache[assetPath] = parsed
        return parsed
    }
}

@Composable
fun rememberSvgAssetPath(assetPath: String): Path? {
    val context = LocalContext.current
    return remember(assetPath) { SvgAssetPaths.path(context, assetPath) }
}

/**
 * Fits a drawing of `taxon-glyphs/` into the draw area, with its proportions. It is mirrored
 * vertically, because those files have a negative Y scale that is not in the path itself. Also gives
 * the scale it is drawn at.
 */
fun DrawScope.withFittedPath(path: Path?, draw: DrawScope.(path: Path, scale: Float) -> Unit) {
    val b = path?.getBounds() ?: return
    if (b.width <= 0f || b.height <= 0f || size.width <= 0f || size.height <= 0f) return
    val s = minOf(size.width / b.width, size.height / b.height)
    withTransform({
        translate(left = (size.width - s * b.width) / 2f - b.left * s, top = (size.height - s * b.height) / 2f + b.bottom * s)
        scale(scaleX = s, scaleY = -s, pivot = Offset.Zero)
    }) {
        draw(path, s)
    }
}

/** The bundled CC0 drawing of a group of animals. It marks a group, never a species. */
@Composable
fun TaxonSilhouette(groupKey: String, color: Color, modifier: Modifier = Modifier) {
    val path = rememberSvgAssetPath("taxon-glyphs/$groupKey.svg")
    Canvas(modifier) { withFittedPath(path) { fitted, _ -> drawPath(fitted, color) } }
}
