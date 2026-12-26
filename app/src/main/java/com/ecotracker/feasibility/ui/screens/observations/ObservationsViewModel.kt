package com.wildlife.feasibility.ui.screens.observations

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.ObservationSync
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/** Lists the user's public observations. New ones are created in iNaturalist. */
class ObservationsViewModel(application: Application) : AndroidViewModel(application) {
    private var syncing = false
    private var message: String? = null

    var uiState by mutableStateOf(ObservationsUiState(isLoading = true))
        private set

    init {
        viewModelScope.launch {
            val repository = WildlifeRepository.get(application)
            combine(repository.snapshot, repository.placeNames) { snapshot, places ->
                ObservationsProjection.build(
                    snapshot.observations, snapshot.content, Catalogue.get(application).regionNames,
                    snapshot.account, places,
                )
            }
                .catch { emit(ObservationsUiState(message = "Your observations could not be read.")) }
                .flowOn(Dispatchers.IO)
                .collect { uiState = it.copy(syncing = syncing, message = message ?: it.message) }
        }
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
}
