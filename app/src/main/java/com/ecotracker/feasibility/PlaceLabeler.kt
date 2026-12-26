package com.wildlife.feasibility

import android.content.Context
import android.location.Geocoder
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.WildlifeRepository
import java.io.IOException
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine

/** Asks the phone's [Geocoder] for the names of the places where the user saw something. */
class PlaceLabeler(private val context: Context) {
    /**
     * Finds the names that are still missing, now and each time the sightings or the language change.
     * Without a connection it tries again every minute.
     */
    suspend fun keepNamesUpToDate(repository: WildlifeRepository) {
        if (!Geocoder.isPresent()) return
        combine(repository.observations, repository.hiddenFromMap, AppSettings(context).changes()) { observations, hidden, _ ->
            observations to hidden
        }
            .collectLatest { (observations, hidden) ->
                val language = context.withAppSettings().getString(R.string.language)
                val geocoder = Geocoder(context, Locale.forLanguageTag(language))
                while (true) {
                    try {
                        repository.findPlaceNames(observations, hidden, language) { key, latitude, longitude ->
                            geocoder.name(key, language, latitude, longitude)
                        }
                        break
                    } catch (_: IOException) {
                        delay(RETRY_MS)
                    }
                }
            }
    }

    @Suppress("DEPRECATION")
    private fun Geocoder.name(key: String, language: String, latitude: Double, longitude: Double): PlaceName {
        val address = getFromLocation(latitude, longitude, 1)?.firstOrNull()
        return PlaceName(
            key, language, address?.locality, address?.subAdminArea.official(), address?.adminArea.official(),
            address?.countryName,
        )
    }

    private fun String?.official(): String? = OFFICIAL_NAMES[this] ?: this

    private companion object {
        const val RETRY_MS = 60_000L

        /** Android mixes these names, whatever the language, and one place would look like two. */
        val OFFICIAL_NAMES = mapOf(
            "Cataluña" to "Catalunya",
            "Gerona" to "Girona",
            "Lérida" to "Lleida",
            "Islas Baleares" to "Illes Balears",
            "Comunidad Valenciana" to "Comunitat Valenciana",
        )
    }
}
