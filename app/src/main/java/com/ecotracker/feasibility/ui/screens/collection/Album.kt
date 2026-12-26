package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.AlbumSeries
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.InstalledRegionalTaxon
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.taxonGroupForClass
import com.wildlife.feasibility.ui.album.GeoPoint
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.silhouette
import com.wildlife.feasibility.ui.screens.map.PersonalObservationMapProjection
import java.time.LocalDate

/** One species of an album and what the user has seen of it in that region. */
@Immutable
data class AlbumEntry(
    val card: SpeciesCardModel,
    val scientificName: String,
    /** Common names other than the one on the card. */
    val otherNames: List<String> = emptyList(),
    /** Null for a species outside the catalogue. */
    val seriesKey: String? = null,
    val sightings: Int = 0,
    /** The day it was found, or null when no sighting has a date. */
    val foundOn: LocalDate? = null,
) {
    val taxonId: Long get() = card.taxonId
    val found: Boolean get() = card.found

    internal val searchName by lazy { SearchText(card.name) }
    internal val searchOtherNames by lazy { (otherNames + scientificName - card.name).map(::SearchText) }
}

@Immutable
data class SeriesProgress(val series: AlbumSeries, val entries: List<AlbumEntry>) {
    val found: Int = entries.count(AlbumEntry::found)
    val total: Int get() = entries.size
}

/** One region: every species of its catalogue, and apart from them the others the user saw there. */
@Immutable
data class Album(
    val regionKey: String,
    /** By album number. */
    val entries: List<AlbumEntry>,
    /** Seen here although the catalogue does not list them. Never part of a total. */
    val outside: List<AlbumEntry>,
    val series: List<SeriesProgress>,
    val essentials: List<AlbumEntry>,
    val icons: List<AlbumEntry>,
    val firstFoundOn: LocalDate?,
    /** The middle of each area of about 10 km with sightings. Never an exact place. */
    val places: List<GeoPoint>,
) {
    val found: Int = entries.count(AlbumEntry::found)
    val total: Int get() = entries.size

    /** @param group null for all of them. */
    fun foundIn(group: String?): Int = entries.count { it.found && (group == null || it.card.group == group) }

    /** The series closest to completion, among those with something found. */
    fun mostAdvanced(limit: Int): List<SeriesProgress> =
        series.filter { it.found > 0 }.sortedByDescending { it.found.toFloat() / it.total }.take(limit)
}

/** Species seen in regions that have no album yet. */
@Immutable
data class WithoutAlbum(val regions: List<CatalogueText> = emptyList(), val species: List<AlbumEntry> = emptyList())

/**
 * The album of every region. A sighting counts only in the region where it was made. Captive
 * animals do not count, and a sighting without a species is not a card.
 */
internal fun albums(snapshot: Snapshot, catalogue: Catalogue, hiddenFromMap: Set<String> = emptySet()): List<Album> {
    val sightingsByRegion = snapshot.collected().groupBy(snapshot.content::regionOf)
    val namedTaxa = catalogue.namedTaxa()
    return snapshot.content.guides.map { guide ->
        val sightings = sightingsByRegion[guide.regionKey].orEmpty()
        val byTaxon = sightings.groupBy { snapshot.content.guideTaxon(guide, it) }
        val entries = catalogue.taxa(guide.regionKey).sortedBy { it.albumNumber }.map { taxon ->
            val own = byTaxon[taxon.taxonId].orEmpty()
            AlbumEntry(
                card = SpeciesCardModel(
                    taxonId = taxon.taxonId,
                    name = taxon.commonName,
                    group = taxonGroupForClass(taxon.taxonClass).orEmpty(),
                    number = taxon.albumNumber,
                    found = own.isNotEmpty(),
                    nameIsScientific = taxon.hasNoCommonName,
                    photoUrl = own.bestPhoto(),
                    icon = taxon.taxonId in guide.icons,
                    silhouette = catalogue.images[taxon.taxonId]?.silhouette(),
                ),
                scientificName = taxon.scientificName,
                otherNames = listOfNotNull(taxon.catalanName, taxon.englishName) - taxon.commonName,
                seriesKey = taxon.seriesKey,
                sightings = own.size,
                foundOn = own.firstDay(),
            )
        }
        val byId = entries.associateBy(AlbumEntry::taxonId)
        val bySeries = entries.groupBy(AlbumEntry::seriesKey)
        Album(
            regionKey = guide.regionKey,
            entries = entries,
            outside = withoutNumber(byTaxon[null].orEmpty(), snapshot.content, namedTaxa),
            series = catalogue.series.mapNotNull { series -> bySeries[series.key]?.let { SeriesProgress(series, it) } },
            essentials = guide.essentials.mapNotNull(byId::get),
            icons = guide.icons.mapNotNull(byId::get),
            firstFoundOn = byTaxon.filterKeys { it != null }.values.flatten().firstDay(),
            places = PersonalObservationMapProjection.build(sightings, hiddenFromMap).cells
                .map { GeoPoint(it.longitude.toFloat(), it.latitude.toFloat()) },
        )
    }
}

internal fun withoutAlbum(snapshot: Snapshot, catalogue: Catalogue): WithoutAlbum {
    val open = snapshot.content.guides.map { it.regionKey }.toSet()
    val sightings = snapshot.collected()
        .groupBy(snapshot.content::regionOf)
        .filterKeys { it != null && it !in open }
    return WithoutAlbum(
        regions = sightings.keys.mapNotNull(catalogue.regionTexts::get).sortedBy { it.catalan },
        species = withoutNumber(sightings.values.flatten(), snapshot.content, catalogue.namedTaxa()),
    )
}

private fun Snapshot.collected() = observations.filter { !it.captive && it.speciesId != null }

internal fun Catalogue.namedTaxa(): Map<Long, InstalledRegionalTaxon> =
    guides.flatMap { taxa(it.regionKey) }.associateBy { it.taxonId }

/** Species that are in no album, one entry for each. */
internal fun withoutNumber(
    sightings: List<Observation>,
    content: GameContent,
    namedTaxa: Map<Long, InstalledRegionalTaxon>,
): List<AlbumEntry> = sightings.groupBy { content.collectionTaxon(it)!! }.map { (taxonId, own) ->
    val taxon = namedTaxa[taxonId]
    // A subspecies carries its own name, so prefer a sighting named after the species.
    val named = own.firstOrNull { it.taxonId == it.speciesId } ?: own.first()
    val scientificName = taxon?.scientificName ?: named.scientificName.orEmpty()
    val commonName = taxon?.commonName?.takeUnless { taxon.hasNoCommonName } ?: named.commonName
    AlbumEntry(
        card = SpeciesCardModel(
            taxonId = taxonId,
            name = commonName ?: scientificName,
            group = taxonGroupForClass(taxon?.taxonClass ?: named.iconicTaxon).orEmpty(),
            number = null,
            found = true,
            nameIsScientific = commonName == null,
            photoUrl = own.bestPhoto(),
        ),
        scientificName = scientificName,
        otherNames = listOfNotNull(taxon?.englishName),
        sightings = own.size,
        foundOn = own.firstDay(),
    )
}.sortedBy { it.searchName.folded }

private val InstalledRegionalTaxon.hasNoCommonName get() = catalanName == null && englishName == null

/** The newest photo of a confirmed sighting, or else the newest one. Expects the newest first. */
private fun List<Observation>.bestPhoto(): String? =
    firstOrNull { it.photoUrl != null && it.qualityGrade == "research" }?.photoUrl
        ?: firstNotNullOfOrNull(Observation::photoUrl)

private fun List<Observation>.firstDay(): LocalDate? = mapNotNull(Observation::observedOn).minOrNull()?.let(LocalDate::parse)
