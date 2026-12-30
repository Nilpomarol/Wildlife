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
    return if (uuid in hiddenFromMap) null else mapArea(north, east)
}

internal fun mapArea(latitude: Double, longitude: Double): GeoPoint? =
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) null else GeoPoint(middle(longitude), middle(latitude))

private fun middle(degrees: Double) = ((floor(degrees / AREA_DEGREES) + 0.5) * AREA_DEGREES).toFloat()

private const val AREA_DEGREES = 0.1
