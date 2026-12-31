package com.wildlife.feasibility

/**
 * Maps a Linnaean class to the app's normalized, filterable group key.
 *
 * The same vocabulary serves two sources: the frozen catalogue's `taxonClass` and
 * iNaturalist's `iconic_taxon_name`, which agree on the five groups of vertebrates. Group keys are what
 * `assets/taxon-glyphs/` is named by, so anything that will draw a silhouette must go
 * through here first — passing a raw "Aves" to the silhouette loader finds no asset and
 * renders nothing at all, with no error.
 *
 * Lives in the data layer rather than in a ViewModel because parsing normalizes at the
 * boundary now, and a UI-layer function cannot be called from the API client.
 */
fun taxonGroupForClass(taxonClass: String?): String? = when (taxonClass) {
    "Mammalia" -> "mammals"
    "Aves" -> "birds"
    "Reptilia" -> "reptiles"
    "Amphibia" -> "amphibians"
    "Actinopterygii", "Chondrichthyes", "Myxini", "Petromyzonti" -> "fish"
    "Insecta", "Arachnida", "Mollusca", "Malacostraca" -> INVERTEBRATES
    // Already normalized, e.g. a value restored from the nearby cache.
    "mammals", "birds", "reptiles", "amphibians", "fish", INVERTEBRATES -> taxonClass
    else -> null
}

/** The group that has series of its own although the catalogues hardly list any. */
const val INVERTEBRATES = "invertebrates"

/** What iNaturalist reports for an animal of none of its larger groups, such as a crab or a shark. */
const val OTHER_ANIMALS = "Animalia"

data class NearbySpecies(
    val taxonId: Long,
    val commonName: String?,
    val scientificName: String,
    val taxonGroup: String?,
    val observationCount: Int,
    /**
     * The taxon's default photo, straight off the species_counts response.
     *
     * Carried unfiltered; [CataloguePhotoPolicy.creditedUrl] decides whether it may actually be
     * shown. The licence and attribution travel with it because that decision cannot be made
     * without them, and a URL that arrives without its licence must never be rendered.
     */
    val photoUrl: String? = null,
    val photoAttribution: String? = null,
    val photoLicenseCode: String? = null,
) {
    /**
     * The photo for a surface that shows a credit line, which is the wider set.
     *
     * Callers must render [tileAttribution] alongside it; a tile that shows this URL without
     * the credit is a licence breach, not a layout choice.
     */
    fun tilePhotoUrl(): String? =
        CataloguePhotoPolicy.creditedUrl(photoUrl, photoAttribution, photoLicenseCode)

    /** The credit that must appear with [tilePhotoUrl], shortened to one narrow line. */
    fun tileAttribution(): String? {
        if (tilePhotoUrl() == null) return null
        return CataloguePhotoPolicy.compactCredit(photoAttribution, photoLicenseCode)
    }
}

