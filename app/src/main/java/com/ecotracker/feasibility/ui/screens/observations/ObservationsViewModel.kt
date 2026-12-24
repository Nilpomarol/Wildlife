package com.wildlife.feasibility.ui.screens.observations

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.ObservationSync
import com.wildlife.feasibility.PlaceLabeler
import com.wildlife.feasibility.PlaceRequest
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.WildlifeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Lists the user's public observations. New ones are created in iNaturalist. */
class ObservationsViewModel(application: Application) : AndroidViewModel(application) {
    private val placeLabeler by lazy { PlaceLabeler(application) }
    private val taxonFilter = MutableStateFlow<Long?>(null)
    private val placeNames = MutableStateFlow<Map<String, String>>(emptyMap())
    private var syncing = false
    private var message: String? = null

    var uiState by mutableStateOf(ObservationsUiState(isLoading = true))
        private set

    init {
        viewModelScope.launch {
            combine(
                WildlifeRepository.get(application).snapshot.onEach { findPlaces(it.observations) },
                taxonFilter,
                placeNames,
            ) { snapshot, filter, places ->
                ObservationsProjection.build(
                    snapshot.observations, snapshot.content, Catalogue.get(application).regionNames,
                    snapshot.account, filter, places,
                )
            }
                .catch { emit(ObservationsUiState(message = "Your observations could not be read.")) }
                .flowOn(Dispatchers.IO)
                .collect { uiState = it.copy(syncing = syncing, message = message ?: it.message) }
        }
    }

    /** Species Detail opens this screen filtered; the shell clears the filter on a plain open. */
    fun setTaxonFilter(taxonId: Long?) {
        taxonFilter.value = taxonId
    }

    fun sync() {
        if (syncing) return
        showSync(true, "Checking iNaturalist…")
        viewModelScope.launch {
            val result = try {
                ObservationSync.run(getApplication())
                "Up to date. Observations appear here once iNaturalist has uploaded them."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                "Could not check iNaturalist: ${error.message ?: "try again later"}"
            }
            showSync(false, result)
        }
    }

    private fun showSync(syncing: Boolean, message: String) {
        this.syncing = syncing
        this.message = message
        uiState = uiState.copy(syncing = syncing, message = message)
    }

    /** Looks up place names in the background; the list shows them as they arrive. */
    private fun findPlaces(observations: List<Observation>) {
        val requests = observations.mapNotNull { observation ->
            observation.latitude?.let { latitude ->
                observation.longitude?.let { PlaceRequest(latitude, it) }
            }
        }
        if (requests.isNotEmpty()) placeLabeler.ensureResolved(requests) { placeNames.value = it }
    }
}
