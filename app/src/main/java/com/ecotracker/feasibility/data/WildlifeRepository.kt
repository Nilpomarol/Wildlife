package com.wildlife.feasibility.data

import android.content.Context
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.game.calculateProgress
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** How many observations appeared in, or disappeared from, the local copy. */
data class SyncResult(val added: Int, val removed: Int)

/**
 * The single entry point to the user's iNaturalist data.
 *
 * Screens watch [account], [observations] and [progress]; [sync] is the only thing that changes
 * them from the network. Create one instance per process.
 */
class WildlifeRepository internal constructor(
    private val dao: WildlifeDao,
    private val api: ObservationApi,
    loadGameContent: () -> GameContent,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    constructor(context: Context) : this(
        WildlifeDatabase.open(context).dao(),
        ObservationApi(),
        Catalogue(context.applicationContext)::gameContent,
    )

    private val syncLock = Mutex()
    private val gameContent by lazy(loadGameContent)

    val account: Flow<Account?> = dao.observeAccount()
    val observations: Flow<List<Observation>> = dao.observeObservations()

    /** XP, level and regional progress, recalculated whenever the observations change. */
    val progress: Flow<Progress> = observations
        .map { calculateProgress(it, gameContent) }
        .flowOn(Dispatchers.Default)

    /**
     * Follows a public iNaturalist account. Returns null if the username does not exist.
     * Switching to a different account removes the previous account's local copy.
     */
    suspend fun linkAccount(username: String): Account? {
        val name = username.trim().removePrefix("@")
        if (name.isEmpty()) return null
        val user = withContext(Dispatchers.IO) { api.findUser(name) } ?: return null
        return dao.switchAccount(user.id, user.login)
    }

    /** Stops following the account and deletes its local copy. iNaturalist is not affected. */
    suspend fun unlinkAccount() = dao.clear()

    /**
     * Brings the local copy up to date. Returns null if no account is linked.
     *
     * Everything is downloaded before anything is saved, so a failed sync throws
     * [com.wildlife.feasibility.RemoteDataException] and leaves the existing data untouched.
     */
    suspend fun sync(): SyncResult? = syncLock.withLock {
        val account = dao.account() ?: return null
        val known = dao.observationIds().toSet()
        val changes = withContext(Dispatchers.IO) {
            val recent = if (fullSyncDue(account)) null else recentChanges(account.userId, known)
            recent ?: allObservations(account.userId, known)
        }
        val saved = dao.applySync(
            account.userId, changes.observations, changes.removedIds, clock(), changes.full,
        )
        if (!saved) return null
        SyncResult(
            added = changes.observations.count { it.id !in known && it.id !in changes.removedIds },
            removed = changes.removedIds.count { it in known },
        )
    }

    /** An occasional full download picks up renamed species, which do not count as updates. */
    private fun fullSyncDue(account: Account): Boolean {
        val last = account.lastFullSyncAtMs ?: return true
        return clock() - last !in 0 until FULL_SYNC_INTERVAL_MS
    }

    private fun allObservations(userId: Long, known: Set<Long>): Changes {
        val remote = api.observations(userId)
        val ids = remote.items.mapTo(HashSet(), Observation::id)
        return Changes(
            remote.items,
            removedIds = if (remote.complete) known - ids else emptySet(),
            full = remote.complete,
        )
    }

    /**
     * Downloads only what changed. iNaturalist has no public list of deletions, so they are found
     * by comparing totals, and then IDs if the totals differ. Returns null if observations are
     * missing locally, which only a full download can repair.
     */
    private suspend fun recentChanges(userId: Long, known: Set<Long>): Changes? {
        // iNaturalist's own timestamps are used so that a wrong phone clock cannot skip changes.
        val since = dao.latestUpdateMs()?.minus(UPDATE_OVERLAP_MS) ?: return null
        val updated = api.observations(userId, since).items
        val expected = known + updated.map(Observation::id)
        if (api.observationCount(userId) == expected.size) return Changes(updated)

        val remote = api.observationIds(userId)
        val remoteIds = remote.items.toSet()
        if (!expected.containsAll(remoteIds)) return null
        return Changes(updated, if (remote.complete) expected - remoteIds else emptySet())
    }

    private class Changes(
        val observations: List<Observation>,
        val removedIds: Set<Long> = emptySet(),
        val full: Boolean = false,
    )

    private companion object {
        const val FULL_SYNC_INTERVAL_MS = 30L * 24 * 60 * 60 * 1_000
        /** iNaturalist's search index can lag, so recent updates may appear out of order. */
        const val UPDATE_OVERLAP_MS = 60L * 60 * 1_000
    }
}
