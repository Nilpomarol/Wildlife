package com.wildlife.feasibility.ui.screens.shell

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.CollectionProjection
import com.wildlife.feasibility.CollectionSpecies
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.LocalDataInventory
import com.wildlife.feasibility.LocalDataManager
import com.wildlife.feasibility.PlaceLabeler
import com.wildlife.feasibility.ProgressionLevel
import com.wildlife.feasibility.ProgressionProjection
import com.wildlife.feasibility.ProgressionRules
import com.wildlife.feasibility.ProgressionState
import com.wildlife.feasibility.ProgressionStore
import com.wildlife.feasibility.RegionContextStore
import com.wildlife.feasibility.ShareStore
import com.wildlife.feasibility.XpEventRecord
import com.wildlife.feasibility.XpEventType
import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.game.RegionProgress
import com.wildlife.feasibility.game.RewardType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

data class HomeHighlight(
    val taxonId: Long?,
    val label: String,
    val photoUrl: String?,
    val observedAtMs: Long?,
    val researchGrade: Boolean,
    val observationCount: Int,
    val awaitingSpeciesIdentification: Boolean,
    val scientificName: String? = null,
    val encounterRarity: EncounterRarity? = null,
    val regionSeenIn: String? = null,
)

data class RegionalHomeProgress(
    val regionKey: String = "",
    val displayName: String,
    val observedSpecies: Int,
    val totalSpecies: Int,
    val essentialsObserved: Int,
    val essentialsTotal: Int,
    val iconsObserved: Int,
    val iconsTotal: Int,
)

data class ShellUiState(
    val isLoading: Boolean = false,
    val account: Account? = null,
    val collectionEntries: Int = 0,
    val identifiedSpecies: Int = 0,
    val observations: Int = 0,
    val totalXp: Int = 0,
    val latestDiscovery: HomeHighlight? = null,
    val progression: ProgressionState? = null,
    val observationSyncing: Boolean = false,
    val observationSyncError: String? = null,
    val lastObservationSyncAtMs: Long? = null,
    val observationDataStale: Boolean = true,
    val catalogueSpecies: Int = 0,
    /** Photos were shared with iNaturalist recently and no new observation has appeared yet. */
    val awaitingShared: Boolean = false,
    val localData: LocalDataInventory = LocalDataInventory(),
    val regionalProgress: RegionalHomeProgress? = null,
    /**
     * Every rank in the scheme, earned or not, so Profile can print the whole ladder.
     *
     * It is state rather than something the composable reads off the rules: the screen
     * shows the ladder, it does not decide what is on it.
     */
    val rankLadder: List<ProgressionLevel> = ProgressionRules.levels,
    val errorMessage: String? = null,
)

/** The state behind Home and Profile. It follows the stored data by itself. */
class ShellViewModel(application: Application) : AndroidViewModel(application) {
    private val progression = ProgressionStore(application)
    private val share = ShareStore(application)

    var uiState by mutableStateOf(ShellUiState(isLoading = true))
        private set

    init {
        val repository = WildlifeRepository.get(application)
        val region = RegionContextStore(application)
        viewModelScope.launch { PlaceLabeler(application).keepNamesUpToDate(repository) }
        viewModelScope.launch {
            combine(
                repository.snapshot,
                repository.hiddenFromMap,
                region.changes(),
                progression.changes(),
                share.changes(),
            ) { snapshot, hidden, _, _, _ ->
                val catalogue = Catalogue.get(application)
                shellState(
                    snapshot = snapshot,
                    catalogue = catalogue,
                    currentRegionKey = region
                        .currentRegionKey(catalogue.guides.mapTo(HashSet()) { it.regionKey }),
                    selectedLevelKey = snapshot.account
                        ?.let { progression.selectedLevelKey(it.userId) },
                ).copy(
                    awaitingShared = share.isWaiting(ShareStore.REMINDER_MS),
                    localData = LocalDataManager(application)
                        .inventory(snapshot, hidden.size, catalogue.speciesCount),
                )
            }
                .catch { emit(ShellUiState(errorMessage = "Your data on this phone could not be read.")) }
                .flowOn(Dispatchers.IO)
                .collect { loaded ->
                    uiState = loaded.copy(
                        observationSyncing = uiState.observationSyncing,
                        observationSyncError = uiState.observationSyncError,
                    )
                }
        }
    }

    fun observationSyncStarted() = showSync(syncing = true, error = null)

    fun observationSyncSucceeded() = showSync(syncing = false, error = null)

    fun observationSyncFailed(message: String) = showSync(syncing = false, error = message)

    private fun showSync(syncing: Boolean, error: String?) {
        uiState = uiState.copy(observationSyncing = syncing, observationSyncError = error)
    }

    fun selectProgressionTitle(levelKey: String) {
        val account = uiState.account ?: return
        if (uiState.progression?.earnedLevels.orEmpty().none { it.key == levelKey }) return
        progression.selectLevel(account.userId, levelKey)
    }

    fun dismissSharedReminder() = share.clear()
}

internal fun shellState(
    snapshot: Snapshot,
    catalogue: Catalogue,
    currentRegionKey: String?,
    selectedLevelKey: String? = null,
    nowMs: Long = System.currentTimeMillis(),
): ShellUiState {
    val content = snapshot.content
    val collection = CollectionProjection.species(snapshot.observations, content)
    val byRecency = compareBy<CollectionSpecies> { it.latestObservedAtMs ?: Long.MIN_VALUE }
    val latest = collection.filter { it.photoUrl != null }.maxWithOrNull(byRecency)
        ?: collection.maxWithOrNull(byRecency)
    return ShellUiState(
        account = snapshot.account,
        collectionEntries = collection.size,
        identifiedSpecies = collection.count { !it.awaitingSpeciesIdentification },
        observations = snapshot.observations.size,
        totalXp = snapshot.progress.xp,
        latestDiscovery = latest?.let { species ->
            val observation = snapshot.observations.first { it.uuid == species.latestObservationUuid }
            val guide = content.guideOf(observation)
            val guideTaxon = guide?.let { content.guideTaxon(it, observation) }
            val names = guide?.let { catalogue.taxa(it.regionKey) }?.firstOrNull { it.taxonId == guideTaxon }
            HomeHighlight(
                taxonId = species.taxonId,
                label = names?.commonName ?: species.label,
                photoUrl = species.photoUrl,
                observedAtMs = species.latestObservedAtMs,
                researchGrade = species.bestQualityGrade == "research",
                observationCount = species.observationCount,
                awaitingSpeciesIdentification = species.awaitingSpeciesIdentification,
                scientificName = names?.scientificName ?: species.scientificName,
                encounterRarity = names?.rarity,
                regionSeenIn = content.regionOf(observation)?.let(catalogue.regionNames::get),
            )
        },
        progression = snapshot.account?.let {
            ProgressionProjection.project(
                totalXp = snapshot.progress.xp,
                events = snapshot.progress.recentEvents(snapshot.observations),
                selectedLevelKey = selectedLevelKey,
            )
        },
        lastObservationSyncAtMs = snapshot.account?.lastSyncedAtMs,
        observationDataStale = snapshot.account?.lastSyncedAtMs
            ?.let { nowMs - it > STALE_AFTER_MS } ?: true,
        catalogueSpecies = catalogue.speciesCount,
        regionalProgress = snapshot.progress.regions
            .firstOrNull { snapshot.account != null && it.guide.regionKey == currentRegionKey }
            ?.toHomeProgress(catalogue),
    )
}

private fun RegionProgress.toHomeProgress(catalogue: Catalogue) = RegionalHomeProgress(
    regionKey = guide.regionKey,
    displayName = catalogue.regionNames.getValue(guide.regionKey),
    observedSpecies = found.size,
    totalSpecies = guide.rarity.size,
    essentialsObserved = essentialsFound,
    essentialsTotal = guide.essentials.size,
    iconsObserved = iconsFound,
    iconsTotal = guide.icons.size,
)

/** The latest rewards, in the form Profile lists them. */
private fun Progress.recentEvents(observations: List<Observation>): List<XpEventRecord> {
    val byId = observations.associateBy(Observation::id)
    return rewards.takeLast(RECENT_REWARDS).mapNotNull { reward ->
        val observation = byId[reward.observationId] ?: return@mapNotNull null
        XpEventRecord(
            eventKey = "${reward.type}:${reward.observationId}",
            type = when (reward.type) {
                RewardType.OBSERVATION -> XpEventType.CONFIRMED_OBSERVATION
                RewardType.NEW_SPECIES -> XpEventType.FIRST_SPECIES
                RewardType.RESEARCH_GRADE -> XpEventType.RESEARCH_GRADE
                RewardType.REGIONAL_DISCOVERY -> XpEventType.REGIONAL_DISCOVERY
                RewardType.REGIONAL_RARITY -> XpEventType.REGIONAL_RARITY
                RewardType.REGIONAL_ICON -> XpEventType.REGIONAL_ICON_DISCOVERY
                RewardType.ESSENTIALS_COMPLETE -> XpEventType.REGIONAL_ESSENTIALS
                RewardType.ICONS_COMPLETE -> XpEventType.REGIONAL_ICONS
            },
            observationUuid = observation.uuid,
            subjectTaxonId = observation.taxonId,
            label = observation.commonName ?: observation.scientificName,
            points = reward.xp,
            createdAtMs = observation.createdAtMs ?: observation.updatedAtMs,
        )
    }
}

private const val RECENT_REWARDS = 5

private const val STALE_AFTER_MS = 24L * 60 * 60 * 1_000
