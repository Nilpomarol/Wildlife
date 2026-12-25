package com.wildlife.feasibility

enum class EncounterRarity { UNKNOWN, COMMON, UNCOMMON, RARE, VERY_RARE }

data class InstalledRegionalCatalogue(val regionKey: String, val displayName: String, val version: String)

data class InstalledRegionalTaxon(
    val taxonId: Long,
    val commonName: String,
    val scientificName: String,
    val rarity: EncounterRarity,
    val taxonClass: String,
    /** The [AlbumSeries] it belongs to in this region. */
    val seriesKey: String = "",
    /** Its fixed number in this region's album. */
    val albumNumber: Int = 0,
    val catalanName: String? = null,
    val englishName: String? = null,
)

/** A text of the catalogue in the two languages of the app. */
data class CatalogueText(val catalan: String, val english: String)

/** A group of similar species, such as Waders. The same in every region. */
data class AlbumSeries(val key: String, val group: String, val name: CatalogueText)

data class InstalledRegionalAchievement(val label: String, val taxonIds: Set<Long>)
