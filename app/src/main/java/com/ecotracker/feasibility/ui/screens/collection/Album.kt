package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.AlbumSeries
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.INVERTEBRATES
import com.wildlife.feasibility.InstalledRegionalTaxon
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.taxonGroupForClass
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.silhouette
import java.time.LocalDate

/** One species of an album and what the user has seen of it in that region. */
@Immutable
data class AlbumEntry(
    val card: SpeciesCardModel,
    val scientificName: String,
    /** Common names other than the one on the card. */
    val otherNames: List<String> = emptyList(),
    /** Null for a species that no series of this album has a place for. */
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

/** The species whose drawing stands for a series: one with a drawing of its own, and the best known of them. */
internal val List<AlbumEntry>.face: SpeciesCardModel
    get() = minWith(
        compareBy(
            { it.card.silhouette?.exact != true }, { it.card.silhouette == null }, { !it.card.icon && !it.card.essential },
            { it.card.rarity?.takeIf { rarity -> rarity != EncounterRarity.UNKNOWN }?.ordinal ?: Int.MAX_VALUE },
        ),
    ).card

/** Whether a filter by [rarities] shows it. None of them means all the species, also the ones without a level. */
internal fun SpeciesCardModel.isOf(rarities: Set<EncounterRarity>): Boolean = rarities.isEmpty() || rarity in rarities

/** Whether it says that it is outside the catalogue. An invertebrate does not: its series says it for all of them. */
internal val SpeciesCardModel.isOutside: Boolean get() = found && number == null && group != INVERTEBRATES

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
    /** The ones that this catalogue does not have, but something in [outside] belongs to. */
    val seriesOutside: List<SeriesProgress> = emptyList(),
) {
    val found: Int = entries.count(AlbumEntry::found)
    val total: Int get() = entries.size

    /** Found here and in no catalogue, but in a series of their own. */
    val invertebrates: Int = outside.count { it.card.group == INVERTEBRATES }

    /** The species that fill in the landscape. */
    val inLandscape: Int get() = found + invertebrates

    fun has(group: String): Boolean = (entries.asSequence() + outside).any { it.card.group == group }

    /**
     * How many of the catalogue the page shows with that filter. [group] is null for all of them.
     * The invertebrates are the ones of no catalogue too, because nearly all of them are.
     */
    fun count(group: String?, filter: FoundFilter, rarities: Set<EncounterRarity> = emptySet()): Int =
        (if (group == INVERTEBRATES) entries + outside else entries).count { (group == null || it.card.group == group) && it.card.isOf(rarities) && (filter == FoundFilter.ALL || it.found == (filter == FoundFilter.FOUND)) }
}

/**
 * The album of every region. A sighting counts only in the region where it was made. Captive
 * animals do not count, and a sighting without a species is not a card.
 */
internal fun albums(snapshot: Snapshot, catalogue: Catalogue): List<Album> {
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
                    essential = taxon.taxonId in guide.essentials,
                    rarity = taxon.rarity,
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
        val outside = withoutNumber(byTaxon[null].orEmpty(), snapshot, catalogue, namedTaxa)
        val outsideSeries = outside.mapTo(HashSet(), AlbumEntry::seriesKey) - bySeries.keys
        Album(
            regionKey = guide.regionKey,
            entries = entries,
            outside = outside,
            seriesOutside = catalogue.series.filter { it.key in outsideSeries }.map { SeriesProgress(it, emptyList()) },
            series = catalogue.series.mapNotNull { series -> bySeries[series.key]?.let { SeriesProgress(series, it) } },
            essentials = guide.essentials.mapNotNull(byId::get),
            icons = guide.icons.mapNotNull(byId::get),
        )
    }
}

/** A region of the world, and how many species the user has seen there, in a catalogue or not. */
@Immutable
data class MapRegion(val key: String, val name: CatalogueText, val species: Int)

internal fun mapRegions(snapshot: Snapshot, catalogue: Catalogue): List<MapRegion> {
    val seen = snapshot.collected().groupBy(snapshot.content::regionOf)
        .mapValues { (_, own) -> own.mapTo(HashSet()) { snapshot.content.collectionTaxon(it) }.size }
    return catalogue.regionTexts.map { (key, name) -> MapRegion(key, name, seen[key] ?: 0) }
}

/**
 * With lists that are complete, to see how the map shows them without finding every animal. Only in
 * debug builds. Nothing is stored.
 */
internal fun CollectionUiState.withCompleteRegions(): CollectionUiState {
    fun List<AlbumEntry>.first(many: Int) = mapIndexed { i, entry -> if (i < many) entry.copy(card = entry.card.copy(found = true)) else entry }
    return copy(
        albums = albums.mapIndexed { i, album ->
            album.copy(
                entries = album.entries.first(listOf(300, 120).getOrElse(i) { 30 }),
                icons = if (i == 1) album.icons else album.icons.first(album.icons.size),
                essentials = if (i == 2) album.essentials else album.essentials.first(album.essentials.size),
            )
        },
    )
}

private fun Snapshot.collected() = observations.filter { !it.captive && it.speciesId != null }

internal fun Catalogue.namedTaxa(): Map<Long, InstalledRegionalTaxon> =
    guides.flatMap { taxa(it.regionKey) }.associateBy { it.taxonId }

/** Where a species goes, also when it is in no catalogue. */
internal fun Snapshot.seriesOf(taxonId: Long, namedTaxa: Map<Long, InstalledRegionalTaxon>, catalogue: Catalogue): String? =
    namedTaxa[taxonId]?.seriesKey ?: lineages[taxonId]?.let(catalogue::seriesOf)

/** Species that are in no album, one entry for each. */
internal fun withoutNumber(
    sightings: List<Observation>,
    snapshot: Snapshot,
    catalogue: Catalogue,
    namedTaxa: Map<Long, InstalledRegionalTaxon>,
): List<AlbumEntry> = sightings.groupBy { snapshot.content.collectionTaxon(it)!! }.map { (taxonId, own) ->
    val taxon = namedTaxa[taxonId]
    // A subspecies carries its own name, so prefer a sighting named after the species.
    val named = own.firstOrNull { it.taxonId == it.speciesId } ?: own.first()
    val scientificName = taxon?.scientificName ?: named.scientificName.orEmpty()
    val commonName = taxon?.commonName?.takeUnless { taxon.hasNoCommonName } ?: named.commonName
    val series = snapshot.seriesOf(taxonId, namedTaxa, catalogue)
    val groupOfSeries = catalogue.groupOfSeries[series]
    // iNaturalist does not say the group of a crab or a shark, but their series does.
    val group = taxonGroupForClass(taxon?.taxonClass ?: named.iconicTaxon) ?: groupOfSeries.orEmpty()
    AlbumEntry(
        card = SpeciesCardModel(
            taxonId = taxonId,
            name = commonName ?: scientificName,
            group = group,
            number = null,
            found = true,
            nameIsScientific = commonName == null,
            photoUrl = own.bestPhoto(),
        ),
        scientificName = scientificName,
        otherNames = listOfNotNull(taxon?.englishName),
        seriesKey = series.takeIf { groupOfSeries == group },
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
