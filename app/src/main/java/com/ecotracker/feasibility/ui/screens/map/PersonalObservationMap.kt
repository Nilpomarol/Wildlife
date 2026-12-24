package com.wildlife.feasibility.ui.screens.map

import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.game.RegionProgress
import kotlin.math.floor

data class PersonalObservationMapCell(
    val key: String,
    val latitude: Double,
    val longitude: Double,
    val observationCount: Int,
    val researchGradeCount: Int,
    val obscuredCount: Int,
    val latestObservationUuid: String,
    val latestLabel: String,
)

data class PersonalMapObservation(
    val uuid: String,
    val label: String,
    val mapVisible: Boolean,
    val locationAvailable: Boolean,
    val obscured: Boolean,
)

data class PersonalObservationMap(
    val cells: List<PersonalObservationMapCell>,
    val mappedObservationCount: Int,
    val hiddenObservationCount: Int,
    val unavailableLocationCount: Int,
    val observations: List<PersonalMapObservation>,
    val minLatitude: Double,
    val maxLatitude: Double,
    val minLongitude: Double,
    val maxLongitude: Double,
)

/** A frozen-catalogue progress summary for the regional map layer. */
data class RegionalMapProgress(
    val regionKey: String,
    val displayName: String,
    val observedSpecies: Int,
    val totalSpecies: Int,
    val essentialsComplete: Boolean,
    val iconsComplete: Boolean,
) {
    val completionFraction: Float
        get() = if (totalSpecies == 0) 0f else (observedSpecies.toFloat() / totalSpecies).coerceIn(0f, 1f)
}

internal fun RegionProgress.toMapProgress(displayName: String) = RegionalMapProgress(
    regionKey = guide.regionKey,
    displayName = displayName,
    observedSpecies = found.size,
    totalSpecies = guide.rarity.size,
    essentialsComplete = guide.essentials.isNotEmpty() && essentialsFound == guide.essentials.size,
    iconsComplete = guide.icons.isNotEmpty() && iconsFound == guide.icons.size,
)

internal object PersonalObservationMapProjection {
    // Roughly 8–11 km in Catalonia. Exact public coordinates are never rendered as pins.
    const val CELL_SIZE_DEGREES = 0.1
    private const val MIN_VIEW_SPAN_DEGREES = 0.25

    /** Expects the newest sighting first. */
    fun build(
        observations: List<Observation>,
        hiddenObservationUuids: Set<String> = emptySet(),
    ): PersonalObservationMap {
        val observationRows = observations.map { observation ->
            PersonalMapObservation(
                uuid = observation.uuid,
                label = observation.displayLabel(),
                mapVisible = observation.uuid !in hiddenObservationUuids,
                locationAvailable = observation.hasUsableLocation(),
                obscured = observation.obscured,
            )
        }
        val visible = observations.filterNot { it.uuid in hiddenObservationUuids }
        val located = visible.filter { observation ->
            observation.hasUsableLocation()
        }
        val cells = located
            .groupBy { observation ->
                val latitudeIndex = floor(observation.latitude!! / CELL_SIZE_DEGREES).toInt()
                val longitudeIndex = floor(observation.longitude!! / CELL_SIZE_DEGREES).toInt()
                latitudeIndex to longitudeIndex
            }
            .map { (indices, cellObservations) ->
                val latest = cellObservations.first()
                PersonalObservationMapCell(
                    key = "${indices.first}:${indices.second}",
                    latitude = (indices.first + 0.5) * CELL_SIZE_DEGREES,
                    longitude = (indices.second + 0.5) * CELL_SIZE_DEGREES,
                    observationCount = cellObservations.size,
                    researchGradeCount = cellObservations.count { it.qualityGrade == "research" },
                    obscuredCount = cellObservations.count(Observation::obscured),
                    latestObservationUuid = latest.uuid,
                    latestLabel = latest.displayLabel(),
                )
            }
            .sortedWith(
                compareByDescending<PersonalObservationMapCell> { it.observationCount }
                    .thenBy { it.key },
            )

        val latitudeBounds = paddedBounds(cells.map(PersonalObservationMapCell::latitude))
        val longitudeBounds = paddedBounds(cells.map(PersonalObservationMapCell::longitude))
        return PersonalObservationMap(
            cells = cells,
            mappedObservationCount = located.size,
            hiddenObservationCount = observationRows.count { !it.mapVisible },
            unavailableLocationCount = visible.size - located.size,
            observations = observationRows,
            minLatitude = latitudeBounds.first,
            maxLatitude = latitudeBounds.second,
            minLongitude = longitudeBounds.first,
            maxLongitude = longitudeBounds.second,
        )
    }


    private fun Observation.hasUsableLocation(): Boolean =
        latitude?.let { it.isFinite() && it in -90.0..90.0 } == true &&
            longitude?.let { it.isFinite() && it in -180.0..180.0 } == true

    private fun Observation.displayLabel(): String =
        commonName ?: scientificName ?: "Unidentified observation"

    private fun paddedBounds(values: List<Double>): Pair<Double, Double> {
        if (values.isEmpty()) return 0.0 to 1.0
        val minimum = values.min()
        val maximum = values.max()
        val span = (maximum - minimum).coerceAtLeast(MIN_VIEW_SPAN_DEGREES)
        val centre = (minimum + maximum) / 2.0
        val padding = span * 0.12
        return centre - span / 2.0 - padding to centre + span / 2.0 + padding
    }
}
