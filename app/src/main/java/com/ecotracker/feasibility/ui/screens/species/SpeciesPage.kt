package com.wildlife.feasibility.ui.screens.species

import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.CataloguePhotoPolicy
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.PlaceKeys
import com.wildlife.feasibility.PlaceRequest
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.SpeciesImage
import com.wildlife.feasibility.data.SpeciesInfo
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.taxonGroupForClass
import com.wildlife.feasibility.ui.album.GeoPoint
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.silhouette
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.collection.namedTaxa
import com.wildlife.feasibility.ui.screens.collection.withoutNumber
import com.wildlife.feasibility.ui.screens.map.PersonalObservationMapProjection
import java.time.LocalDate

/** One sighting on the species page. */
@Immutable
data class SpeciesSighting(
    val uuid: String,
    val day: LocalDate?,
    val photoUrl: String?,
    /** Null when the place is hidden or approximate, because its name would be wrong. */
    val place: PlaceRequest?,
    /** The name the phone gives to [place], when it knows one. */
    val placeName: String?,
)

/** Why a species has no album number. */
enum class NoNumber {
    /** The catalogue of the region does not list it. */
    OUTSIDE_CATALOGUE,
    /** Seen where there is no album yet. */
    REGION_WITHOUT_ALBUM,
    /** Seen at sea or where the location is private. */
    UNKNOWN_REGION,
    /** Known only to genus or above. */
    NOT_IDENTIFIED,
}

/** A series of the album and how much of it is found. */
@Immutable
data class SpeciesSeries(val key: String, val name: CatalogueText, val found: Int, val total: Int)

/** How many were reported around the last nearby search, in this month of any year. */
@Immutable
data class ReportedNearby(val count: Int, val radiusKm: Int)

/** Everything the species page says. What is not known is null and is left out. */
@Immutable
data class SpeciesPage(
    val card: SpeciesCardModel,
    /** Null when it is already the name on the card. */
    val scientificName: String?,
    /** The album the page belongs to, or null for a species seen only outside of them. */
    val regionKey: String?,
    /** Species found in that album, for its landscape. */
    val foundInRegion: Int = 0,
    val essential: Boolean = false,
    val series: SpeciesSeries? = null,
    val noNumber: NoNumber? = null,
    /** In the region of the page, or anywhere if it has none. The newest first. */
    val sightings: List<SpeciesSighting> = emptyList(),
    /** Sightings in other regions. */
    val elsewhere: Int = 0,
    /** The middle of each area of about 10 km with sightings. Never an exact place. */
    val areas: List<GeoPoint> = emptyList(),
    /** True when iNaturalist publishes only a wide area for some of [areas]. */
    val someApproximate: Boolean = false,
    /** Different areas, or null when some places are not known well enough to count them. */
    val placeCount: Int? = null,
    val family: String? = null,
    val summary: String? = null,
    val wikipediaUrl: String? = null,
    /** Global IUCN code in capitals, when it is Near Threatened or worse. */
    val conservation: String? = null,
    val referencePhoto: SpeciesImage? = null,
    /** What the silhouette on the card shows, with its credit. */
    val silhouette: SpeciesImage? = null,
    val nearby: ReportedNearby? = null,
) {
    val found: Boolean get() = card.found
    val first: SpeciesSighting? = sightings.filter { it.day != null }.minByOrNull { it.day!! }

    /** Sightings in each month of any year, from January. */
    val months: List<Int> = List(12) { month -> sightings.count { it.day?.monthValue == month + 1 } }

    val referenceCredit: String?
        get() = referencePhoto?.let { CataloguePhotoPolicy.creditedAttribution(it.url, it.author, it.licence) }
}

/**
 * The page of one species, for the album it was opened from if there is one.
 *
 * It agrees with that album: a sighting counts only in the region where it was made, and captive
 * animals do not count.
 *
 * @param label a name to use while nothing else gives one.
 */
internal fun speciesPage(
    taxonId: Long,
    label: String?,
    requestedRegion: String?,
    currentRegion: String?,
    info: SpeciesInfo?,
    snapshot: Snapshot,
    catalogue: Catalogue,
    hiddenFromMap: Set<String> = emptySet(),
    placeNames: Map<String, String> = emptyMap(),
    nearby: ReportedNearby? = null,
): SpeciesPage {
    val content = snapshot.content
    val everywhere = snapshot.observations.filter { !it.captive && content.belongsTo(taxonId, it) }
    val region = speciesRegion(
        listedIn = content.guides.filter { taxonId in it.rarity }.map { it.regionKey },
        seenIn = everywhere.mapNotNull { content.guideOf(it)?.regionKey }.distinct(),
        seen = everywhere.isNotEmpty(),
        requested = requestedRegion,
        current = currentRegion,
    )
    val own = if (region == null) everywhere else everywhere.filter { content.regionOf(it) == region }

    val album = albums(snapshot, catalogue, hiddenFromMap).firstOrNull { it.regionKey == region }
    val entry = album?.entries?.firstOrNull { it.taxonId == taxonId }
        ?: withoutNumber(own, content, catalogue.namedTaxa()).firstOrNull()
    val card = entry?.card?.copy(taxonId = taxonId) ?: run {
        val commonName = info?.commonName ?: label?.ifBlank { null }
        SpeciesCardModel(
            taxonId = taxonId,
            name = commonName ?: info?.scientificName.orEmpty(),
            group = taxonGroupForClass(info?.taxonClass).orEmpty(),
            number = null,
            found = false,
            nameIsScientific = commonName == null || commonName == info?.scientificName,
            silhouette = info?.images?.silhouette(),
        )
    }
    val map = PersonalObservationMapProjection.build(own, hiddenFromMap)
    val sightings = own.map { it.toSighting(hiddenFromMap, placeNames) }
    return SpeciesPage(
        card = card,
        scientificName = (info?.scientificName ?: entry?.scientificName)?.takeIf { it != card.name && it.isNotEmpty() },
        regionKey = region,
        foundInRegion = album?.found ?: 0,
        essential = album?.essentials.orEmpty().any { it.taxonId == taxonId },
        series = album?.series?.firstOrNull { it.series.key == entry?.seriesKey }
            ?.let { SpeciesSeries(it.series.key, it.series.name, it.found, it.total) },
        noNumber = when {
            card.number != null -> null
            own.isNotEmpty() && own.all { it.speciesId == null } -> NoNumber.NOT_IDENTIFIED
            region != null || own.isEmpty() -> NoNumber.OUTSIDE_CATALOGUE
            own.any { content.regionOf(it) != null } -> NoNumber.REGION_WITHOUT_ALBUM
            else -> NoNumber.UNKNOWN_REGION
        },
        sightings = sightings,
        elsewhere = everywhere.size - own.size,
        areas = map.cells.map { GeoPoint(it.longitude.toFloat(), it.latitude.toFloat()) },
        someApproximate = map.cells.any { it.obscuredCount > 0 },
        placeCount = map.cells.size.takeIf { sightings.isNotEmpty() && sightings.all { it.place != null } },
        family = info?.family,
        summary = info?.summary,
        wikipediaUrl = info?.wikipediaUrl,
        conservation = info?.conservationStatus?.uppercase()?.takeIf { it in THREATENED },
        referencePhoto = info?.images?.photo
            ?.takeIf { CataloguePhotoPolicy.creditedUrl(it.url, it.author, it.licence) != null },
        silhouette = info?.images?.silhouettes?.firstOrNull(),
        nearby = nearby,
    )
}

/** Near Threatened, and worse. */
private val THREATENED = setOf("NT", "VU", "EN", "CR", "EW", "EX")

/** An album may list a subspecies apart, and then its sightings are not on the page of the species. */
private fun GameContent.belongsTo(taxonId: Long, observation: Observation): Boolean {
    val guide = guideOf(observation)
    return if (guide != null && taxonId in guide.rarity) guideTaxon(guide, observation) == taxonId
    else isOf(observation, taxonId)
}

/**
 * The album a species page belongs to: the one it was opened from, then where the species was seen,
 * then where it can still be found. Null when it was seen only where there is no album.
 */
internal fun speciesRegion(
    listedIn: List<String>,
    seenIn: List<String>,
    seen: Boolean,
    requested: String?,
    current: String?,
): String? {
    if (requested != null && (requested in listedIn || requested in seenIn)) return requested
    val choices = if (seen) seenIn else listedIn
    return current?.takeIf { it in choices } ?: choices.firstOrNull()
}

private fun Observation.toSighting(hiddenFromMap: Set<String>, placeNames: Map<String, String>): SpeciesSighting {
    val latitude = latitude
    val longitude = longitude
    val place = if (latitude == null || longitude == null || obscured || uuid in hiddenFromMap) null
    else PlaceRequest(latitude, longitude)
    return SpeciesSighting(
        uuid = uuid,
        day = observedOn?.let(LocalDate::parse),
        photoUrl = photoUrl,
        place = place,
        placeName = place?.let { placeNames[PlaceKeys.of(it.latitude, it.longitude)] },
    )
}
