package com.wildlife.feasibility.data

import android.text.Html
import com.wildlife.feasibility.CataloguePhotoPolicy
import com.wildlife.feasibility.ReadOnlyHttpClient
import com.wildlife.feasibility.ReadOnlyRequestPolicy
import com.wildlife.feasibility.RemoteDataException
import com.wildlife.feasibility.WildlifeNetworkIdentity
import com.wildlife.feasibility.urlWithParameters
import java.net.URLEncoder
import java.time.Instant
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.json.JSONException
import org.json.JSONObject

/**
 * The Catalan name, or else the English one, of a taxon requested with `locale=ca`. iNaturalist
 * leaves `preferred_common_name` out when it has no Catalan name.
 */
internal fun JSONObject.catalanOrEnglishName(): String? =
    listOf("preferred_common_name", "english_common_name")
        .firstNotNullOfOrNull { key -> if (isNull(key)) null else getString(key).trim().ifEmpty { null } }
        ?.replaceFirstChar(Char::uppercaseChar)

/** A public account, with what lets its owner recognise it. */
data class RemoteUser(
    val id: Long, val login: String, val name: String? = null, val photoUrl: String? = null, val observations: Int = 0,
)

/** Everything a paged query returned. [complete] is false if iNaturalist reported more. */
internal data class RemoteList<T>(val items: List<T>, val complete: Boolean)

/**
 * Read-only access to one user's public observations and to basic species information.
 *
 * Uses the v2 API because it returns only the requested fields. Full v1 records are over a
 * hundred times larger, which breaks syncing for anyone with more than about a hundred of them.
 */
internal class ObservationApi(
    private val http: ReadOnlyHttpClient = ReadOnlyHttpClient(),
    userAgent: String = WildlifeNetworkIdentity.BIOLOGICAL_DATA_USER_AGENT,
) {
    private val policy = ReadOnlyRequestPolicy(
        serviceName = "iNaturalist",
        userAgent = userAgent,
        rateLimitKey = "api.inaturalist.org",
        minimumIntervalMs = 1_100L,
    )

    /** Returns null when no account has exactly this username. */
    fun findUser(username: String): RemoteUser? {
        val path = URLEncoder.encode(username, Charsets.UTF_8.name())
        val root = try {
            get("users/$path", mapOf("fields" to "(id:!t,login:!t,name:!t,icon_url:!t,observations_count:!t)"))
        } catch (error: RemoteDataException.HttpFailure) {
            if (error.statusCode == 404) return null
            throw error
        }
        return parsing {
            val user = root.getJSONArray("results").optJSONObject(0)
            // The API also accepts numeric IDs here, so check that the name really matches.
            user?.let {
                fun text(key: String) = if (it.isNull(key)) null else it.getString(key).trim().ifEmpty { null }
                RemoteUser(it.getLong("id"), it.getString("login"), text("name"), text("icon_url"), it.optInt("observations_count"))
            }
                ?.takeIf { it.login.equals(username, ignoreCase = true) }
        }
    }

    /** @param onPage says how many of how many are here, after each page. */
    fun observations(
        userId: Long,
        updatedSinceMs: Long? = null,
        onPage: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): RemoteList<Observation> {
        val filter = updatedSinceMs
            ?.let { mapOf("updated_since" to Instant.ofEpochMilli(it).toString()) }
            .orEmpty()
        return allPages(userId, OBSERVATION_FIELDS, filter, Observation::id, onPage, ::parseObservation)
    }

    fun observationIds(userId: Long): RemoteList<Long> =
        allPages(userId, "(id:!t)", emptyMap(), { it }, { _, _ -> }) { it.getLong("id") }

    fun observationCount(userId: Long): Int {
        val root = get("observations", mapOf("user_id" to "$userId", "per_page" to "0"))
        return parsing { root.getInt("total_results") }
    }

    /**
     * Returns null when iNaturalist has no such species. The name is asked for separately, because
     * asking for everything in Catalan would lose the descriptions that only exist in English.
     */
    fun species(taxonId: Long, nowMs: Long): DownloadedSpecies? {
        val (root, names) = try {
            get("taxa/$taxonId", mapOf("locale" to "en", "fields" to SPECIES_FIELDS)) to
                get("taxa/$taxonId", mapOf("locale" to "ca", "fields" to "($NAME_FIELDS)"))
        } catch (error: RemoteDataException.HttpFailure) {
            if (error.statusCode == 404) return null
            throw error
        }
        return parsing {
            val name = names.getJSONArray("results").optJSONObject(0)?.catalanOrEnglishName()
            root.getJSONArray("results").optJSONObject(0)?.let { parseSpecies(it, name, nowMs) }
        }
    }

    /** Asks for up to [LINEAGES_AT_ONCE] species. Those that iNaturalist no longer has are left empty. */
    fun lineages(taxonIds: List<Long>): List<Lineage> {
        val root = try {
            get(
                "taxa/${taxonIds.joinToString(",")}",
                mapOf("per_page" to "$LINEAGES_AT_ONCE", "fields" to "(id:!t,ancestors:(rank:!t,name:!t))"),
            )
        } catch (error: RemoteDataException.HttpFailure) {
            if (error.statusCode == 404) null else throw error
        }
        val found = parsing {
            root?.objects("results").orEmpty().associate { raw ->
                val names = raw.objects("ancestors").associate { it.text("rank") to it.text("name") }
                raw.getLong("id") to Lineage(raw.getLong("id"), names["class"], names["order"], names["family"])
            }
        }
        return taxonIds.map { found[it] ?: Lineage(it, null, null, null) }
    }

    private fun parseSpecies(raw: JSONObject, commonName: String?, nowMs: Long): DownloadedSpecies {
        val photo = raw.optJSONObject("default_photo")
        // Null for licences that do not allow reuse here, in which case the photo is not kept.
        val licence = CataloguePhotoPolicy.reusableLicence(photo?.text("license_code"))
        val author = photo?.text("attribution")
        val usable = photo?.takeIf { licence != null && author != null }
        return DownloadedSpecies(
            taxonId = raw.getLong("id"),
            scientificName = raw.getString("name"),
            commonName = commonName,
            taxonClass = raw.text("iconic_taxon_name"),
            family = raw.objects("ancestors").firstOrNull { it.text("rank") == "family" }?.text("name"),
            summary = raw.text("wikipedia_summary")?.let {
                Html.fromHtml(it, Html.FROM_HTML_MODE_LEGACY).toString()
                    .replace(Regex("\\s+"), " ").trim().ifEmpty { null }
            },
            wikipediaUrl = raw.text("wikipedia_url")?.replace(' ', '_'),
            conservationStatus = raw.objects("conservation_statuses")
                .firstOrNull { it.text("authority") == "IUCN Red List" && it.isNull("place") }
                ?.text("status"),
            photoUrl = usable?.text("medium_url"),
            photoAuthor = usable?.let { author },
            photoLicence = usable?.let { licence },
            photoSourceUrl = usable?.let { "https://www.inaturalist.org/photos/${it.getLong("id")}" },
            downloadedAtMs = nowMs,
        )
    }

    private fun <T> allPages(
        userId: Long,
        fields: String,
        filter: Map<String, String>,
        id: (T) -> Long,
        onPage: (done: Int, total: Int) -> Unit,
        parse: (JSONObject) -> T,
    ): RemoteList<T> {
        val items = mutableListOf<T>()
        var total: Int? = null
        do {
            val root = get(
                "observations",
                filter + mapOf(
                    "user_id" to "$userId",
                    "order_by" to "id",
                    "order" to "asc",
                    "id_above" to "${items.lastOrNull()?.let(id) ?: 0L}",
                    "per_page" to "$PAGE_SIZE",
                    "locale" to "ca",
                    "fields" to fields,
                ),
            )
            val page = parsing {
                // Later pages report only what remains, so the first total is the real one.
                if (total == null) total = root.getInt("total_results")
                val results = root.getJSONArray("results")
                List(results.length()) { parse(results.getJSONObject(it)) }
            }
            items += page
            onPage(items.size, total!!)
        } while (page.isNotEmpty() && items.size < total!!)
        return RemoteList(items, complete = items.size >= total!!)
    }

    private fun parseObservation(raw: JSONObject): Observation {
        val taxon = raw.optJSONObject("taxon")
        val photos = raw.objects("photos")
        val photo = photos.firstOrNull()
        val location = raw.text("location")?.split(',')?.mapNotNull(String::toDoubleOrNull)
            ?.takeIf { it.size == 2 }
        val places = raw.optJSONArray("place_ids")
        return Observation(
            id = raw.getLong("id"),
            uuid = raw.getString("uuid"),
            observedOn = raw.text("observed_on"),
            observedAtMs = raw.timestamp("time_observed_at"),
            createdAtMs = raw.timestamp("created_at"),
            updatedAtMs = raw.timestamp("updated_at") ?: 0L,
            qualityGrade = raw.text("quality_grade") ?: "casual",
            captive = raw.optBoolean("captive"),
            latitude = location?.get(0),
            longitude = location?.get(1),
            obscured = raw.optBoolean("obscured"),
            placeIds = List(places?.length() ?: 0) { places!!.getLong(it) },
            taxonId = taxon?.getLong("id"),
            speciesId = taxon?.takeIf { it.optDouble("rank_level", 100.0) <= SPECIES_RANK_LEVEL }
                ?.let { it.optLong("min_species_taxon_id").takeIf { id -> id > 0L } ?: it.getLong("id") },
            taxonRank = taxon?.text("rank"),
            scientificName = taxon?.text("name"),
            commonName = taxon?.catalanOrEnglishName(),
            iconicTaxon = taxon?.text("iconic_taxon_name"),
            photoUrl = photo?.mediumUrl(),
            photoLicence = photo?.text("license_code"),
            photoAttribution = photo?.text("attribution"),
            note = raw.text("description"),
            observedTime = raw.text("time_observed_at")
                ?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() }
                ?.format(DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)),
            photoRatio = photo?.optJSONObject("original_dimensions")?.let { size ->
                (size.optDouble("width") / size.optDouble("height")).toFloat().takeIf { it.isFinite() && it > 0 }
            },
            otherPhotoUrls = photos.drop(1).mapNotNull { it.mediumUrl() },
        )
    }

    private fun JSONObject.mediumUrl(): String? = text("url")?.replace("/square.", "/medium.")

    private fun get(path: String, parameters: Map<String, String>): JSONObject =
        http.getJson(urlWithParameters("https://api.inaturalist.org/v2/$path", parameters), policy)

    private inline fun <T> parsing(block: () -> T): T = try {
        block()
    } catch (error: JSONException) {
        throw RemoteDataException.InvalidResponse(policy.serviceName, error)
    }

    private fun JSONObject.objects(key: String): List<JSONObject> =
        optJSONArray(key)?.let { array -> List(array.length()) { array.getJSONObject(it) } }.orEmpty()

    private fun JSONObject.text(key: String): String? =
        if (isNull(key)) null else optString(key).trim().ifEmpty { null }

    private fun JSONObject.timestamp(key: String): Long? = text(key)
        ?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }

    companion object {
        const val LINEAGES_AT_ONCE = 30
        private const val PAGE_SIZE = 200
        private const val SPECIES_RANK_LEVEL = 10.0
        private const val NAME_FIELDS = "preferred_common_name:!t,english_common_name:!t"
        private const val OBSERVATION_FIELDS =
            "(id:!t,uuid:!t,observed_on:!t,time_observed_at:!t,created_at:!t,updated_at:!t," +
                "quality_grade:!t,captive:!t,description:!t,location:!t,obscured:!t,place_ids:!t," +
                "taxon:(id:!t,name:!t,rank:!t,rank_level:!t,min_species_taxon_id:!t," +
                "$NAME_FIELDS,iconic_taxon_name:!t)," +
                "photos:(url:!t,license_code:!t,attribution:!t,original_dimensions:(width:!t,height:!t)))"
        private const val SPECIES_FIELDS =
            "(id:!t,name:!t,iconic_taxon_name:!t,wikipedia_summary:!t," +
                "wikipedia_url:!t,ancestors:(rank:!t,name:!t)," +
                "conservation_statuses:(status:!t,authority:!t,place:(id:!t))," +
                "default_photo:(id:!t,medium_url:!t,license_code:!t,attribution:!t))"
    }
}
