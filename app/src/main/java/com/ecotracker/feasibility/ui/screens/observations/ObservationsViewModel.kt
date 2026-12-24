package com.wildlife.feasibility.ui.screens.observations

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.AccountStore
import com.wildlife.feasibility.ObservationRegion
import com.wildlife.feasibility.ObservationStore
import com.wildlife.feasibility.ObservationSync
import com.wildlife.feasibility.PlaceLabeler
import com.wildlife.feasibility.PlaceRequest
import com.wildlife.feasibility.SyncedObservation
import com.wildlife.feasibility.VerifiedAccount
import com.wildlife.feasibility.ui.ProjectionLoadGate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Lists the user's public observations. New ones are created in iNaturalist.
 */
class ObservationsViewModel(application: Application) : AndroidViewModel(application) {
    private val accountStore = AccountStore(application)
    private val observationStore = ObservationStore(application)
    private val placeLabeler by lazy { PlaceLabeler(application) }

    private var observations: List<SyncedObservation> = emptyList()
    private var regionsByObservationUuid: Map<String, ObservationRegion> = emptyMap()
    private var account: VerifiedAccount? = null
    private var placeNames: Map<String, String> = emptyMap()
    private var syncing = false
    private var message: String? = null
    private var taxonFilter: Long? = null
    private var stateJob: Job? = null
    private val stateGate = ProjectionLoadGate()

    var uiState by mutableStateOf(ObservationsUiState(isLoading = true))
        private set

    init {
        reload()
    }

    /** Species Detail opens this screen filtered; the shell clears the filter on a plain open. */
    fun setTaxonFilter(taxonId: Long?) {
        if (taxonFilter == taxonId) return
        taxonFilter = taxonId
        projectUi()
    }

    fun refresh() = reload()

    override fun onCleared() {
        observationStore.close()
        super.onCleared()
    }

    private fun reload() {
        val revision = stateGate.next()
        val syncingSnapshot = syncing
        val messageSnapshot = message
        val filterSnapshot = taxonFilter
        val placesSnapshot = placeNames
        stateJob?.cancel()
        uiState = uiState.copy(isLoading = true)
        stateJob = viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                val loadedAccount = accountStore.verified()
                val loadedObservations = loadedAccount?.let {
                    observationStore.observations(it.userId)
                }.orEmpty()
                val loadedRegions = loadedAccount?.let { linked ->
                    loadedObservations.mapNotNull { observation ->
                        observationStore.observationRegion(linked.userId, observation.uuid)
                    }.associateBy(ObservationRegion::observationUuid)
                }.orEmpty()
                ObservationReload(
                    observations = loadedObservations,
                    regions = loadedRegions,
                    account = loadedAccount,
                    state = ObservationsProjection.build(
                        loadedObservations, loadedAccount, syncingSnapshot, messageSnapshot, filterSnapshot,
                        placesSnapshot, loadedRegions,
                    ).copy(isLoading = false),
                )
            }
            if (!stateGate.isLatest(revision)) return@launch
            observations = loaded.observations
            regionsByObservationUuid = loaded.regions
            account = loaded.account
            uiState = loaded.state
            requestPlaces()
        }
    }

    private fun projectUi() {
        val revision = stateGate.next()
        val observationsSnapshot = observations
        val accountSnapshot = account
        val syncingSnapshot = syncing
        val messageSnapshot = message
        val filterSnapshot = taxonFilter
        val placesSnapshot = placeNames
        val regionsSnapshot = regionsByObservationUuid
        stateJob?.cancel()
        stateJob = viewModelScope.launch {
            val projected = withContext(Dispatchers.Default) {
                ObservationsProjection.build(
                    observationsSnapshot, accountSnapshot, syncingSnapshot, messageSnapshot, filterSnapshot,
                    placesSnapshot, regionsSnapshot,
                )
            }
            if (stateGate.isLatest(revision)) uiState = projected.copy(isLoading = false)
        }
    }

    /** Reverse-geocodes any new coordinates in the background, then re-projects with the names. */
    private fun requestPlaces() {
        val requests = buildList {
            observations.forEach { o ->
                if (o.latitude != null && o.longitude != null) add(PlaceRequest(o.latitude, o.longitude))
            }
        }
        if (requests.isEmpty()) return
        val sourceRevision = stateGate.next()
        placeLabeler.ensureResolved(requests) { resolved ->
            viewModelScope.launch {
                if (!stateGate.isLatest(sourceRevision)) return@launch
                placeNames = resolved
                projectUi()
            }
        }
    }

    fun sync() {
        if (syncing) return
        syncing = true
        message = "Checking iNaturalist…"
        reload()
        viewModelScope.launch {
            message = try {
                ObservationSync.run(getApplication(), force = true)
                "Up to date. Observations appear here once iNaturalist has uploaded them."
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                "Could not check iNaturalist: ${error.message ?: "try again later"}"
            }
            syncing = false
            reload()
        }
    }

    private data class ObservationReload(
        val observations: List<SyncedObservation>,
        val regions: Map<String, ObservationRegion>,
        val account: VerifiedAccount?,
        val state: ObservationsUiState,
    )
}
