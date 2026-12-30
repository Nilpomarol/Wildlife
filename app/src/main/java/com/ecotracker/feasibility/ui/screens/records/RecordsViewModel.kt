package com.wildlife.feasibility.ui.screens.records

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.AppSettings
import com.wildlife.feasibility.ChosenGoal
import com.wildlife.feasibility.GoalStore
import com.wildlife.feasibility.ProgressionStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.screens.celebration.CelebrationTrial
import com.wildlife.feasibility.ui.screens.celebration.CelebrationUi
import com.wildlife.feasibility.ui.screens.celebration.celebrationTrial
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What Records, its pages and the profile show. */
@Immutable
data class RecordsUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    /** Null without a linked account. */
    val login: String? = null,
    /** What the user wants to be called here. */
    val name: String? = login,
    /** False until everything the account has was downloaded once. */
    val downloaded: Boolean = false,
    val syncedAtMs: Long? = null,
    val rank: RankLevel = RankLevel(Rank.Tourist),
    /** Towards the next level of the rank. */
    val rankProgress: Float = 0f,
    val progress: Progress? = null,
    val records: Records? = null,
    val today: LocalDate = LocalDate.now(),
) {
    val highlight: Highlight? = records?.let { highlight(it, today) }

    /** In whole days. Null before the first update. */
    fun dataAge(nowMs: Long): Int? = syncedAtMs?.let { TimeUnit.MILLISECONDS.toDays(nowMs - it).toInt().coerceAtLeast(0) }
}

class RecordsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WildlifeRepository.get(application)
    private val goalStore = GoalStore(application)
    private val profileStore = ProgressionStore(application)
    private var loading: Job? = null

    var uiState by mutableStateOf(RecordsUiState())
        private set

    private val settings = AppSettings(application)
    var columns by mutableIntStateOf(settings.columns)
        private set

    fun chooseColumns(columns: Int) {
        settings.columns = columns
        this.columns = columns
    }

    var homeMap by mutableStateOf(settings.homeMap)
        private set

    fun chooseHomeMap(map: Boolean) {
        settings.homeMap = map
        homeMap = map
    }

    init {
        load()
    }

    /** Only needed after an error: otherwise the pages follow the stored data by themselves. */
    fun load() {
        loading?.cancel()
        uiState = uiState.copy(loading = true, failed = false)
        loading = viewModelScope.launch {
            combine(
                repository.snapshot, repository.hiddenFromMap, repository.placeNames, goalStore.chosen,
                profileStore.changes(),
            ) { snapshot, hidden, names, chosenGoal, _ ->
                RecordsUiState(
                    loading = false,
                    login = snapshot.account?.login,
                    name = snapshot.account?.let { profileStore.name(it.userId) ?: it.login },
                    downloaded = snapshot.account?.lastFullSyncAtMs != null,
                    syncedAtMs = snapshot.account?.lastSyncedAtMs,
                    rank = RankLevel.of(snapshot.progress.step),
                    rankProgress = snapshot.progress.stepFraction,
                    progress = snapshot.progress,
                    records = records(snapshot, Catalogue.get(getApplication()), hidden, names, chosenGoal),
                )
            }
                .catch { emit(RecordsUiState(loading = false, failed = true)) }
                .flowOn(Dispatchers.IO)
                .collect { uiState = it }
        }
    }

    /** The home changes with the day, also if the app was left open. */
    fun refreshDay() {
        val today = LocalDate.now()
        if (uiState.today != today) uiState = uiState.copy(today = today)
    }

    /** Shown over any page until it is closed. */
    var trial by mutableStateOf<List<CelebrationUi>?>(null)
        private set

    fun closeTrial() {
        trial = null
    }

    fun tryCelebration(chosen: CelebrationTrial) {
        viewModelScope.launch {
            trial = withContext(Dispatchers.IO) {
                val catalogue = Catalogue.get(getApplication())
                val names = repository.placeNames.first()
                celebrationTrial(chosen, repository.snapshot.first()) { records(it, catalogue, placeNames = names) }
            }
        }
    }

    fun chooseGoal(goal: Goal) = goalStore.choose(ChosenGoal(goal.regionKey, goal.seriesKey))

    fun chooseName(name: String) {
        viewModelScope.launch { repository.account.first()?.let { profileStore.chooseName(it.userId, name) } }
    }

    fun setHiddenFromMap(uuid: String, hidden: Boolean) {
        viewModelScope.launch { repository.setHiddenFromMap(uuid, hidden) }
    }
}
