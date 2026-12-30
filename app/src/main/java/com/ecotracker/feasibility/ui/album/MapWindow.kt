package com.wildlife.feasibility.ui.album

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import kotlin.math.PI
import kotlin.math.asinh
import kotlin.math.atan
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class GeoPoint(val longitude: Float, val latitude: Float)

/** The part of the world that a map shows: its middle, and how close it is. One [zoom] more is twice as close. */
@Immutable
data class MapWindow(val center: GeoPoint, val zoom: Float) {
    /** Too little to see. */
    internal fun isNear(other: MapWindow): Boolean =
        kotlin.math.abs(zoom - other.zoom) < 0.01f && Projection(other, Size.Zero, 1f).offset(center).getDistance() < 1f

    /** The same, with its middle so many dp further down. */
    internal fun movedDown(dp: Float): MapWindow =
        copy(center = center.copy(latitude = latitude(down(center.latitude.toDouble()) + dp / (TILE * 2.0.pow(zoom.toDouble())))))

    /**
     * What the map library shows of it on a map so many dp high: nothing above or below the world, so it comes
     * closer or moves its middle. What the app draws over the map has to do the same.
     */
    internal fun insideWorld(height: Float): MapWindow {
        if (height <= 0) return this
        val near = maxOf(zoom, log2(height / TILE).toFloat())
        val half = height / (2 * TILE * 2.0.pow(near.toDouble()))
        val middle = down(center.latitude.toDouble())
        return if (near == zoom && middle in half..1 - half) this
        else MapWindow(center.copy(latitude = latitude(if (half >= 0.5) 0.5 else middle.coerceIn(half, 1 - half))), near)
    }

    /** The place at the lower left corner of a map of that size in dp. */
    internal fun corner(width: Float, height: Float): GeoPoint {
        val world = TILE * 2.0.pow(zoom.toDouble())
        return GeoPoint(
            longitude(across(center.longitude.toDouble()) - width / 2 / world),
            latitude((down(center.latitude.toDouble()) + height / 2 / world).coerceAtMost(1.0)),
        )
    }

    companion object {
        /** About 40 km from side to side of a phone: an area of 10 km can be seen, and what is in it cannot. */
        const val CLOSEST = 9.5f
        /** The whole world in the width of a phone. */
        const val WIDEST = -0.5f
        /** A map of one place, with some town that the user knows. */
        const val PLACE = 6.5f

        /** All the [points] with room around them, on a map of that size in dp. */
        fun around(points: List<GeoPoint>, width: Float, height: Float, closest: Float = PLACE): MapWindow {
            val across = points.map { across(it.longitude.toDouble()) }
            val down = points.map { down(it.latitude.toDouble()) }
            fun fits(span: Double, dp: Float) = if (span <= 0) closest else log2(dp * ROOM / (TILE * span)).toFloat()
            val zoom = minOf(closest, fits(across.max() - across.min(), width), fits(down.max() - down.min(), height))
            return MapWindow(
                GeoPoint(longitude((across.min() + across.max()) / 2), latitude((down.min() + down.max()) / 2)), maxOf(zoom, WIDEST),
            )
        }

        private const val ROOM = 0.78f
    }
}

/** From places to points of a map, and back. [density] is the pixels of one dp. */
internal class Projection(window: MapWindow, private val size: Size, density: Float) {
    private val world = TILE * density * 2.0.pow(window.zoom.toDouble())
    private val middleX = across(window.center.longitude.toDouble())
    private val middleY = down(window.center.latitude.toDouble())

    fun offset(point: GeoPoint): Offset {
        // The short way around the world.
        val x = (across(point.longitude.toDouble()) - middleX).let { it - Math.rint(it) }
        return Offset(
            (size.width / 2 + x * world).toFloat(), (size.height / 2 + (down(point.latitude.toDouble()) - middleY) * world).toFloat(),
        )
    }
}

/** The land where people live. */
internal val WORLD = listOf(GeoPoint(-130f, -45f), GeoPoint(155f, 68f))

/** What the map library takes as the width of the world at zoom 0, in dp. */
private const val TILE = 512.0

/** The world from 0 to 1, from west to east and from north to south, as every map on the internet has it. */
private fun across(longitude: Double) = (longitude + 180) / 360
private fun down(latitude: Double) = (1 - asinh(tan(latitude.coerceIn(-85.0511, 85.0511) * PI / 180)) / PI) / 2
private fun longitude(across: Double) = (across * 360 - 180).toFloat()
private fun latitude(down: Double) = (atan(sinh(PI * (1 - 2 * down))) * 180 / PI).toFloat()

/** Where other people see a species, and which of the steps of `MapColors.seen` it is, from 0. */
@Immutable
data class CommonArea(val middle: GeoPoint, val step: Int)

@Volatile private var regionCorners: Map<String, Pair<GeoPoint, GeoPoint>>? = null

/** The south-west and north-east corners of each region, read once. Not on the main thread. */
internal fun readRegionCorners(context: Context): Map<String, Pair<GeoPoint, GeoPoint>> = regionCorners ?: run {
    val atlas = context.assets.open("atlas/regional-atlas-v1.geojson").bufferedReader().use { it.readText() }
    val features = JSONObject(atlas).getJSONArray("features")
    List(features.length()) { features.getJSONObject(it) }.associate { feature ->
        val corners = Corners().apply { add(feature.getJSONObject("geometry").getJSONArray("coordinates")) }
        feature.getJSONObject("properties").getString("region") to (corners.southWest to corners.northEast)
    }.also { regionCorners = it }
}

private class Corners {
    var southWest = GeoPoint(180f, 90f)
    var northEast = GeoPoint(-180f, -90f)

    /** A point, or a list of points, or a list of those. */
    fun add(part: JSONArray) {
        if (part.opt(0) is JSONArray) repeat(part.length()) { add(part.getJSONArray(it)) } else {
            val x = part.getDouble(0).toFloat()
            val y = part.getDouble(1).toFloat()
            southWest = GeoPoint(minOf(southWest.longitude, x), minOf(southWest.latitude, y))
            northEast = GeoPoint(maxOf(northEast.longitude, x), maxOf(northEast.latitude, y))
        }
    }
}
