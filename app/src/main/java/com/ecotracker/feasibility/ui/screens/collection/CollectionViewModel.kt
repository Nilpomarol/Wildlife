package com.wildlife.feasibility.ui.screens.collection

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.OpenAlbum
import com.wildlife.feasibility.RegionContextStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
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
    val withoutAlbum: WithoutAlbum = WithoutAlbum(),
) {
    val album: Album? get() = album(open?.regionKey)

    fun album(regionKey: String?): Album? = albums.firstOrNull { it.regionKey == regionKey }
}

/** Finding the region of the phone, which only happens when the user asks for it. */
enum class Locating { IDLE, SEARCHING, DENIED, FAILED, NO_ALBUM }

/** @param seriesKey where to go in the album: a series, [OUTSIDE], or null for the top. */
data class AlbumJump(val regionKey: String, val seriesKey: String?) {
    companion object {
        const val OUTSIDE = "outside"
    }
}

class CollectionViewModel(application: Application) : AndroidViewModel(application) {
    private val regionStore = RegionContextStore(application)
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
            val content = combine(repository.snapshot, repository.hiddenFromMap) { snapshot, hidden ->
                val catalogue = Catalogue.get(getApplication())
                CollectionUiState(
                    loading = false,
                    linked = snapshot.account != null,
                    albums = albums(snapshot, catalogue, hidden),
                    withoutAlbum = withoutAlbum(snapshot, catalogue),
                )
            }
            combine(content, regionStore.changes()) { state, _ ->
                state.copy(open = regionStore.openAlbum(state.albums.mapTo(HashSet(), Album::regionKey)))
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

    fun jumped() {
        jump = null
    }
}
