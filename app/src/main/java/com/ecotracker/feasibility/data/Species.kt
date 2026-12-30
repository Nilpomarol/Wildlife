package com.wildlife.feasibility.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** A reusable image together with everything needed to credit it. */
data class SpeciesImage(
    val url: String,
    val thumbnailUrl: String = url,
    val author: String?,
    val licence: String,
    val sourceUrl: String?,
    /** What a silhouette really shows: often the family rather than the species itself. */
    val shownTaxon: String? = null,
    val shownRank: String? = null,
    /** At least as high as wide, so a 4:3 frame has to cut a lot of it. */
    val upright: Boolean = false,
)

/** The images chosen for one species. [silhouettes] go from the closest match to the broadest. */
data class SpeciesImages(
    val photo: SpeciesImage? = null,
    val silhouettes: List<SpeciesImage> = emptyList(),
)

/** What a species page shows. Anything unknown is null and is never guessed. */
data class SpeciesInfo(
    val taxonId: Long,
    val scientificName: String,
    val commonName: String?,
    /** Class such as `Aves`, or the broader group iNaturalist reports, such as `Insecta`. */
    val taxonClass: String?,
    val family: String?,
    val summary: String?,
    val wikipediaUrl: String?,
    /** Global IUCN code, such as `lc`. */
    val conservationStatus: String?,
    val images: SpeciesImages = SpeciesImages(),
) {
    /** Fills only the gaps, so the reviewed guide content always wins. */
    fun completedBy(other: SpeciesInfo?): SpeciesInfo = if (other == null) this else copy(
        commonName = commonName ?: other.commonName,
        taxonClass = taxonClass ?: other.taxonClass,
        family = family ?: other.family,
        summary = summary ?: other.summary,
        wikipediaUrl = if (summary != null) wikipediaUrl else other.wikipediaUrl,
        conservationStatus = conservationStatus ?: other.conservationStatus,
        images = images.copy(photo = images.photo ?: other.images.photo),
    )
}

/** Basic information downloaded from iNaturalist for a species the guides do not describe. */
@Entity(tableName = "species")
data class DownloadedSpecies(
    @PrimaryKey val taxonId: Long,
    val scientificName: String,
    val commonName: String?,
    val taxonClass: String?,
    val family: String?,
    val summary: String?,
    val wikipediaUrl: String?,
    val conservationStatus: String?,
    val photoUrl: String?,
    val photoAuthor: String?,
    val photoLicence: String?,
    val photoSourceUrl: String?,
    val downloadedAtMs: Long,
) {
    fun toInfo() = SpeciesInfo(
        taxonId = taxonId,
        scientificName = scientificName,
        commonName = commonName,
        taxonClass = taxonClass,
        family = family,
        summary = summary,
        wikipediaUrl = wikipediaUrl,
        conservationStatus = conservationStatus,
        images = SpeciesImages(
            photo = if (photoUrl == null || photoLicence == null) null else {
                SpeciesImage(
                    url = photoUrl,
                    author = photoAuthor,
                    licence = photoLicence,
                    sourceUrl = photoSourceUrl,
                )
            },
        ),
    )
}
