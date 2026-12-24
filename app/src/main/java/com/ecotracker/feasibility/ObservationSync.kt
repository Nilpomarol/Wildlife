package com.wildlife.feasibility

import android.content.Context
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.WildlifeRepository
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Updates the local copy of the user's observations.
 *
 * Most screens still read the older store, so the result is copied there too. That half disappears when they
 * move to [WildlifeRepository].
 */
object ObservationSync {
    private val lock = Mutex()

    /** Returns whether anything on screen may have changed. */
    suspend fun run(context: Context, force: Boolean = false): Boolean = lock.withLock {
        val repository = WildlifeRepository.get(context)
        val account = withContext(Dispatchers.IO) { AccountStore(context).verified() }
        if (account == null) {
            repository.unlinkAccount()
            return false
        }
        repository.followAccount(account.userId, account.login)
        val result = repository.sync()
        if (result != null && result.added > 0) ShareStore(context).clear()

        val changed = result?.changed == true
        val downloaded = repository.observations.first().mapNotNull(Observation::toSyncedObservation)
        val older = withContext(Dispatchers.IO) {
            OnDeviceWildlifeRepository(context).use {
                it.syncObservations(account, downloaded, force = force || changed)
            }
        }
        changed || !older.cached
    }
}

/** The older store needs a time for every observation, so undated ones are left out of it. */
internal fun Observation.toSyncedObservation(): SyncedObservation? {
    val seenAtMs = observedAtMs ?: observedOn?.let {
        LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    } ?: return null
    return SyncedObservation(
        id = id,
        uuid = uuid,
        taxonId = taxonId,
        taxonRank = taxonRank,
        collectionTaxonId = speciesId ?: taxonId,
        collectionTaxonRank = if (speciesId != null) "species" else taxonRank,
        label = commonName ?: scientificName ?: "Unidentified",
        observedAtMs = seenAtMs,
        latitude = latitude,
        longitude = longitude,
        obscured = obscured,
        createdAtMs = createdAtMs,
        qualityGrade = qualityGrade,
        photoUrl = photoUrl,
        confirmed = false,
    )
}
