package com.wildlife.feasibility.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.game.Celebration
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeNotNull
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Checks sync against the real iNaturalist API. Skipped unless a public username is supplied:
 * `WILDLIFE_LIVE_USER=<username> ./gradlew :app:testDebugUnitTest --tests "*LiveSyncTest"`
 */
@RunWith(AndroidJUnit4::class)
class LiveSyncTest {
    @Test
    fun `syncs changes and deletions for a real account`() = runBlocking {
        val username = System.getenv("WILDLIFE_LIVE_USER")
        assumeNotNull(username)
        val database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            WildlifeDatabase::class.java,
        ).build()
        val api = ObservationApi(userAgent = "Android-sync-test/1.0")
        val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
        val repository = WildlifeRepository(database.dao(), api, catalogue::gameContent)
        val userId = repository.linkAccount(repository.findAccount(username!!)!!).userId

        val first = timed("first sync") { repository.sync() }
        val downloaded = repository.observations.first()
        assertEquals(api.observationCount(userId), downloaded.size)
        assertEquals(downloaded.size, first?.added)
        println(
            "observations=${downloaded.size} species=${downloaded.mapNotNull { it.speciesId }.distinct().size} " +
                "located=${downloaded.count { it.latitude != null }} obscured=${downloaded.count { it.obscured }} " +
                "withPlaces=${downloaded.count { it.placeIds.isNotEmpty() }} undated=${downloaded.count { it.observedOn == null }}",
        )

        val progress = timed("progress") { repository.snapshot.first().progress }
        println(
            "xp=${progress.xp} level=${progress.level.displayName} species=${progress.speciesCount} " +
                progress.regions.joinToString { "${it.guide.regionKey}=${it.found.size}" },
        )

        val offGuide = downloaded.first { it.speciesId != null && catalogue.species(it.speciesId!!) == null }
        timed("species page") { repository.downloadSpecies(offGuide.speciesId!!) }
        assertEquals(offGuide.speciesId, repository.species(offGuide.speciesId!!).first()?.taxonId)

        val history = repository.celebration.first() as Celebration.History
        assertEquals(downloaded.size, history.observationCount)
        repository.celebrationSeen(history)

        assertEquals(SyncResult(0, 0), timed("nothing new") { repository.sync() })

        // Pretend the newest was never downloaded, one is outdated, and an extra one was deleted.
        val newest = downloaded.maxBy(Observation::updatedAtMs)
        val stale = downloaded.filter { it.id != newest.id }.maxBy(Observation::updatedAtMs)
        val deleted = newest.copy(id = 1, uuid = "deleted", updatedAtMs = 0)
        database.dao().deleteObservations(listOf(newest.id))
        database.dao().saveObservations(listOf(stale.copy(qualityGrade = "outdated"), deleted))

        val repaired = timed("one new, one outdated, one deleted") { repository.sync() }
        val confirmed = if (stale.qualityGrade == "research") 1 else 0
        assertEquals(SyncResult(added = 1, removed = 1, confirmed), repaired)
        val news = repository.celebration.first() as Celebration.Sightings
        assertEquals(listOf(newest.id), news.sightings.filter { it.isNew }.map { it.observation.id })
        assertEquals(1 + confirmed, news.sightings.size)
        assertEquals(downloaded.toSet(), repository.observations.first().toSet())
        database.close()
    }

    private inline fun <T> timed(label: String, block: () -> T): T {
        val start = System.nanoTime()
        return block().also { println("$label: ${(System.nanoTime() - start) / 1_000_000} ms, ${it.toString().take(80)}") }
    }
}
