package com.wildlife.feasibility.ui.screens.species

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.NearbyCachePolicy
import com.wildlife.feasibility.NearbyDiscoveryStore
import com.wildlife.feasibility.PlaceLabeler
import com.wildlife.feasibility.RegionContextStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/** @param regionKey gives the page its colours before its content is ready. */
@Immutable
data class SpeciesUiState(
    val regionKey: String? = null,
    val page: SpeciesPage? = null,
    val failed: Boolean = false,
    /** iNaturalist could not be asked for what the catalogue leaves out. */
    val updateFailed: Boolean = false,
)

class SpeciesViewModel(
    application: Application,
    arguments: SavedStateHandle,
) : AndroidViewModel(application) {
    private val taxonId: Long = checkNotNull(arguments[TAXON])
    private val label: String? = arguments[LABEL]
    private val requestedRegion: String? = arguments[REGION]
    private val repository = WildlifeRepository.get(application)
    private val placeLabeler = PlaceLabeler(application)
    private val placeNames = MutableStateFlow(placeLabeler.snapshot())
    private var loading: Job? = null
    private var updating: Job? = null

    var uiState by mutableStateOf(SpeciesUiState(requestedRegion))
        private set

    init {
        retry()
    }

    fun retry() {
        if (uiState.page == null) load()
        update()
    }

    private fun load() {
        loading?.cancel()
        uiState = uiState.copy(failed = false)
        loading = viewModelScope.launch {
            combine(
                repository.species(taxonId), repository.snapshot, repository.hiddenFromMap, placeNames,
            ) { info, snapshot, hidden, names ->
                val catalogue = Catalogue.get(getApplication())
                speciesPage(
                    taxonId = taxonId,
                    label = label,
                    requestedRegion = requestedRegion,
                    currentRegion = RegionContextStore(getApplication())
                        .currentRegionKey(catalogue.guides.mapTo(HashSet()) { it.regionKey }),
                    info = info,
                    snapshot = snapshot,
                    catalogue = catalogue,
                    hiddenFromMap = hidden,
                    placeNames = names,
                    nearby = reportedNearby(),
                )
            }
                .flowOn(Dispatchers.IO)
                .catch { uiState = uiState.copy(failed = true) }
                .collect { page ->
                    uiState = uiState.copy(regionKey = page.regionKey, page = page)
                    placeLabeler.ensureResolved(page.sightings.mapNotNull(SpeciesSighting::place)) {
                        placeNames.value = it
                    }
                }
        }
    }

    /** What the last nearby search found, while it is recent. It never searches again. */
    private fun reportedNearby(): ReportedNearby? = NearbyDiscoveryStore(getApplication()).load()
        ?.takeIf {
            NearbyCachePolicy.isFresh(
                it, System.currentTimeMillis(), LocalDate.now().monthValue, null, null, it.radiusKm,
            )
        }
        ?.let { found ->
            found.species.firstOrNull { it.taxonId == taxonId }
                ?.let { ReportedNearby(it.observationCount, found.radiusKm) }
        }

    /** Asks for what the catalogue leaves out. The page never waits for it. */
    private fun update() {
        if (updating?.isActive == true) return
        uiState = uiState.copy(updateFailed = false)
        updating = viewModelScope.launch {
            try {
                repository.downloadSpecies(taxonId)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                uiState = uiState.copy(updateFailed = true)
            }
        }
    }

    companion object {
        const val TAXON = "taxon"
        const val LABEL = "label"
        const val REGION = "region"
    }
}
