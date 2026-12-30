package com.wildlife.feasibility

import com.wildlife.feasibility.data.catalanOrEnglishName
import org.json.JSONObject

class INaturalistClient(
    private val http: ReadOnlyHttpClient = ReadOnlyHttpClient(),
) {
    fun nearbySpecies(
        latitude: Double,
        longitude: Double,
        radiusKm: Int = 25,
        month: Int,
        limit: Int = 200,
    ): List<NearbySpecies> {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        require(radiusKm in 1..200)
        require(month in 1..12)
        val root = http.getJson(
            urlWithParameters(
                "https://api.inaturalist.org/v1/observations/species_counts",
                linkedMapOf(
                    "lat" to latitude.toString(),
                    "lng" to longitude.toString(),
                    "radius" to radiusKm.toString(),
                    "month" to month.toString(),
                    "quality_grade" to "research",
                    // Without this, plants and insects take most of the places.
                    "taxon_id" to ALBUM_ANIMALS,
                    "hrank" to "species",
                    "lrank" to "species",
                    "locale" to "ca",
                    "per_page" to limit.coerceIn(1, 200).toString(),
                ),
            ),
            REQUEST_POLICY,
        )
        return parseNearbySpecies(root)
    }

    internal fun parseNearbySpecies(root: JSONObject): List<NearbySpecies> {
        val results = root.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (index in 0 until results.length()) {
                val result = results.optJSONObject(index) ?: continue
                val taxon = result.optJSONObject("taxon") ?: continue
                val taxonId = taxon.optLong("id", -1L)
                val scientificName = taxon.optString("name").trim()
                if (taxonId <= 0L || scientificName.isBlank()) continue
                // The default photo rides along on this response, so a carousel tile costs no
                // extra request. `medium_url` rather than `square_url`: the square is 75px and
                // visibly soft on a tile, while medium is 500px and already cached by Coil.
                val photo = taxon.optJSONObject("default_photo")
                add(
                    NearbySpecies(
                        taxonId = taxonId,
                        commonName = taxon.catalanOrEnglishName(),
                        scientificName = scientificName,
                        // Normalized here, not at the render site. `iconic_taxon_name` is
                        // "Aves"; the silhouette assets are named "birds", and the loader
                        // fails silently on a miss, so an un-normalized value would draw an
                        // empty plate with no error anywhere.
                        taxonGroup = taxonGroupForClass(
                            taxon.optString("iconic_taxon_name")
                                .takeIf { it.isNotBlank() && it != "null" },
                        ),
                        observationCount = result.optInt("count", 0).coerceAtLeast(0),
                        photoUrl = photo?.optString("medium_url")
                            ?.takeIf { it.isNotBlank() && it != "null" }
                            ?: photo?.optString("url")?.takeIf { it.isNotBlank() && it != "null" },
                        photoAttribution = photo?.optString("attribution")
                            ?.takeIf { it.isNotBlank() && it != "null" },
                        photoLicenseCode = photo?.optString("license_code")
                            ?.takeIf { it.isNotBlank() && it != "null" },
                    ),
                )
            }
        }
    }

    companion object {
        /** Birds, mammals, reptiles, amphibians, and fish in two groups: ray-finned, and sharks and rays. */
        private const val ALBUM_ANIMALS = "3,40151,26036,20978,47178,47273"

        private val REQUEST_POLICY = ReadOnlyRequestPolicy(
            serviceName = "iNaturalist",
            userAgent = WildlifeNetworkIdentity.BIOLOGICAL_DATA_USER_AGENT,
            rateLimitKey = "api.inaturalist.org",
            minimumIntervalMs = 1_100L,
            readTimeoutMs = 15_000,
        )
    }
}
