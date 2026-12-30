package com.wildlife.feasibility.ui.screens.collection

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.OpenAlbum
import com.wildlife.feasibility.RecentSearchStore
import com.wildlife.feasibility.RegionContextStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.screens.records.latestRegion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/** What Collection, the regions and the search show. */
@Immutable
data class CollectionUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    val linked: Boolean = false,
    val albums: List<Album> = emptyList(),
    /** Null when only the user can say which album to open. */
    val open: OpenAlbum? = null,
    /** The region of the latest sighting, for a phone that gives no location. */
    val latestRegion: String? = null,
    /** The region where the phone is, if it says so. */
    val here: String? = null,
    /** All of them, also the ones that nobody has made a catalogue for yet. */
    val regions: List<MapRegion> = emptyList(),
    /** Opened from the search, the last one first. */
    val recentTaxa: List<Long> = emptyList(),
) {
    val album: Album? get() = album(open?.regionKey)

    fun album(regionKey: String?): Album? = albums.firstOrNull { it.regionKey == regionKey }
}

/** Finding the region of the phone, when nothing else says which album to open. */
enum class Locating { IDLE, SEARCHING, DENIED, FAILED, NO_ALBUM }

/** @param seriesKey where to go in the album, or null for the top. */
data class AlbumJump(val regionKey: String, val seriesKey: String?)

class CollectionViewModel(application: Application) : AndroidViewModel(application) {
    private val regionStore = RegionContextStore(application)
    private val recentStore = RecentSearchStore(application)
    private var loading: Job? = null

    var uiState by mutableStateOf(CollectionUiState())
        private set

    var locating by mutableStateOf(Locating.IDLE)

    /** Where another page wants Collection to go. */
    var jump by mutableStateOf<AlbumJump?>(null)
        private set

    init {
        load()
    }

    /** Only needed after an error: otherwise the screen follows the stored data by itself. */
    fun load() {
        loading?.cancel()
        uiState = uiState.copy(loading = true, failed = false)
        loading = viewModelScope.launch {
            val repository = WildlifeRepository.get(getApplication())
            val content = repository.snapshot.map { snapshot ->
                val catalogue = Catalogue.get(getApplication())
                CollectionUiState(
                    loading = false,
                    linked = snapshot.account != null,
                    albums = albums(snapshot, catalogue),
                    latestRegion = snapshot.latestRegion(),
                    regions = mapRegions(snapshot, catalogue),
                )
            }
            combine(content, regionStore.changes(), recentStore.taxa) { state, _, recent ->
                val installed = state.albums.mapTo(HashSet(), Album::regionKey)
                state.copy(open = regionStore.openAlbum(installed, state.latestRegion), here = regionStore.here(installed), recentTaxa = recent)
            }
                .catch { emit(CollectionUiState(loading = false, failed = true)) }
                .flowOn(Dispatchers.IO)
                .collect { uiState = it }
        }
    }

    /** Opens an album until the app starts again. The region of the phone stays the same. */
    fun openAlbum(regionKey: String, seriesKey: String? = null) {
        locating = Locating.IDLE
        jump = AlbumJump(regionKey, seriesKey)
        regionStore.selectAlbum(regionKey)
    }

    /** The region that is open, or that is about to be. */
    val openRegion: String? get() = jump?.regionKey ?: uiState.open?.regionKey

    /** Back at a page that had this region open. */
    fun returnTo(regionKey: String) = regionStore.selectAlbum(regionKey)

    fun openedFromSearch(taxonId: Long) = recentStore.opened(taxonId)

    fun jumped() {
        jump = null
    }
}
