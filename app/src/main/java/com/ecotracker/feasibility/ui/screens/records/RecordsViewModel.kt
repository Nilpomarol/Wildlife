package com.wildlife.feasibility.ui.screens.records

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.ChosenGoal
import com.wildlife.feasibility.GoalStore
import com.wildlife.feasibility.ProgressionStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.ui.album.Rank
import java.time.LocalDate
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch

/** What Records, its pages and the profile show. */
@Immutable
data class RecordsUiState(
    val loading: Boolean = true,
    val failed: Boolean = false,
    /** Null without a linked account. */
    val login: String? = null,
    /** False until everything the account has was downloaded once. */
    val downloaded: Boolean = false,
    val syncedAtMs: Long? = null,
    val rank: Rank = Rank.Tourist,
    /** The rank whose name the user wears, which can be an earlier one. */
    val title: Rank = rank,
    val rankProgress: Float = 0f,
    val progress: Progress? = null,
    val records: Records? = null,
    val today: LocalDate = LocalDate.now(),
) {
    val memories: List<Memory> = records?.let { memories(it, today) }.orEmpty()

    /** In whole days. Null before the first update. */
    fun dataAge(nowMs: Long): Int? = syncedAtMs?.let { TimeUnit.MILLISECONDS.toDays(nowMs - it).toInt().coerceAtLeast(0) }
}

/** @param chosen the key of a rank. It does not count while that rank is not reached. */
internal fun wornTitle(chosen: String?, reached: Rank): Rank =
    Rank.entries.firstOrNull { it.key == chosen && it <= reached } ?: reached

class RecordsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WildlifeRepository.get(application)
    private val goalStore = GoalStore(application)
    private val titleStore = ProgressionStore(application)
    private var loading: Job? = null

    var uiState by mutableStateOf(RecordsUiState())
        private set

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
                titleStore.changes(),
            ) { snapshot, hidden, names, chosenGoal, _ ->
                val rank = Rank.of(snapshot.progress.level.key)
                RecordsUiState(
                    loading = false,
                    login = snapshot.account?.login,
                    downloaded = snapshot.account?.lastFullSyncAtMs != null,
                    syncedAtMs = snapshot.account?.lastSyncedAtMs,
                    rank = rank,
                    title = wornTitle(snapshot.account?.let { titleStore.selectedLevelKey(it.userId) }, rank),
                    rankProgress = snapshot.progress.levelFraction,
                    progress = snapshot.progress,
                    records = records(snapshot, Catalogue.get(getApplication()), hidden, names, chosenGoal),
                )
            }
                .catch { emit(RecordsUiState(loading = false, failed = true)) }
                .flowOn(Dispatchers.IO)
                .collect { uiState = it }
        }
    }

    /** The memories change with the day, also if the app was left open. */
    fun refreshDay() {
        val today = LocalDate.now()
        if (uiState.today != today) uiState = uiState.copy(today = today)
    }

    fun chooseGoal(goal: Goal) = goalStore.choose(ChosenGoal(goal.regionKey, goal.seriesKey))

    fun chooseTitle(title: Rank) {
        viewModelScope.launch { repository.account.first()?.let { titleStore.selectLevel(it.userId, title.key) } }
    }

    fun setHiddenFromMap(uuid: String, hidden: Boolean) {
        viewModelScope.launch { repository.setHiddenFromMap(uuid, hidden) }
    }
}
