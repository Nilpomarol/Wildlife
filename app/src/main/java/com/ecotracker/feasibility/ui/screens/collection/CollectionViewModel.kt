package com.wildlife.feasibility.ui.screens.collection

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.CollectionProjection
import com.wildlife.feasibility.CollectionSpecies
import com.wildlife.feasibility.ExtraDiscoveryProjection
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.taxonGroupForClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

data class CollectionUiState(
    val linked: Boolean = false,
    val entries: List<CollectionSpecies> = emptyList(),
    val observationCount: Int = 0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

/** The user's own species from every region. What is still missing belongs to Explore. */
class CollectionViewModel(application: Application) : AndroidViewModel(application) {
    private var loading: Job? = null

    var uiState by mutableStateOf(CollectionUiState(isLoading = true))
        private set

    init {
        load()
    }

    /** Only needed after an error: otherwise the screen follows the stored data by itself. */
    fun load() {
        loading?.cancel()
        uiState = uiState.copy(isLoading = true, errorMessage = null)
        loading = viewModelScope.launch {
            WildlifeRepository.get(getApplication()).snapshot
                .map { collectionState(it, Catalogue.get(getApplication())) }
                .catch { emit(CollectionUiState(errorMessage = "Your collection could not be read.")) }
                .flowOn(Dispatchers.IO)
                .collect { uiState = it }
        }
    }
}

internal fun collectionState(snapshot: Snapshot, catalogue: Catalogue): CollectionUiState {
    val extras = ExtraDiscoveryProjection
        .contextsByTaxon(snapshot.observations, snapshot.content, catalogue.guides)
    val guideTaxa = catalogue.guides.flatMap { catalogue.taxa(it.regionKey) }.associateBy { it.taxonId }
    val entries = CollectionProjection.species(snapshot.observations, snapshot.content).map { entry ->
        val guideTaxon = guideTaxa[entry.taxonId]
        val silhouettes = catalogue.images[entry.taxonId]?.silhouettes.orEmpty()
        entry.copy(
            label = guideTaxon?.commonName ?: entry.label,
            scientificName = guideTaxon?.scientificName ?: entry.scientificName,
            taxonGroup = taxonGroupForClass(guideTaxon?.taxonClass) ?: entry.taxonGroup,
            silhouetteUrl = silhouettes.firstOrNull()?.thumbnailUrl,
            silhouetteFallbackUrl = silhouettes.getOrNull(1)?.thumbnailUrl,
            silhouetteMatchRank = silhouettes.firstOrNull()?.shownRank,
            // Rarity and standing belong to one region, so only Explore shows them.
            extraDiscoveryContexts = extras[entry.taxonId].orEmpty(),
        )
    }
    return CollectionUiState(
        linked = snapshot.account != null,
        entries = entries.sortedBy { it.label.lowercase() },
        observationCount = snapshot.observations.count { !it.captive },
    )
}
