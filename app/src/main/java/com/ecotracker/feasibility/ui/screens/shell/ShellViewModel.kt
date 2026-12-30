package com.wildlife.feasibility.ui.screens.shell

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wildlife.feasibility.LocalDataInventory
import com.wildlife.feasibility.LocalDataManager
import com.wildlife.feasibility.PlaceLabeler
import com.wildlife.feasibility.ShareStore
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.WildlifeRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class ShellUiState(
    val syncing: Boolean = false,
    /** The last update did not finish. */
    val syncFailed: Boolean = false,
    /** Photos were shared with iNaturalist recently and no new observation has appeared yet. */
    val awaitingShared: Boolean = false,
    /** The first of those photos. */
    val sharedPhoto: String? = null,
    /** Null until [ShellViewModel.readLocalData]. */
    val localData: LocalDataInventory? = null,
)

/** What the app is doing, whatever page is open. */
class ShellViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = WildlifeRepository.get(application)
    private val share = ShareStore(application)

    var uiState by mutableStateOf(ShellUiState())
        private set

    init {
        viewModelScope.launch { PlaceLabeler(application).keepNamesUpToDate(repository) }
        viewModelScope.launch {
            // The account changes with each update, which is also when the wait may be over.
            combine(repository.account, share.changes()) { _, _ -> }.collect {
                val waiting = share.isWaiting(ShareStore.REMINDER_MS)
                // There is no reason to keep reading the photo.
                if (!waiting && share.photo != null) share.clear()
                uiState = uiState.copy(awaitingShared = waiting, sharedPhoto = share.photo?.toString())
            }
        }
    }

    fun syncStarted() {
        uiState = uiState.copy(syncing = true, syncFailed = false)
    }

    fun syncEnded(failed: Boolean) {
        uiState = uiState.copy(syncing = false, syncFailed = failed)
    }

    /** The images take more room as the app is used, so Settings asks each time it opens. */
    fun readLocalData() {
        viewModelScope.launch {
            val data = withContext(Dispatchers.IO) {
                LocalDataManager(getApplication()).inventory(
                    repository.snapshot.first(), repository.hiddenFromMap.first().size,
                    Catalogue.get(getApplication()).speciesCount,
                )
            }
            uiState = uiState.copy(localData = data)
        }
    }

    /** They download again when a page needs them. */
    fun freeImages() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { LocalDataManager(getApplication()).freeImages() }
            readLocalData()
        }
    }

    fun dismissSharedReminder() = share.clear()
}
