package com.wildlife.feasibility.ui.screens.speciesdetail

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.CataloguePhotoPolicy
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.ObservationDensitySnapshot
import com.wildlife.feasibility.ObservationDensityStore
import com.wildlife.feasibility.RegionContextStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.SpeciesImage
import com.wildlife.feasibility.data.SpeciesInfo
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.taxonGroupForClass
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

const val TAXON_ID_KEY = "species_taxon_id"
const val TAXON_LABEL_KEY = "species_fallback_label"
const val REGION_KEY = "species_region_key"

data class SpeciesDetailObservation(
    val uuid: String,
    val observedAtMs: Long?,
    val qualityGrade: String,
    val photoUrl: String?,
)

data class SpeciesRegionalContext(
    val regionName: String,
    val rarity: EncounterRarity,
    val achievementLabels: Set<String> = emptySet(),
)

data class SpeciesDetailUiState(
    val taxonId: Long,
    val commonName: String,
    val scientificName: String? = null,
    val taxonGroup: String? = null,
    val familyName: String? = null,
    val aboutSummary: String? = null,
    val wikipediaUrl: String? = null,
    val conservationStatus: String? = null,
    /** Leads the page and always shows its credit. Null when no photo may be reused. */
    val referencePhoto: SpeciesImage? = null,
    /** From the closest match to the broadest. */
    val silhouettes: List<SpeciesImage> = emptyList(),
    /** The drawing inside the app, shown until something better loads. */
    val fallbackSilhouetteGroup: String? = null,
    val observations: List<SpeciesDetailObservation> = emptyList(),
    val regionalContext: SpeciesRegionalContext? = null,
    val isLoading: Boolean = false,
    /** Missing information is being fetched; what is stored is already on screen. */
    val updating: Boolean = false,
    val updateMessage: String? = null,
    val errorMessage: String? = null,
    val observationDensity: ObservationDensitySnapshot? = null,
    val observationDensityLoading: Boolean = false,
    val observationDensityMessage: String? = null,
) {
    val observed: Boolean get() = observations.isNotEmpty()
    val researchGrade: Boolean get() = observations.any { it.qualityGrade == "research" }
    val personalPhotoUrl: String? get() = observations.firstNotNullOfOrNull { it.photoUrl }
    val referencePhotoCredit: String?
        get() = referencePhoto?.let {
            CataloguePhotoPolicy.creditedAttribution(it.url, it.author, it.licence)
        }
}

internal object SpeciesDetailProjection {
    /**
     * Works for any species the user has seen, in a guide or not. What the guides and iNaturalist
     * leave out comes from the user's own [observations], or stays unknown.
     */
    fun build(
        taxonId: Long,
        fallbackLabel: String?,
        info: SpeciesInfo?,
        observations: List<Observation>,
    ): SpeciesDetailUiState {
        // A subspecies carries its own name, so prefer a sighting named after the species.
        val named = observations.firstOrNull { it.taxonId == taxonId } ?: observations.firstOrNull()
        val taxonClass = info?.taxonClass ?: named?.iconicTaxon
        val scientificName = info?.scientificName ?: named?.scientificName
        val label = info?.commonName ?: named?.commonName ?: fallbackLabel?.ifBlank { null }
            ?: scientificName ?: "Unknown species"
        return SpeciesDetailUiState(
            taxonId = taxonId,
            commonName = label,
            scientificName = scientificName,
            taxonGroup = taxonClass?.let(::friendlyTaxonGroup),
            familyName = info?.family,
            aboutSummary = info?.summary,
            wikipediaUrl = info?.wikipediaUrl,
            conservationStatus = info?.conservationStatus,
            referencePhoto = info?.images?.photo?.takeIf {
                CataloguePhotoPolicy.creditedUrl(it.url, it.author, it.licence) != null
            },
            silhouettes = info?.images?.silhouettes.orEmpty(),
            fallbackSilhouetteGroup = taxonGroupForClass(taxonClass),
            observations = observations.map {
                SpeciesDetailObservation(it.uuid, it.observedDateMs, it.qualityGrade, it.photoUrl)
            },
        )
    }

    private fun friendlyTaxonGroup(group: String): String = when (group) {
        "Mammalia" -> "Mammals"
        "Aves" -> "Birds"
        "Reptilia" -> "Reptiles"
        "Amphibia" -> "Amphibians"
        "Actinopterygii" -> "Ray-finned fish"
        "Insecta" -> "Insects"
        "Arachnida" -> "Arachnids"
        "Mollusca" -> "Molluscs"
        "Animalia" -> "Animals"
        "Plantae" -> "Plants"
        else -> group
    }
}

/** Chooses optional regional context without making catalogue membership a detail-page gate. */
internal object SpeciesDetailRegionSelection {
    fun select(
        installedRegionKeys: Set<String>,
        containingRegionKeys: List<String>,
        observedRegionKeys: List<String>,
        requestedRegionKey: String?,
        currentRegionKey: String?,
    ): String? {
        val relevant = (containingRegionKeys + observedRegionKeys).toSet()
        requestedRegionKey
            ?.takeIf { it in installedRegionKeys && it in relevant }
            ?.let { return it }
        currentRegionKey
            ?.takeIf { it in installedRegionKeys && it in observedRegionKeys }
            ?.let { return it }
        return observedRegionKeys.firstOrNull { it in installedRegionKeys }
            ?: currentRegionKey?.takeIf {
                it in installedRegionKeys && it in containingRegionKeys
            }
            ?: containingRegionKeys.firstOrNull { it in installedRegionKeys }
    }
}

/** Which region a species page is about, and the sightings that belong on it. */
internal fun speciesDetailState(
    taxonId: Long,
    fallbackLabel: String?,
    requestedRegionKey: String?,
    currentRegionKey: String?,
    info: SpeciesInfo?,
    snapshot: Snapshot,
    catalogue: Catalogue,
): SpeciesDetailUiState {
    val content = snapshot.content
    val sightings = snapshot.observations.filter { !it.captive && content.isOf(it, taxonId) }
    val region = SpeciesDetailRegionSelection.select(
        installedRegionKeys = catalogue.guides.mapTo(linkedSetOf()) { it.regionKey },
        containingRegionKeys = content.guides.filter { taxonId in it.rarity }.map { it.regionKey },
        observedRegionKeys = sightings.mapNotNull { content.guideOf(it)?.regionKey }.distinct(),
        requestedRegionKey = requestedRegionKey,
        currentRegionKey = currentRegionKey,
    )
    // Opened from a guide, the page answers for that region. Otherwise it shows every sighting.
    val shown = if (region != null && region == requestedRegionKey) {
        sightings.filter { content.regionOf(it) == region }
    } else {
        sightings
    }
    val guide = content.guides.firstOrNull { it.regionKey == region }
    return SpeciesDetailProjection.build(taxonId, fallbackLabel, info, shown).copy(
        regionalContext = guide?.rarity?.get(taxonId)?.let { rarity ->
            SpeciesRegionalContext(
                regionName = catalogue.regionNames.getValue(guide.regionKey),
                rarity = rarity,
                achievementLabels = catalogue.achievements(guide.regionKey)
                    .filter { taxonId in it.taxonIds }
                    .mapTo(linkedSetOf()) { it.label },
            )
        },
    )
}

class SpeciesDetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {
    private val taxonId = savedStateHandle.get<Long>(TAXON_ID_KEY) ?: -1L
    private val fallbackLabel = savedStateHandle.get<String>(TAXON_LABEL_KEY)
    private val requestedRegionKey = savedStateHandle.get<String>(REGION_KEY)
    private val repository = WildlifeRepository.get(application)
    private var loading: Job? = null
    private var updating: Job? = null
    private var densityLoading: Job? = null

    var uiState by mutableStateOf(emptyState().copy(isLoading = true))
        private set

    init {
        load()
        update()
    }

    fun retry() {
        if (uiState.errorMessage != null) load()
        update()
    }

    fun retryObservationDensity() {
        if (densityLoading?.isActive != true) {
            densityLoading = viewModelScope.launch { loadObservationDensity(force = true) }
        }
    }

    private fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            combine(repository.species(taxonId), repository.snapshot) { info, snapshot ->
                val catalogue = Catalogue.get(getApplication())
                speciesDetailState(
                    taxonId = taxonId,
                    fallbackLabel = fallbackLabel,
                    requestedRegionKey = requestedRegionKey,
                    currentRegionKey = RegionContextStore(getApplication())
                        .currentRegionKey(catalogue.guides.mapTo(HashSet()) { it.regionKey }),
                    info = info,
                    snapshot = snapshot,
                    catalogue = catalogue,
                )
            }
                .catch { emit(emptyState().copy(errorMessage = "Species details could not be read.")) }
                .flowOn(Dispatchers.IO)
                .collect { loaded ->
                    uiState = loaded.copy(
                        updating = uiState.updating,
                        updateMessage = uiState.updateMessage,
                        observationDensity = uiState.observationDensity,
                        observationDensityLoading = uiState.observationDensityLoading,
                        observationDensityMessage = uiState.observationDensityMessage,
                    )
                }
        }
    }

    /** Fetches what the guides leave out. The page never waits for it. */
    private fun update() {
        if (updating?.isActive == true) return
        uiState = uiState.copy(updating = true, updateMessage = null)
        updating = viewModelScope.launch {
            val message = try {
                repository.downloadSpecies(taxonId)
                null
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                "iNaturalist could not be reached, so some information may be missing."
            }
            uiState = uiState.copy(updating = false, updateMessage = message)
            if (uiState.observationDensity == null && densityLoading?.isActive != true) {
                densityLoading = launch { loadObservationDensity(force = false) }
            }
        }
    }

    private suspend fun loadObservationDensity(force: Boolean) {
        uiState = uiState.copy(observationDensityLoading = true, observationDensityMessage = null)
        val result = withContext(Dispatchers.IO) {
            ObservationDensityStore(getApplication()).load(taxonId, force)
        }
        uiState = uiState.copy(
            observationDensity = result.snapshot,
            observationDensityLoading = false,
            observationDensityMessage = when {
                result.stale -> "Showing stored observation density; iNaturalist could not be reached."
                result.snapshot == null -> "Public observation density could not be loaded."
                result.snapshot.cells.isEmpty() ->
                    "No mappable research-grade observations were found in this sample."
                else -> null
            },
        )
    }

    private fun emptyState() =
        SpeciesDetailUiState(taxonId = taxonId, commonName = fallbackLabel ?: "Species")
}
