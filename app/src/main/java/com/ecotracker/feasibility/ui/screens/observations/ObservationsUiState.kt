package com.wildlife.feasibility.ui.screens.observations

import com.wildlife.feasibility.PlaceKeys
import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.game.GameContent

/** A resolved coordinate for a record, plus whether the public source obscured it. */
data class ObservationLocation(
    val latitude: Double,
    val longitude: Double,
    val obscured: Boolean,
)

data class PublicObservationUi(
    val uuid: String,
    val taxonId: Long?,
    val label: String,
    val observedAtMs: Long?,
    val qualityGrade: String,
    val photoUrl: String?,
    val location: ObservationLocation?,
    val place: String?,
    val regionalContext: RegionalContextUi? = null,
)

data class RegionalContextUi(
    val label: String,
    val countsTowardRegion: Boolean,
)

data class ObservationsUiState(
    val isLoading: Boolean = false,
    val account: Account? = null,
    val publicObservations: List<PublicObservationUi> = emptyList(),
    val syncing: Boolean = false,
    val message: String? = null,
    val taxonFilter: Long? = null,
)

internal object ObservationsProjection {
    fun build(
        observations: List<Observation>,
        content: GameContent,
        regionNames: Map<String, String>,
        account: Account?,
        taxonFilter: Long?,
        placeNames: Map<String, String> = emptyMap(),
    ): ObservationsUiState = ObservationsUiState(
        account = account,
        publicObservations = observations
            .filter { taxonFilter == null || content.isOf(it, taxonFilter) }
            .map { observation ->
                val location = observation.latitude?.let { latitude ->
                    observation.longitude?.let { ObservationLocation(latitude, it, observation.obscured) }
                }
                PublicObservationUi(
                    uuid = observation.uuid,
                    taxonId = content.collectionTaxon(observation),
                    label = observation.commonName ?: observation.scientificName ?: "Unidentified",
                    observedAtMs = observation.observedDateMs,
                    qualityGrade = observation.qualityGrade,
                    photoUrl = observation.photoUrl,
                    location = location,
                    place = location?.let { placeNames[PlaceKeys.of(it.latitude, it.longitude)] },
                    regionalContext = regionalContext(observation, content, regionNames),
                )
            },
        taxonFilter = taxonFilter,
    )

    /** Which region a sighting counts towards, or the reason why it counts towards none. */
    private fun regionalContext(
        observation: Observation,
        content: GameContent,
        regionNames: Map<String, String>,
    ): RegionalContextUi {
        val name = content.regionOf(observation)?.let(regionNames::get)
        return when {
            observation.captive -> RegionalContextUi("Not counted · Captive or cultivated", false)
            name != null && content.guideOf(observation) != null ->
                RegionalContextUi("Region · $name", true)
            name != null -> RegionalContextUi("$name · No guide yet", false)
            observation.placeIds.isEmpty() -> RegionalContextUi("No region · Location not public", false)
            else -> RegionalContextUi("No region · Open sea or unlisted", false)
        }
    }
}
