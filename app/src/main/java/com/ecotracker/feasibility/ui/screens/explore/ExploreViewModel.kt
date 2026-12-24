package com.wildlife.feasibility.ui.screens.explore

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.CollectionProjection
import com.wildlife.feasibility.CollectionSpecies
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.ExtraDiscoveryContext
import com.wildlife.feasibility.ExtraDiscoveryProjection
import com.wildlife.feasibility.INaturalistClient
import com.wildlife.feasibility.InstalledRegionalAchievement
import com.wildlife.feasibility.InstalledRegionalCatalogue
import com.wildlife.feasibility.InstalledRegionalTaxon
import com.wildlife.feasibility.NearbyCachePolicy
import com.wildlife.feasibility.NearbyDiscoveryStore
import com.wildlife.feasibility.NearbySpecies
import com.wildlife.feasibility.ProgressionProjection
import com.wildlife.feasibility.ProgressionState
import com.wildlife.feasibility.ProgressionStore
import com.wildlife.feasibility.RegionContextStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.SpeciesImages
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.taxonGroupForClass
import com.wildlife.feasibility.ui.components.SpeciesCardModel
import com.wildlife.feasibility.ui.components.SpeciesCardPhotoKind
import com.wildlife.feasibility.ui.components.SpeciesCardRarity
import com.wildlife.feasibility.ui.components.SpeciesCardStatus
import com.wildlife.feasibility.ui.screens.map.PersonalObservationMap
import com.wildlife.feasibility.ui.screens.map.PersonalObservationMapProjection
import com.wildlife.feasibility.ui.screens.map.RegionalMapProgress
import com.wildlife.feasibility.ui.screens.map.toMapProgress
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ExploreSpecies(
    val taxonId: Long,
    val taxonGroup: String?,
    val commonName: String?,
    val scientificName: String,
    val observed: Boolean,
    val encounterRarity: EncounterRarity? = null,
    val card: SpeciesCardModel,
    /** Guide photo for Near me, which has room for its credit. The guide grid never shows it. */
    val referencePhotoUrl: String? = null,
    val referencePhotoAttribution: String? = null,
    val referencePhotoLicenseCode: String? = null,
)

/** The frozen regional content pack currently used by Explore. */
data class RegionalExploreCatalogue(
    val regionKey: String,
    val displayName: String,
    val version: String,
    val speciesCount: Int,
)

data class ExploreUiState(
    val isLoading: Boolean = false,
    val browsedCatalogue: RegionalExploreCatalogue? = null,
    val installedCatalogues: List<InstalledRegionalCatalogue> = emptyList(),
    val entries: List<ExploreSpecies> = emptyList(),
    /** Species found outside the browsed guide; excluded from all guide totals. */
    val extraDiscoveries: List<ExploreSpecies> = emptyList(),
    val achievements: List<InstalledRegionalAchievement> = emptyList(),
    val observedRegionalTaxa: Set<Long> = emptySet(),
    val totalXp: Int = 0,
    val progression: ProgressionState? = null,
    /** Current-region entries used only to scope and decorate Home/Explore Near me results. */
    val nearbyCatalogueEntries: List<ExploreSpecies> = emptyList(),
    val accountLinked: Boolean = false,
    val personalMap: PersonalObservationMap = PersonalObservationMapProjection.build(emptyList()),
    val regionalMapProgress: List<RegionalMapProgress> = emptyList(),
    val nearby: NearbyDiscoveryState = NearbyDiscoveryState(),
    val errorMessage: String? = null,
) {
    val observedCount: Int get() = entries.count(ExploreSpecies::observed)
}

data class NearbyDiscoveryState(
    val requested: Boolean = false,
    val loading: Boolean = false,
    val species: List<NearbySpecies> = emptyList(),
    val errorMessage: String? = null,
    val radiusKm: Int = 25,
    /** When this answer was fetched, so the UI can say how old it is. Null when never searched. */
    val fetchedAtMs: Long? = null,
    /** True while showing a restored answer that has not been re-checked this session. */
    val fromCache: Boolean = false,
)

internal object ExploreProjection {
    /** One entry per guide species. [found] holds the sightings that fill each entry. */
    fun regionalEntries(
        taxa: List<InstalledRegionalTaxon>,
        found: Map<Long, List<Observation>>,
        images: Map<Long, SpeciesImages> = emptyMap(),
        achievements: List<InstalledRegionalAchievement> = emptyList(),
    ): List<ExploreSpecies> {
        val achievementTypesByTaxon = achievements
            .flatMap { achievement -> achievement.taxonIds.map { it to achievement.label } }
            .groupBy({ it.first }, { it.second })
        return taxa.map { taxon ->
            val sightings = found[taxon.taxonId]
            val photo = images[taxon.taxonId]?.photo
            val silhouettes = images[taxon.taxonId]?.silhouettes.orEmpty()
            // The grid stays silhouette-first: the only photographs in it are the user's own.
            val personalPhoto = sightings?.firstNotNullOfOrNull(Observation::photoUrl)
            val status = when {
                sightings == null -> SpeciesCardStatus.NONE
                sightings.any { it.qualityGrade == "research" } -> SpeciesCardStatus.RESEARCH_GRADE
                else -> SpeciesCardStatus.OBSERVED
            }
            ExploreSpecies(
                taxonId = taxon.taxonId,
                taxonGroup = taxonGroupForClass(taxon.taxonClass),
                commonName = taxon.commonName,
                scientificName = taxon.scientificName,
                observed = sightings != null,
                encounterRarity = taxon.rarity,
                card = SpeciesCardModel(
                    key = "taxon:${taxon.taxonId}",
                    collected = sightings != null,
                    label = taxon.commonName,
                    supportingText = taxon.scientificName,
                    photoUrl = personalPhoto,
                    photoKind = personalPhoto?.let { SpeciesCardPhotoKind.PERSONAL },
                    photoAttribution = null,
                    silhouetteUrl = silhouettes.firstOrNull()?.thumbnailUrl,
                    silhouetteFallbackUrl = silhouettes.getOrNull(1)?.thumbnailUrl,
                    silhouetteMatchRank = silhouettes.firstOrNull()?.shownRank,
                    fallbackSilhouetteGroup = taxonGroupForClass(taxon.taxonClass),
                    supportingTextItalic = true,
                    status = status,
                    rarity = when (taxon.rarity) {
                        EncounterRarity.COMMON -> SpeciesCardRarity.COMMON
                        EncounterRarity.UNCOMMON -> SpeciesCardRarity.UNCOMMON
                        EncounterRarity.RARE -> SpeciesCardRarity.RARE
                        EncounterRarity.VERY_RARE -> SpeciesCardRarity.VERY_RARE
                        EncounterRarity.UNKNOWN -> null
                    },
                    regionalEssential = "essentials" in achievementTypesByTaxon[taxon.taxonId].orEmpty(),
                    regionalIcon = "icons" in achievementTypesByTaxon[taxon.taxonId].orEmpty(),
                ),
                referencePhotoUrl = photo?.thumbnailUrl,
                referencePhotoAttribution = photo?.author,
                referencePhotoLicenseCode = photo?.licence,
            )
        }
    }

    fun extraEntries(
        entries: List<CollectionSpecies>,
        images: Map<Long, SpeciesImages> = emptyMap(),
        context: ExtraDiscoveryContext,
    ): List<ExploreSpecies> = entries.mapNotNull { collected ->
        val taxonId = collected.taxonId ?: return@mapNotNull null
        val silhouettes = images[taxonId]?.silhouettes.orEmpty()
        val commonName = collected.label
        val scientificName = collected.scientificName ?: "Scientific name unavailable"
        val group = collected.taxonGroup
        val photo = collected.photoUrl
        ExploreSpecies(
            taxonId = taxonId,
            taxonGroup = group,
            commonName = commonName,
            scientificName = scientificName,
            observed = true,
            encounterRarity = null,
            card = SpeciesCardModel(
                key = "extra:${context.regionKey}:${context.catalogueVersion}:$taxonId",
                label = commonName,
                supportingText = scientificName,
                photoUrl = photo,
                photoKind = photo?.let { SpeciesCardPhotoKind.PERSONAL },
                silhouetteUrl = silhouettes.firstOrNull()?.thumbnailUrl,
                silhouetteFallbackUrl = silhouettes.getOrNull(1)?.thumbnailUrl,
                silhouetteMatchRank = silhouettes.firstOrNull()?.shownRank,
                fallbackSilhouetteGroup = group,
                supportingTextItalic = scientificName != "Scientific name unavailable",
                collected = true,
                status = if (collected.bestQualityGrade == "research") {
                    SpeciesCardStatus.RESEARCH_GRADE
                } else {
                    SpeciesCardStatus.OBSERVED
                },
                extraDiscoveryLabel = "Extra",
                extraDiscoveryDescription =
                    "Extra discovery in ${context.regionName}, catalogue ${context.catalogueVersion}",
            ),
        )
    }.sortedBy { (it.commonName ?: it.scientificName).lowercase() }
}

internal object NearbyDiscoveryProjection {
    fun withinCatalogue(
        nearby: List<NearbySpecies>,
        catalogue: List<ExploreSpecies>,
    ): List<NearbySpecies> {
        val catalogueTaxa = catalogue.mapTo(hashSetOf(), ExploreSpecies::taxonId)
        return nearby.filter { it.taxonId in catalogueTaxa }
    }

    fun withGuideImages(
        nearby: List<NearbySpecies>,
        catalogue: List<ExploreSpecies>,
    ): List<NearbySpecies> {
        val cards = catalogue.associateBy(ExploreSpecies::taxonId)
        return nearby.map { species ->
            val entry = cards[species.taxonId]
            val card = entry?.card
            val referencePhotoUrl = entry?.referencePhotoUrl
            species.copy(
                // Most default photos on iNaturalist have licences that do not allow reuse here,
                // so the guide's own photo comes first.
                photoUrl = referencePhotoUrl ?: species.photoUrl,
                photoAttribution = if (referencePhotoUrl != null) {
                    entry?.referencePhotoAttribution
                } else {
                    species.photoAttribution
                },
                photoLicenseCode = if (referencePhotoUrl != null) {
                    entry?.referencePhotoLicenseCode
                } else {
                    species.photoLicenseCode
                },
                personalPhotoUrl = card?.photoUrl
                    .takeIf { card?.photoKind == SpeciesCardPhotoKind.PERSONAL },
                silhouetteUrl = card?.silhouetteUrl ?: card?.silhouetteFallbackUrl,
                silhouetteMatchRank = card?.silhouetteMatchRank,
            )
        }
    }
}

class ExploreViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WildlifeRepository.get(application)
    private val catalogue = Catalogue.get(application)
    private val regionStore = RegionContextStore(application)
    private val nearbyStore = NearbyDiscoveryStore(application)
    private val ready = CompletableDeferred<Unit>()
    private var loading: Job? = null

    /** As found, before the guide's images and the user's own photos are added. */
    private var nearby = NearbyDiscoveryState()

    var uiState by mutableStateOf(ExploreUiState(isLoading = true))
        private set

    init {
        viewModelScope.launch {
            // Home and Explore open with the last answer rather than with a button.
            withContext(Dispatchers.IO) { nearbyStore.load() }?.let { cached ->
                if (nearby.requested) return@let
                nearby = NearbyDiscoveryState(
                    requested = true,
                    species = cached.species,
                    radiusKm = cached.radiusKm,
                    fetchedAtMs = cached.fetchedAtMs,
                    fromCache = true,
                )
            }
            load()
        }
    }

    /** Only needed after an error: otherwise the screen follows the stored data by itself. */
    fun load() {
        loading?.cancel()
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        val progression = ProgressionStore(getApplication())
        loading = viewModelScope.launch {
            combine(
                repository.snapshot,
                repository.hiddenFromMap,
                regionStore.changes(),
                progression.changes(),
            ) { snapshot, hidden, _, _ ->
                val installed = catalogue.guides.map { it.regionKey }
                exploreState(
                    snapshot = snapshot,
                    catalogue = catalogue,
                    browsedKey = checkNotNull(regionStore.browsedRegionKey(installed)),
                    currentKey = regionStore.currentRegionKey(installed.toSet()),
                    hiddenFromMap = hidden,
                    selectedLevelKey = snapshot.account
                        ?.let { progression.selectedLevelKey(it.userId) },
                )
            }
                .catch { emit(ExploreUiState(errorMessage = "The species guides could not be read.")) }
                .flowOn(Dispatchers.IO)
                .collect { loaded ->
                    uiState = loaded.copy(nearby = nearby.withImages(loaded))
                    if (loaded.browsedCatalogue != null) ready.complete(Unit)
                }
        }
    }

    /** Browsing another guide never changes the current region, which comes from the location. */
    fun selectRegion(regionKey: String) = regionStore.selectBrowsedRegion(regionKey)

    fun setObservationMapVisible(observationUuid: String, visible: Boolean) {
        viewModelScope.launch { repository.setHiddenFromMap(observationUuid, hidden = !visible) }
    }

    /**
     * Re-runs the search only if the cached answer no longer applies here and now.
     *
     * [latitude]/[longitude] are null when the caller could not read a location without
     * prompting. Without a coordinate there is nothing to search with, so the last answer stays
     * up rather than being replaced by an error the user cannot act on.
     */
    fun refreshNearbyIfStale(latitude: Double?, longitude: Double?) {
        if (latitude == null || longitude == null) return
        viewModelScope.launch {
            ready.await()
            if (nearby.loading) return@launch
            val stale = withContext(Dispatchers.IO) {
                nearbyStore.load()?.let { cached ->
                    !NearbyCachePolicy.isFresh(
                        cached = cached,
                        nowMs = System.currentTimeMillis(),
                        currentMonth = LocalDate.now().monthValue,
                        currentLatitude = latitude,
                        currentLongitude = longitude,
                        radiusKm = nearby.radiusKm,
                    )
                } ?: false
            }
            if (stale && !nearby.loading) discoverNearby(latitude, longitude)
        }
    }

    fun nearbyLocationStarted() {
        if (nearby.loading) return
        showNearby(nearby.copy(requested = true, loading = true, errorMessage = null))
    }

    fun nearbyLocationFailed(message: String) =
        showNearby(nearby.copy(requested = true, loading = false, errorMessage = message))

    /** Called when the user deletes all local data. */
    fun forgetNearby() = showNearby(NearbyDiscoveryState())

    fun discoverNearby(latitude: Double, longitude: Double) {
        nearbyLocationStarted()
        viewModelScope.launch {
            ready.await()
            val guide = uiState.nearbyCatalogueEntries
            val radiusKm = nearby.radiusKm
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val month = LocalDate.now().monthValue
                    val species = NearbyDiscoveryProjection.withinCatalogue(
                        INaturalistClient().nearbySpecies(latitude, longitude, radiusKm, month), guide,
                    )
                    val fetchedAtMs = System.currentTimeMillis()
                    nearbyStore.save(
                        latitude = latitude,
                        longitude = longitude,
                        radiusKm = radiusKm,
                        month = month,
                        fetchedAtMs = fetchedAtMs,
                        species = species,
                    )
                    species to fetchedAtMs
                }
            }
            showNearby(
                result.fold(
                    onSuccess = { (species, fetchedAtMs) ->
                        nearby.copy(
                            loading = false,
                            species = species,
                            fetchedAtMs = fetchedAtMs,
                            fromCache = false,
                        )
                    },
                    // A failed check is no reason to discard an answer that was good a moment ago.
                    onFailure = { error ->
                        nearby.copy(
                            loading = false,
                            errorMessage = error.message
                                ?: "Nearby species could not be checked. Try again with coverage.",
                        )
                    },
                ),
            )
        }
    }

    private fun showNearby(state: NearbyDiscoveryState) {
        nearby = state
        uiState = uiState.copy(nearby = state.withImages(uiState))
    }

    private fun NearbyDiscoveryState.withImages(loaded: ExploreUiState) = copy(
        species = NearbyDiscoveryProjection.withGuideImages(species, loaded.nearbyCatalogueEntries),
    )
}

internal fun exploreState(
    snapshot: Snapshot,
    catalogue: Catalogue,
    browsedKey: String,
    currentKey: String?,
    hiddenFromMap: Set<String> = emptySet(),
    selectedLevelKey: String? = null,
): ExploreUiState {
    val content = snapshot.content
    fun entriesOf(regionKey: String): List<ExploreSpecies> {
        val guide = content.guides.first { it.regionKey == regionKey }
        val found = snapshot.observations
            .filter { !it.captive && content.regionOf(it) == regionKey }
            .mapNotNull { observation -> content.guideTaxon(guide, observation)?.let { it to observation } }
            .groupBy({ it.first }, { it.second })
        return ExploreProjection.regionalEntries(
            taxa = catalogue.taxa(regionKey),
            found = found,
            images = catalogue.images,
            achievements = catalogue.achievements(regionKey),
        )
    }

    val browsed = catalogue.guides.first { it.regionKey == browsedKey }
    val entries = entriesOf(browsedKey)
    val extraContext = ExtraDiscoveryContext(browsed.regionKey, browsed.displayName, browsed.version)
    val extraTaxa = ExtraDiscoveryProjection
        .contextsByTaxon(snapshot.observations, content, catalogue.guides)
        .filterValues { extraContext in it }.keys
    val inRegion = snapshot.observations.filter { content.regionOf(it) == browsedKey }
    return ExploreUiState(
        browsedCatalogue = RegionalExploreCatalogue(
            regionKey = browsed.regionKey,
            displayName = browsed.displayName,
            version = browsed.version,
            speciesCount = entries.size,
        ),
        installedCatalogues = catalogue.guides,
        entries = entries,
        extraDiscoveries = ExploreProjection.extraEntries(
            entries = CollectionProjection.species(inRegion, content).filter { it.taxonId in extraTaxa },
            images = catalogue.images,
            context = extraContext,
        ),
        achievements = catalogue.achievements(browsedKey),
        observedRegionalTaxa = snapshot.progress.regions
            .firstOrNull { it.guide.regionKey == browsedKey }?.found.orEmpty(),
        totalXp = snapshot.progress.xp,
        progression = snapshot.account?.let {
            ProgressionProjection.project(snapshot.progress.xp, selectedLevelKey = selectedLevelKey)
        },
        nearbyCatalogueEntries = when (currentKey) {
            null, browsedKey -> entries
            else -> entriesOf(currentKey)
        },
        accountLinked = snapshot.account != null,
        personalMap = PersonalObservationMapProjection.build(snapshot.observations, hiddenFromMap),
        regionalMapProgress = snapshot.progress.regions.map {
            it.toMapProgress(catalogue.regionNames.getValue(it.guide.regionKey))
        },
    )
}
