package com.wildlife.feasibility.ui.screens.map

import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.ui.album.GeoPoint
import kotlin.math.floor

/**
 * The middle of its area of about 10 km. Maps never show anything more exact. Null when it has no
 * public place or the user hides it.
 */
internal fun Observation.mapArea(hiddenFromMap: Set<String> = emptySet()): GeoPoint? {
    val north = latitude ?: return null
    val east = longitude ?: return null
    if (uuid in hiddenFromMap || north !in -90.0..90.0 || east !in -180.0..180.0) return null
    return GeoPoint(middle(east), middle(north))
}

private fun middle(degrees: Double) = ((floor(degrees / AREA_DEGREES) + 0.5) * AREA_DEGREES).toFloat()

private const val AREA_DEGREES = 0.1
