package com.wildlife.feasibility

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class BoundaryPoint(val longitude: Double, val latitude: Double)

/** Map area of one region. [regionKey] is null where no region is defined. */
data class RegionalBoundaryFeature(
    val regionKey: String?,
    val polygons: List<List<List<BoundaryPoint>>>,
)

/** Finds the region of the phone's position. It never guesses from the nearest country or coast. */
class RegionalBoundaryAssigner(private val features: List<RegionalBoundaryFeature>) {
    /** Null at sea, outside every region, or where two regions overlap. */
    fun regionAt(latitude: Double, longitude: Double): String? {
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null
        val point = BoundaryPoint(longitude, latitude)
        return features.filter { it.contains(point) }.singleOrNull()?.regionKey
    }

    private fun RegionalBoundaryFeature.contains(point: BoundaryPoint): Boolean = polygons.any { polygon ->
        polygon.isNotEmpty() && pointInRing(point, polygon.first()) &&
            polygon.drop(1).none { hole -> pointInRing(point, hole) }
    }

    private fun pointInRing(point: BoundaryPoint, ring: List<BoundaryPoint>): Boolean {
        var inside = false
        ring.indices.forEach { index ->
            val a = ring[index]
            val b = ring[(index + 1) % ring.size]
            if ((a.latitude > point.latitude) != (b.latitude > point.latitude) &&
                point.longitude < (b.longitude - a.longitude) * (point.latitude - a.latitude) /
                (b.latitude - a.latitude) + a.longitude
            ) inside = !inside
        }
        return inside
    }
}

/** Reads the versioned boundary asset bundled with the application; no network or live place lookup. */
object RegionalBoundaryAssetLoader {
    private const val ASSET = "boundaries/regional-boundaries-v1.geojson"

    fun load(context: Context): RegionalBoundaryAssigner {
        val root = context.assets.open(ASSET).bufferedReader().use { JSONObject(it.readText()) }
        return RegionalBoundaryAssigner(root.getJSONArray("features").toFeatureList())
    }

    private fun JSONArray.toFeatureList(): List<RegionalBoundaryFeature> = buildList {
        for (index in 0 until length()) {
            val feature = getJSONObject(index)
            val properties = feature.getJSONObject("properties")
            val coordinates = feature.getJSONObject("geometry").getJSONArray("coordinates")
            add(
                RegionalBoundaryFeature(
                    regionKey = properties.optString("region").takeIf(String::isNotBlank),
                    polygons = coordinates.toPolygons(),
                ),
            )
        }
    }

    private fun JSONArray.toPolygons(): List<List<List<BoundaryPoint>>> = buildList {
        for (polygonIndex in 0 until length()) {
            val polygon = getJSONArray(polygonIndex)
            add(buildList {
                for (ringIndex in 0 until polygon.length()) {
                    val ring = polygon.getJSONArray(ringIndex)
                    add(buildList {
                        for (pointIndex in 0 until ring.length()) {
                            val point = ring.getJSONArray(pointIndex)
                            add(BoundaryPoint(point.getDouble(0), point.getDouble(1)))
                        }
                    })
                }
            })
        }
    }
}
