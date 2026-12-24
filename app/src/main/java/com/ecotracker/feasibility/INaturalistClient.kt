package com.wildlife.feasibility

import org.json.JSONObject
import java.net.URL

class INaturalistClient(
    private val http: ReadOnlyHttpClient = ReadOnlyHttpClient(),
) {
    fun resolveExactUser(username: String): INaturalistUser {
        val root = getJson(
            urlWithParameters(
                "https://api.inaturalist.org/v1/users/autocomplete",
                mapOf("q" to username, "per_page" to "30"),
            ),
        )
        return parseExactUser(root, username)
            ?: error("No exact iNaturalist username match was found.")
    }

    fun publicObservations(
        userId: Long,
        idAbove: Long? = null,
        perPage: Int = 100,
    ): PublicObservationPage {
        val cursor = idAbove?.let { "&id_above=$it" }.orEmpty()
        val endpoint = URL(
            "https://api.inaturalist.org/v1/observations" +
                "?user_id=$userId&order_by=id&order=asc&per_page=$perPage$cursor",
        )
        return parsePublicObservationPage(getJson(endpoint))
    }

    fun nearbySpecies(
        latitude: Double,
        longitude: Double,
        radiusKm: Int = 25,
        month: Int,
        limit: Int = 100,
    ): List<NearbySpecies> {
        require(latitude in -90.0..90.0 && longitude in -180.0..180.0)
        require(radiusKm in 1..200)
        require(month in 1..12)
        val root = getJson(
            url(
                "https://api.inaturalist.org/v1/observations/species_counts",
                linkedMapOf(
                    "lat" to latitude.toString(),
                    "lng" to longitude.toString(),
                    "radius" to radiusKm.toString(),
                    "month" to month.toString(),
                    "quality_grade" to "research",
                    "hrank" to "species",
                    "lrank" to "species",
                    "locale" to "ca",
                    "per_page" to limit.coerceIn(1, 200).toString(),
                ),
            ),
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
                        commonName = taxon.optString("preferred_common_name")
                            .takeIf { it.isNotBlank() && it != "null" },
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

    fun taxa(taxonIds: List<Long>, locale: String = "en"): List<JSONObject> {
        if (taxonIds.isEmpty()) return emptyList()
        val root = getJson(
            url(
                "https://api.inaturalist.org/v1/taxa/${taxonIds.joinToString(",")}",
                mapOf("locale" to locale, "preferred_place_id" to "12997"),
            ),
        )
        val array = root.optJSONArray("results") ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) array.optJSONObject(index)?.let(::add)
        }
    }

    fun referencePhoto(taxonId: Long, placeId: Long? = null): ReferencePhoto? {
        val parameters = linkedMapOf(
            "taxon_id" to taxonId.toString(),
            "quality_grade" to "research",
            "photos" to "true",
            "order_by" to "votes",
            "order" to "desc",
            "per_page" to "30",
        )
        placeId?.let { parameters["place_id"] = it.toString() }
        val root = getJson(
            url(
                "https://api.inaturalist.org/v1/observations",
                parameters,
            ),
        )
        val observations = root.optJSONArray("results") ?: return null
        for (index in 0 until observations.length()) {
            val observation = observations.optJSONObject(index) ?: continue
            val photos = observation.optJSONArray("photos") ?: continue
            for (photoIndex in 0 until photos.length()) {
                val photo = photos.optJSONObject(photoIndex) ?: continue
                val licence = normalizedPhotoLicence(photo.optString("license_code")) ?: continue
                val attribution = photo.optString("attribution").trim()
                if (attribution.isBlank()) continue
                val photoUrl = photo.optString("url").ifBlank { photo.optString("medium_url") }
                if (photoUrl.isBlank()) continue
                val photoId = photo.optLong("id", -1L)
                val source = if (photoId > 0) {
                    "https://www.inaturalist.org/photos/$photoId"
                } else {
                    "https://www.inaturalist.org/observations/${observation.optString("uuid")}"
                }
                return ReferencePhoto(
                    url = photoUrl.replace("square", "medium"),
                    attribution = attribution,
                    licenceCode = licence,
                    sourceUrl = source,
                )
            }
        }
        return null
    }

    fun publicUserProfile(userId: Long): PublicINaturalistProfile {
        val root = getJson(
            URL("https://api.inaturalist.org/v2/users/$userId?fields=id,login,description"),
        )
        return parsePublicUserProfile(root, userId)
            ?: error("The public iNaturalist profile could not be read.")
    }

    internal fun parsePublicUserProfile(
        root: JSONObject,
        expectedUserId: Long,
    ): PublicINaturalistProfile? {
        val results = root.optJSONArray("results") ?: return null
        for (index in 0 until results.length()) {
            val user = results.optJSONObject(index) ?: continue
            val id = user.optLong("id", -1L)
            val login = user.optString("login")
            if (id == expectedUserId && login.isNotBlank()) {
                return PublicINaturalistProfile(
                    id = id,
                    login = login,
                    description = if (user.isNull("description")) null else user.optString("description"),
                )
            }
        }
        return null
    }

    internal fun parsePublicObservationPage(root: JSONObject): PublicObservationPage {
        val results = root.optJSONArray("results")
        val observations = buildList {
            if (results != null) {
                for (index in 0 until results.length()) {
                    val observation = results.optJSONObject(index) ?: continue
                    val id = observation.optLong("id", -1L)
                    val uuid = observation.optString("uuid")
                    if (id <= 0L || uuid.isBlank()) continue
                    val taxon = observation.optJSONObject("taxon")
                    val label = observation.optString("species_guess").takeIf(String::isNotBlank)
                        ?: taxon?.optString("preferred_common_name")?.takeIf(String::isNotBlank)
                        ?: taxon?.optString("name")?.takeIf(String::isNotBlank)
                        ?: "Unidentified"
                    add(
                        PublicObservation(
                            id = id,
                            uuid = uuid,
                            label = label,
                            observedOn = observation.optString("observed_on_string")
                                .ifBlank { observation.optString("observed_on") },
                            qualityGrade = observation.optString("quality_grade").ifBlank { "unknown" },
                        ),
                    )
                }
            }
        }
        return PublicObservationPage(root.optInt("total_results", observations.size), observations)
    }

    internal fun parseExactUser(root: JSONObject, username: String): INaturalistUser? {
        val results = root.optJSONArray("results") ?: return null
        val users = buildList {
            for (index in 0 until results.length()) {
                val user = results.optJSONObject(index) ?: continue
                val login = user.optString("login")
                val id = user.optLong("id", -1L)
                if (id > 0L && login.isNotBlank()) add(INaturalistUser(id, login))
            }
        }
        return exactUser(users, username)
    }

    internal fun exactUser(users: List<INaturalistUser>, username: String): INaturalistUser? =
        users.singleOrNull { it.login.equals(username, ignoreCase = true) }

    internal fun getJson(endpoint: URL): JSONObject {
        return http.getJson(endpoint, REQUEST_POLICY)
    }

    private fun url(endpoint: String, parameters: Map<String, String>): URL {
        return urlWithParameters(endpoint, parameters)
    }

    companion object {
        private val REQUEST_POLICY = ReadOnlyRequestPolicy(
            serviceName = "iNaturalist",
            userAgent = WildlifeNetworkIdentity.BIOLOGICAL_DATA_USER_AGENT,
            rateLimitKey = "api.inaturalist.org",
            minimumIntervalMs = 1_100L,
            readTimeoutMs = 15_000,
        )

        fun normalizedPhotoLicence(value: String?): String? = value
            ?.trim()
            ?.lowercase()
            ?.takeIf { it in setOf("cc0", "cc-by", "cc-by-sa") }
    }
}

data class ReferencePhoto(
    val url: String,
    val attribution: String,
    val licenceCode: String,
    val sourceUrl: String,
)
