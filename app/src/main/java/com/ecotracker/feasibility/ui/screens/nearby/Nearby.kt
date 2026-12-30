package com.wildlife.feasibility.ui.screens.nearby

import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.CachedNearbyDiscovery
import com.wildlife.feasibility.CataloguePhotoPolicy
import com.wildlife.feasibility.NearbySpecies
import com.wildlife.feasibility.data.SpeciesImages
import com.wildlife.feasibility.ui.screens.collection.Album
import com.wildlife.feasibility.ui.screens.collection.AlbumEntry
import com.wildlife.feasibility.ui.screens.records.Goal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** A species still to find that others have reported near the user. */
@Immutable
data class Reported(
    val entry: AlbumEntry,
    /** This month, counting every year. */
    val observations: Int,
    val inGoal: Boolean,
    /** Null without a photo whose licence allows it. */
    val photo: CreditedPhoto?,
)

/** A photo by someone else. The [credit] is always shown with it. */
@Immutable
data class CreditedPhoto(val url: String, val largeUrl: String, val credit: String)

/** What the last search found, set against the album of the region where it was made. */
@Immutable
data class NearbyResults(
    val regionKey: String,
    val radiusKm: Int,
    val month: Int,
    val searchedOn: LocalDate,
    /** First those of the goal, and then the most reported. */
    val toFind: List<Reported>,
    val found: List<AlbumEntry>,
    /** The town, when the phone knows it. */
    val place: String? = null,
)

/** Species that are not in the [album] are left out. */
internal fun nearbyResults(
    last: CachedNearbyDiscovery,
    album: Album,
    goal: Goal?,
    images: Map<Long, SpeciesImages>,
): NearbyResults {
    val entries = album.entries.associateBy(AlbumEntry::taxonId)
    val inGoal = goal?.entries.orEmpty().mapTo(HashSet(), AlbumEntry::taxonId)
    val seen = last.species.mapNotNull { species -> entries[species.taxonId]?.let { it to species } }
    return NearbyResults(
        regionKey = album.regionKey,
        radiusKm = last.radiusKm,
        place = last.place,
        month = last.month,
        searchedOn = Instant.ofEpochMilli(last.fetchedAtMs).atZone(ZoneId.systemDefault()).toLocalDate(),
        toFind = seen.filter { (entry, _) -> !entry.found }
            .map { (entry, species) ->
                Reported(
                    entry, species.observationCount, entry.taxonId in inGoal,
                    images[entry.taxonId]?.credited() ?: species.credited(),
                )
            }
            .sortedWith(compareByDescending(Reported::inGoal).thenByDescending(Reported::observations)),
        found = seen.map { it.first }.filter(AlbumEntry::found),
    )
}

private fun SpeciesImages.credited(): CreditedPhoto? = photo?.run {
    val small = CataloguePhotoPolicy.creditedUrl(thumbnailUrl, author, licence) ?: return null
    CreditedPhoto(small, url, CataloguePhotoPolicy.compactCredit(author, licence) ?: return null)
}

/** The photo iNaturalist sends with the answer, for a species whose catalogue photo is missing. */
private fun NearbySpecies.credited(): CreditedPhoto? =
    tilePhotoUrl()?.let { CreditedPhoto(it, it, tileAttribution() ?: return null) }
