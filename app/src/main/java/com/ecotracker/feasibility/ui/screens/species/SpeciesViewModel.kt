package com.wildlife.feasibility.ui.screens.species

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.AppSettings
import com.wildlife.feasibility.GeoBounds
import com.wildlife.feasibility.NearbyCachePolicy
import com.wildlife.feasibility.NearbyDiscoveryStore
import com.wildlife.feasibility.ObservationDensityStore
import com.wildlife.feasibility.RegionContextStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.album.GeoPoint
import com.wildlife.feasibility.ui.album.readRegionCorners
import java.time.LocalDate
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** @param regionKey gives the page its colours before its content is ready. */
@Immutable
data class SpeciesUiState(
    val regionKey: String? = null,
    val page: SpeciesPage? = null,
    val failed: Boolean = false,
    /** Null when there is no region or sighting to ask about. */
    val common: CommonAreas? = null,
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
    private var loading: Job? = null
    private var updating: Job? = null
    private var askingCommon: Job? = null
    private val settings = AppSettings(application)

    var uiState by mutableStateOf(SpeciesUiState(requestedRegion))
        private set

    init {
        retry()
    }

    fun retry() {
        if (uiState.page == null) load()
        update()
        askCommon()
    }

    private fun load() {
        loading?.cancel()
        uiState = uiState.copy(failed = false)
        loading = viewModelScope.launch {
            combine(
                repository.species(taxonId), repository.snapshot, repository.hiddenFromMap, repository.placeNames,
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
                .map { page -> page to (uiState.common ?: page.corners()?.let { CommonAreas(it, pastYear = settings.pastYear) }) }
                .flowOn(Dispatchers.IO)
                .catch { uiState = uiState.copy(failed = true) }
                .collect { (page, common) ->
                    val first = uiState.common == null
                    uiState = uiState.copy(regionKey = page.regionKey, page = page, common = uiState.common ?: common)
                    if (first) askCommon()
                }
        }
    }

    /** The region of the page, or else some room around where the user saw it. */
    private fun SpeciesPage.corners(): List<GeoPoint>? {
        val region = regionKey?.let { readRegionCorners(getApplication())[it] }
        return when {
            region != null -> region.toList()
            areas.isNotEmpty() -> listOf(
                GeoPoint(areas.minOf { it.longitude } - AROUND_DEGREES, areas.minOf { it.latitude } - AROUND_DEGREES),
                GeoPoint(areas.maxOf { it.longitude } + AROUND_DEGREES, areas.maxOf { it.latitude } + AROUND_DEGREES),
            )
            else -> null
        }
    }

    /** For every species, until the user changes it again. */
    fun showPastYear(pastYear: Boolean) {
        settings.pastYear = pastYear
        val common = uiState.common ?: return
        askingCommon?.cancel()
        askingCommon = null
        uiState = uiState.copy(common = common.copy(areas = null, pastYear = pastYear))
        askCommon()
    }

    /** Asks where other people see it, once. */
    private fun askCommon() {
        val common = uiState.common ?: return
        if (common.areas != null || askingCommon?.isActive == true) return
        uiState = uiState.copy(common = common.copy(failed = false))
        val (from, to) = common.corners
        val bounds = GeoBounds(
            floor(from.longitude).toInt().coerceAtLeast(-180), floor(from.latitude).toInt().coerceAtLeast(-90),
            ceil(to.longitude).toInt().coerceAtMost(180), ceil(to.latitude).toInt().coerceAtMost(90),
        )
        askingCommon = viewModelScope.launch {
            val store = ObservationDensityStore(getApplication())
            val stored = withContext(Dispatchers.IO) { store.stored(taxonId, bounds, common.pastYear) }
            if (stored != null) uiState = uiState.copy(common = common.copy(areas = commonAreas(stored)))
            val cells = withContext(Dispatchers.IO) { store.load(taxonId, bounds, common.pastYear) }
            // A newer answer is for the next time, so that the map does not change while it is looked at.
            if (stored == null) uiState = uiState.copy(common = common.copy(areas = cells?.let(::commonAreas), failed = cells == null))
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
        private const val AROUND_DEGREES = 5f
    }
}
