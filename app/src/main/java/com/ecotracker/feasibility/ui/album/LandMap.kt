package com.wildlife.feasibility.ui.album

import android.content.Context
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.regionColors
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class GeoPoint(val longitude: Float, val latitude: Float)

/**
 * The part of the world a map shows: its middle and how many degrees fit from top to bottom.
 *
 * @param parallel the latitude where shapes are not stretched. Moving a map must not change it.
 */
@Immutable
data class MapWindow(val center: GeoPoint, val degreesHigh: Float, val parallel: Float = center.latitude) {
    /** A degree of longitude is shorter away from the equator. */
    internal val narrow: Float get() = cos(parallel * PI / 180).toFloat()

    companion object {
        /** From Cuba to India on a narrow phone, and more to the sides on wider ones. */
        val World = MapWindow(GeoPoint(-3f, 17f), 150f, parallel = 0f)

        /** The land has too little detail to look any closer. */
        const val CLOSEST = 1.5f

        /**
         * All the [points] with room around them, on a map [aspect] times as wide as it is high and
         * at least [least] degrees high.
         */
        fun around(points: List<GeoPoint>, aspect: Float, least: Float = 4f): MapWindow {
            val west = points.minOf(GeoPoint::longitude)
            val east = points.maxOf(GeoPoint::longitude)
            val south = points.minOf(GeoPoint::latitude)
            val north = points.maxOf(GeoPoint::latitude)
            val window = MapWindow(GeoPoint((west + east) / 2, (south + north) / 2), least)
            val high = maxOf(north - south, (east - west) * window.narrow / aspect)
            return window.copy(degreesHigh = maxOf(high * 1.35f, least))
        }
    }
}

/** How a region stands on the map. The others are plain land. */
enum class RegionOnMap { Found, ToFind }

/**
 * A still map drawn from the app's own land shapes. It needs no internet and asks for no tiles.
 *
 * @param regions the ones with an album: filled when something was found there, dashed when not.
 * @param points marks at the middle of an area, never at an exact place.
 * @param zones the wide areas that iNaturalist publishes for a protected animal.
 * @param onRegion called with one of [regions]. Whatever is next to the map must also lead there.
 */
@Composable
fun LandMap(
    window: MapWindow,
    description: String,
    modifier: Modifier = Modifier,
    regions: Map<String, RegionOnMap> = emptyMap(),
    points: List<GeoPoint> = emptyList(),
    zones: List<GeoPoint> = emptyList(),
    onRegion: ((String) -> Unit)? = null,
) {
    val colors = AlbumTheme.colors
    val fills = regions.keys.associateWith { regionColors(it).poster.sun }
    val context = LocalContext.current
    val land by produceState(landShapes) { value = withContext(Dispatchers.IO) { readLandShapes(context) } }
    val tapped by rememberUpdatedState(onRegion)
    val taps = if (onRegion == null) Modifier else {
        Modifier.pointerInput(regions, land, window) {
            detectTapGestures { tap ->
                val projection = Projection(window, Size(size.width.toFloat(), size.height.toFloat()))
                val near = 10.dp.toPx() / projection.scale
                val place = projection.place(tap)
                regions.keys.firstOrNull { key -> land?.get(key).orEmpty().any { it.isNear(place, near) } }
                    ?.let { tapped?.invoke(it) }
            }
        }
    }
    Spacer(
        modifier
            .clipToBounds()
            .semantics { contentDescription = description }
            .then(taps)
            .drawWithCache {
                val projection = Projection(window, size)
                val paths = land?.mapValues { (_, rings) -> projection.path(rings) }.orEmpty()
                val hair = Stroke(0.5.dp.toPx())
                val edge = Stroke(1.dp.toPx())
                val dashed = Stroke(
                    1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx())),
                )
                onDrawBehind {
                    drawRect(colors.mapSea)
                    paths.forEach { (key, path) ->
                        val state = regions[key]
                        drawPath(path, if (state == RegionOnMap.Found) fills.getValue(key) else colors.mapLand)
                        if (state == null) drawPath(path, colors.mapLandLine, style = hair)
                    }
                    // Last, so that a neighbour does not cover half of the line.
                    regions.forEach { (key, state) ->
                        paths[key]?.let {
                            drawPath(it, colors.ink, style = if (state == RegionOnMap.Found) edge else dashed)
                        }
                    }
                    zones.forEach {
                        val at = projection.offset(it.longitude, it.latitude)
                        val radius = maxOf(ZONE_DEGREES * projection.scale, 14.dp.toPx())
                        drawCircle(colors.card.copy(alpha = 0.4f), radius, at)
                        drawCircle(colors.card, radius, at, style = Stroke(AlbumDimens.Outline.toPx()))
                    }
                    points.forEach {
                        val at = projection.offset(it.longitude, it.latitude)
                        drawCircle(colors.card, 5.dp.toPx() + AlbumDimens.Outline.toPx(), at)
                        drawCircle(colors.cardNumber, 5.dp.toPx(), at)
                    }
                }
            },
    )
}

/** iNaturalist moves a protected place inside a square of 0.2 degrees. */
private const val ZONE_DEGREES = 0.2f

internal class Projection(private val window: MapWindow, private val size: Size) {
    /** Pixels per degree of latitude. */
    val scale = size.height / window.degreesHigh
    private val across = scale * window.narrow

    fun offset(longitude: Float, latitude: Float) = Offset(
        size.width / 2 + (longitude - window.center.longitude) * across,
        size.height / 2 - (latitude - window.center.latitude) * scale,
    )

    fun place(offset: Offset) = GeoPoint(
        window.center.longitude + (offset.x - size.width / 2) / across,
        window.center.latitude - (offset.y - size.height / 2) / scale,
    )

    /** Leaves out what is not in the window and what is too small to see. */
    fun path(rings: List<LandRing>) = Path().apply {
        rings.forEach { ring ->
            val from = offset(ring.west, ring.north)
            val to = offset(ring.east, ring.south)
            if (to.x < 0 || from.x > size.width || to.y < 0 || from.y > size.height) return@forEach
            if (to.x - from.x < 1.5f && to.y - from.y < 1.5f) return@forEach
            var last = Offset.Unspecified
            for (i in ring.points.indices step 2) {
                val at = offset(ring.points[i], ring.points[i + 1])
                if (i == 0) moveTo(at.x, at.y) else {
                    if ((at - last).getDistanceSquared() < 1f) continue
                    lineTo(at.x, at.y)
                }
                last = at
            }
            close()
        }
    }
}

/** The outline of a piece of land: longitude and latitude of each point, one after another. */
internal class LandRing(val points: FloatArray) {
    val west = points.filterIndexed { i, _ -> i % 2 == 0 }.min()
    val east = points.filterIndexed { i, _ -> i % 2 == 0 }.max()
    val south = points.filterIndexed { i, _ -> i % 2 == 1 }.min()
    val north = points.filterIndexed { i, _ -> i % 2 == 1 }.max()

    fun isNear(place: GeoPoint, degrees: Float) =
        place.longitude in west - degrees..east + degrees && place.latitude in south - degrees..north + degrees
}

@Volatile private var landShapes: Map<String, List<LandRing>>? = null

/** The land of each region, read once. Not on the main thread. */
internal fun readLandShapes(context: Context): Map<String, List<LandRing>> = landShapes ?: run {
    val atlas = context.assets.open("atlas/regional-atlas-v1.geojson").bufferedReader().use { it.readText() }
    val features = JSONObject(atlas).getJSONArray("features")
    List(features.length()) { features.getJSONObject(it) }.associate { feature ->
        val polygons = feature.getJSONObject("geometry").getJSONArray("coordinates")
        feature.getJSONObject("properties").getString("region") to
            polygons.arrays().flatMap { polygon -> polygon.arrays().map(::ring) }
    }.also { landShapes = it }
}

private fun JSONArray.arrays() = List(length()) { getJSONArray(it) }

private fun ring(points: JSONArray) = LandRing(
    FloatArray(points.length() * 2) { points.getJSONArray(it / 2).getDouble(it % 2).toFloat() },
)
