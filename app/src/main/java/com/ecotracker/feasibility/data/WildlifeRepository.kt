package com.wildlife.feasibility.data

import android.content.Context
import com.wildlife.feasibility.OTHER_ANIMALS
import com.wildlife.feasibility.RemoteDataException
import com.wildlife.feasibility.game.Celebration
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.game.nextCelebration
import com.wildlife.feasibility.taxonGroupForClass
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** How many observations appeared, disappeared or were confirmed by the community. */
data class SyncResult(val added: Int, val removed: Int, val confirmed: Int = 0) {
    val changed: Boolean get() = added + removed + confirmed > 0
}

/** Everything a screen needs about the user, taken at one moment so the parts always agree. */
data class Snapshot(
    val account: Account?,
    /** Newest sighting first. */
    val observations: List<Observation>,
    val content: GameContent,
    val progress: Progress,
    /** Of the species that no catalogue has. */
    val lineages: Map<Long, Lineage> = emptyMap(),
)

/** How many observations of the first download are here already. */
data class Download(val done: Int, val total: Int)

/**
 * The single entry point to the user's iNaturalist data.
 *
 * Screens watch [snapshot]; [sync] is the only thing that changes the observations. The app
 * shares one instance, from [get].
 */
class WildlifeRepository internal constructor(
    private val dao: WildlifeDao,
    private val api: ObservationApi,
    loadGameContent: () -> GameContent,
    private val catalogueSpecies: (Long) -> SpeciesInfo? = { null },
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private constructor(context: Context, catalogue: Catalogue) : this(
        WildlifeDatabase.open(context).dao(),
        ObservationApi(),
        catalogue::gameContent,
        catalogue::species,
    )

    private val syncLock = Mutex()
    private val gameContent by lazy(loadGameContent)

    private val firstDownload = MutableStateFlow<Download?>(null)

    /** Only while the observations of a new account are downloaded, which can take minutes. */
    val downloading: StateFlow<Download?> = firstDownload.asStateFlow()

    val account: Flow<Account?> = dao.observeAccount()
    val observations: Flow<List<Observation>> =
        combine(dao.observeObservations(), dao.observePhotoPlaces()) { observations, places ->
            val byTime = places.associateBy(PhotoPlace::takenAt)
            if (byTime.isEmpty()) observations else observations.map { it.withOwnPlace(byTime) }
        }.distinctUntilChanged()

    /** Progress is recalculated from scratch whenever the observations change. */
    val snapshot: Flow<Snapshot> = combine(
        account, observations, dao.observeLineages().distinctUntilChanged(),
    ) { account, observations, lineages ->
        Snapshot(
            account, observations, gameContent, calculateProgress(observations, gameContent),
            lineages.associateBy(Lineage::taxonId),
        )
    }.flowOn(Dispatchers.Default)

    /** UUIDs of the observations the user keeps off their own map. */
    val hiddenFromMap: Flow<Set<String>> =
        dao.observeHiddenFromMap().map(List<String>::toSet).distinctUntilChanged()

    /** The names of places by [placeKey]. */
    val placeNames: Flow<Map<String, PlaceName>> =
        dao.observePlaceNames().map { names -> names.associateBy(PlaceName::key) }.distinctUntilChanged()

    /**
     * Stores the names that are missing or in another language. What [find] knows nothing about is
     * stored too, so that it is not asked again. If [find] fails, what it found before stays.
     */
    suspend fun findPlaceNames(
        observations: List<Observation>,
        hiddenFromMap: Set<String>,
        language: String,
        find: (key: String, latitude: Double, longitude: Double) -> PlaceName,
    ) = withContext(Dispatchers.IO) {
        val known = placeNames.first().filterValues { it.language == language }.keys
        observations.filter { observation -> observation.placeKey(hiddenFromMap).let { it != null && it !in known } }
            .distinctBy { it.placeKey() }
            // Saved in groups, because every screen with names is drawn again after each.
            .chunked(PLACE_NAMES_AT_ONCE)
            .forEach { group ->
                ensureActive()
                val names = mutableListOf<PlaceName>()
                try {
                    group.forEach { names += find(it.placeKey()!!, it.latitude!!, it.longitude!!) }
                } finally {
                    dao.savePlaceNames(names)
                }
            }
    }

    /** Kept only on this phone, for when iNaturalist does not publish the exact place. */
    suspend fun savePhotoPlaces(places: List<PhotoPlace>) = dao.savePhotoPlaces(places)

    /** What to celebrate now, if anything. It stays until [celebrationSeen]. */
    val celebration: Flow<Celebration?> =
        combine(account, observations, dao.observeNews()) { account, observations, news ->
            nextCelebration(account, observations, news) { gameContent }
        }.flowOn(Dispatchers.Default)

    suspend fun celebrationSeen(celebration: Celebration) = when (celebration) {
        is Celebration.History -> dao.markHistorySeen()
        is Celebration.Sightings -> dao.deleteNews(celebration.news)
    }

    suspend fun setHiddenFromMap(observationUuid: String, hidden: Boolean) =
        if (hidden) dao.hideFromMap(observationUuid) else dao.showOnMap(observationUuid)

    /**
     * What is known about a species without using the network: the guides first, completed by
     * what [downloadSpecies] saved earlier. Null if neither knows it.
     */
    fun species(taxonId: Long): Flow<SpeciesInfo?> = dao.observeSpecies(taxonId)
        .map { downloaded ->
            val info = downloaded?.toInfo()
            catalogueSpecies(taxonId)?.completedBy(info) ?: info
        }
        .flowOn(Dispatchers.IO)

    /**
     * Fetches basic information from iNaturalist if the guides leave the species' photo or
     * description out. Does nothing when a recent copy is already stored.
     */
    suspend fun downloadSpecies(taxonId: Long) = withContext(Dispatchers.IO) {
        val known = catalogueSpecies(taxonId)
        if (known?.summary != null && known.images.photo != null) return@withContext
        val stored = dao.observeSpecies(taxonId).first()
        if (stored != null && clock() - stored.downloadedAtMs in 0 until SPECIES_REFRESH_MS) {
            return@withContext
        }
        api.species(taxonId, clock())?.let { dao.saveSpecies(it) }
    }

    /** The public iNaturalist account with this username, or null if there is none. */
    suspend fun findAccount(username: String): RemoteUser? {
        val name = username.trim().removePrefix("@")
        if (name.isEmpty()) return null
        return withContext(Dispatchers.IO) { api.findUser(name) }
    }

    /** Follows [user], once the person has said it is theirs. Another account removes the local copy of the previous one. */
    suspend fun linkAccount(user: RemoteUser): Account = dao.switchAccount(user.id, user.login)

    /** Stops following the account and deletes its local copy. iNaturalist is not affected. */
    suspend fun unlinkAccount() = dao.clear()

    /** Also deletes the species pages kept for offline use. */
    suspend fun deleteEverything() {
        dao.clear()
        dao.deleteAllSpecies()
    }

    /**
     * Brings the local copy up to date. Returns null if no account is linked.
     *
     * Everything is downloaded before anything is saved, so a failed sync throws
     * [RemoteDataException] and leaves the existing data untouched.
     */
    suspend fun sync(): SyncResult? = syncLock.withLock {
        val account = dao.account() ?: return null
        val grades = dao.grades().associate { it.id to it.qualityGrade }
        val known = grades.keys
        val changes = withContext(Dispatchers.IO) {
            val recent = if (fullSyncDue(account)) null else recentChanges(account.userId, known)
            try {
                recent ?: allObservations(account.userId, known) { done, total ->
                    if (account.lastFullSyncAtMs == null) firstDownload.value = Download(done, total)
                }
            } finally {
                firstDownload.value = null
            }
        }
        val saved = dao.applySync(
            account.userId, changes.observations, changes.removedIds, clock(), changes.full,
        )
        if (!saved) return null
        findLineages()
        SyncResult(
            added = changes.observations.count { it.id !in known && it.id !in changes.removedIds },
            removed = changes.removedIds.count { it in known },
            confirmed = changes.observations.count {
                it.qualityGrade == "research" && it.id in known && grades[it.id] != "research"
            },
        )
    }

    /** Only for animals seen in a region with a catalogue that no catalogue has. What fails now is asked again in the next sync. */
    private suspend fun findLineages() {
        val known = dao.observeLineages().first().mapTo(HashSet(), Lineage::taxonId)
        observations.first()
            .filter { !it.captive && it.speciesId != null && (it.iconicTaxon == OTHER_ANIMALS || taxonGroupForClass(it.iconicTaxon) != null) }
            .filter { gameContent.guideOf(it) != null }
            .mapNotNull(gameContent::collectionTaxon).distinct()
            .filter { taxon -> taxon !in known && gameContent.guides.none { taxon in it.rarity } }
            .chunked(ObservationApi.LINEAGES_AT_ONCE)
            .forEach { taxa ->
                val lineages = try {
                    withContext(Dispatchers.IO) { api.lineages(taxa) }
                } catch (_: RemoteDataException) {
                    return
                }
                dao.saveLineages(lineages)
            }
    }

    /** An occasional full download picks up renamed species, which do not count as updates. */
    private fun fullSyncDue(account: Account): Boolean {
        val last = account.lastFullSyncAtMs ?: return true
        return clock() - last !in 0 until FULL_SYNC_INTERVAL_MS
    }

    private fun allObservations(userId: Long, known: Set<Long>, onPage: (Int, Int) -> Unit): Changes {
        val remote = api.observations(userId, onPage = onPage)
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

    companion object {
        @Volatile private var instance: WildlifeRepository? = null

        fun get(context: Context): WildlifeRepository = instance ?: synchronized(this) {
            instance ?: WildlifeRepository(context, Catalogue.get(context)).also { instance = it }
        }

        private const val FULL_SYNC_INTERVAL_MS = 30L * 24 * 60 * 60 * 1_000
        private const val PLACE_NAMES_AT_ONCE = 20
        private const val SPECIES_REFRESH_MS = 30L * 24 * 60 * 60 * 1_000
        /** iNaturalist's search index can lag, so recent updates may appear out of order. */
        private const val UPDATE_OVERLAP_MS = 60L * 60 * 1_000
    }
}
