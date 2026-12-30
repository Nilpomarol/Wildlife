package com.wildlife.feasibility.ui.screens.nearby

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.CachedNearbyDiscovery
import com.wildlife.feasibility.GoalStore
import com.wildlife.feasibility.INaturalistClient
import com.wildlife.feasibility.NearbyCachePolicy
import com.wildlife.feasibility.NearbyDiscoveryStore
import com.wildlife.feasibility.PlaceLabeler
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.records.goal
import com.wildlife.feasibility.ui.screens.records.latestRegion
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Why the last search gave nothing. The results before it stay on the page. */
enum class NearbyProblem { DENIED, NO_LOCATION, NO_ALBUM, CONNECTION }

@Immutable
data class NearbyUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    /** From finding the phone until the results are on the page. */
    val searching: Boolean = false,
    val problem: NearbyProblem? = null,
    /** Null until the first search. */
    val results: NearbyResults? = null,
)

class NearbyViewModel(application: Application) : AndroidViewModel(application) {
    private val store = NearbyDiscoveryStore(application)
    private val last = MutableStateFlow<CachedNearbyDiscovery?>(null)
    private var loading: Job? = null
    private var searching: Job? = null

    var uiState by mutableStateOf(NearbyUiState())
        private set

    init {
        load()
    }

    /** Only needed after an error: otherwise the page follows the stored data by itself. */
    fun load() {
        loading?.cancel()
        uiState = uiState.copy(loading = true, failed = false)
        loading = viewModelScope.launch {
            last.compareAndSet(null, withContext(Dispatchers.IO) { store.load() })
            combine(
                WildlifeRepository.get(getApplication()).snapshot, last, GoalStore(getApplication()).chosen,
            ) { snapshot, last, chosenGoal ->
                val catalogue = Catalogue.get(getApplication())
                val albums = albums(snapshot, catalogue)
                last?.let { albums.firstOrNull { album -> album.regionKey == it.regionKey } }
                    ?.let { nearbyResults(last, it, goal(albums, snapshot.latestRegion(), chosenGoal), catalogue.images) }
            }
                .flowOn(Dispatchers.IO)
                .catch { uiState = uiState.copy(loading = false, failed = true) }
                .collect {
                    uiState = uiState.copy(
                        loading = false, results = it,
                        searching = uiState.searching && searching?.isCompleted != true,
                    )
                }
        }
    }

    /** The user asked for a search, and the phone is finding out where it is. */
    fun locating() {
        searching = null
        uiState = uiState.copy(searching = true, problem = null)
    }

    fun failed(problem: NearbyProblem) {
        uiState = uiState.copy(searching = false, problem = problem)
    }

    /** @param regionKey the region of the phone, or null when it has no album. */
    fun search(latitude: Double, longitude: Double, regionKey: String?, radiusKm: Int = NEARBY_KM) {
        if (searching?.isActive == true) return
        if (regionKey == null) return failed(NearbyProblem.NO_ALBUM)
        locating()
        searching = viewModelScope.launch {
            try {
                val found = withContext(Dispatchers.IO) {
                    val month = LocalDate.now().monthValue
                    CachedNearbyDiscovery(
                        latitude, longitude, radiusKm, month,
                        species = INaturalistClient().nearbySpecies(latitude, longitude, radiusKm, month),
                        fetchedAtMs = System.currentTimeMillis(),
                        regionKey = regionKey,
                    ).also(store::save)
                }
                last.value = found
                namePlace(found)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                failed(NearbyProblem.CONNECTION)
            }
        }
    }

    /** On its own, so that the results do not wait for it. */
    private fun namePlace(found: CachedNearbyDiscovery) = viewModelScope.launch {
        val place = withContext(Dispatchers.IO) { PlaceLabeler(getApplication()).nameOf(found.latitude, found.longitude) }
        val named = found.copy(place = place ?: return@launch)
        if (last.compareAndSet(found, named)) store.save(named)
    }

    /**
     * Searches again, as far as the last time, when those results are no longer good here and now. It does nothing for a
     * user who never searched.
     */
    fun refresh(latitude: Double, longitude: Double, regionKey: String?) {
        val last = last.value ?: return
        val fresh = NearbyCachePolicy.isFresh(
            last, System.currentTimeMillis(), LocalDate.now().monthValue, latitude, longitude, last.radiusKm,
        )
        if (!fresh) search(latitude, longitude, regionKey, last.radiusKm)
    }

    /** Called when the user deletes all local data. */
    fun forget() {
        last.value = null
        uiState = uiState.copy(searching = false, problem = null)
    }
}

const val NEARBY_KM = 25

/** As far as the page looks, and what it offers when there is nothing new closer. */
const val NEARBY_FAR_KM = 50

internal val NEARBY_DISTANCES = listOf(10, NEARBY_KM, NEARBY_FAR_KM)
