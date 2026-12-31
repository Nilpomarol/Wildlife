package com.wildlife.feasibility.data

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.RemoteDataException
import com.wildlife.feasibility.game.Celebration
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.RegionGuide
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WildlifeRepositoryTest {
    private val database = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        WildlifeDatabase::class.java,
    ).build()
    private val server = FakeINaturalist()
    private var now = 100 * DAY
    private val content = GameContent(
        guides = listOf(
            RegionGuide("spain", mapOf(10L to EncounterRarity.COMMON), essentials = setOf(10L), icons = emptySet()),
        ),
        placeRegions = mapOf(6774L to "spain"),
        renamedTaxa = emptyMap(),
    )
    private val repository =
        WildlifeRepository(database.dao(), server.api, { content }, clock = { now })

    @After
    fun close() = database.close()

    @Test
    fun `links by username only when the name really matches`() = runBlocking {
        assertEquals("robin", repository.findAccount(" @Robin ")?.login)
        assertNull("finding it is not linking it", database.dao().account())
        assertNull(repository.findAccount("nobody"))
        assertNull("a number must not link the user with that ID", repository.findAccount("2"))
        assertNull(repository.findAccount("  "))
        link("robin")
        assertNull(repository.findAccount("nobody"))
        assertEquals("a failed lookup keeps the link", 1L, repository.account.first()?.userId)
    }

    @Test
    fun `does nothing without an account`() = runBlocking {
        assertNull(repository.sync())
        assertTrue(server.requests.isEmpty())
    }

    @Test
    fun `asks once for the families of animals that no guide has`() = runBlocking {
        fun taxon(id: Long, iconic: String) = JSONObject().put("id", id).put("name", "Name $id").put("rank_level", 10).put("iconic_taxon_name", iconic)
        listOf(10L to "Aves", 20L to "Mammalia", 21L to "Aves", 30L to "Insecta", 31L to "Animalia", 40L to "Plantae").forEachIndexed { i, (id, iconic) ->
            server.put(i + 1L, updatedAtMs = DAY) { put("taxon", taxon(id, iconic)).put("place_ids", JSONArray(listOf(6774))) }
        }
        // Its region has no guide, so no album can show it.
        server.put(9, updatedAtMs = DAY) { put("taxon", taxon(22, "Aves")).put("place_ids", JSONArray(listOf(1))) }
        val ancestors = listOf("class" to "Mammalia", "order" to "Carnivora", "family" to "Phocidae")
            .map { (rank, name) -> JSONObject().put("rank", rank).put("name", name) }
        server.species[20] = JSONObject().put("id", 20).put("ancestors", JSONArray(ancestors))
        linkAndSync()
        assertEquals(
            mapOf(20L to Lineage(20, "Mammalia", "Carnivora", "Phocidae"), 21L to Lineage(21, null, null, null), 30L to Lineage(30, null, null, null), 31L to Lineage(31, null, null, null)),
            repository.snapshot.first().lineages,
        )
        val asked = server.requests.size
        repository.sync()
        assertTrue(server.requests.drop(asked).none { "ancestors" in it["fields"].orEmpty() })
    }

    @Test
    fun `the place of the user's photo is used only when iNaturalist hides it`() = runBlocking {
        val shared = PhotoPlace("2026-05-12T09:30", 41.41, 2.21)
        repository.savePhotoPlaces(listOf(shared))
        val seen = testObservation(1).copy(observedTime = "09:30")
        fun placed(observation: Observation) =
            observation.withOwnPlace(mapOf(shared.takenAt to shared)).run { Triple(latitude, longitude, obscured) }
        val own = Triple(41.41, 2.21, false)
        assertEquals("private", own, placed(seen))
        assertEquals("moved to protect the animal", own, placed(seen.copy(latitude = 41.5, longitude = 2.3, obscured = true)))
        assertEquals("another animal", 10.0, placed(seen.copy(latitude = 10.0, longitude = 2.3, obscured = true)).first)
        assertEquals("corrected by the user", 41.6, placed(seen.copy(latitude = 41.6, longitude = 2.3)).first)
        assertNull("another minute", placed(seen.copy(observedTime = "09:31")).first)

        database.dao().saveAccount(Account(1, "robin"))
        database.dao().saveObservations(listOf(seen))
        assertEquals(41.41, repository.observations.first().single().latitude)
        repository.unlinkAccount()
        repository.savePhotoPlaces(listOf(shared))
        link("robin")
        assertEquals("linking after sharing keeps it", listOf(shared), database.dao().observePhotoPlaces().first())
    }

    @Test
    fun `hiding from the map survives updates and disappears with the observation`() = runBlocking {
        server.put(1, updatedAtMs = DAY)
        server.put(2, updatedAtMs = DAY)
        linkAndSync()
        repository.setHiddenFromMap("uuid-1", true)
        repository.setHiddenFromMap("uuid-1", true)
        repository.setHiddenFromMap("uuid-2", true)
        repository.setHiddenFromMap("uuid-2", false)
        repository.setHiddenFromMap("not mine", true)
        assertEquals(setOf("uuid-1"), repository.hiddenFromMap.first())

        server.put(1, updatedAtMs = 2 * DAY) { put("quality_grade", "research") }
        repository.sync()
        assertEquals(setOf("uuid-1"), repository.hiddenFromMap.first())

        server.observations.remove(1)
        repository.sync()
        assertEquals(emptySet<String>(), repository.hiddenFromMap.first())
    }

    @Test
    fun `a species outside the guides is downloaded once and kept`() = runBlocking {
        server.species[5] = robin()
        assertNull(repository.species(5).first())

        repository.downloadSpecies(5)
        repository.downloadSpecies(5)

        assertEquals("the page and its Catalan name", listOf("en", "ca"), server.requests.map { it["locale"] })
        val info = repository.species(5).first()!!
        assertEquals("European Robin", info.commonName)
        assertEquals("Aves", info.taxonClass)
        assertEquals("Muscicapidae", info.family)
        assertEquals("The robin is a small bird.", info.summary)
        assertEquals("https://en.wikipedia.org/wiki/Erithacus_rubecula", info.wikipediaUrl)
        assertEquals("only the global IUCN status counts", "LC", info.conservationStatus)
        assertEquals("https://photos.test/medium.jpg", info.images.photo?.url)
        assertEquals("cc-by", info.images.photo?.licence)

        now += 31 * DAY
        server.species[5] = robin().put("preferred_common_name", "pit-roig")
        repository.downloadSpecies(5)
        assertEquals("Pit-roig", repository.species(5).first()?.commonName)
    }

    @Test
    fun `sightings have the Catalan name, or else the English one`() = runBlocking {
        server.put(1, updatedAtMs = DAY) {
            put("taxon", JSONObject("""{"id": 5, "preferred_common_name": "pit-roig", "english_common_name": "Robin"}"""))
        }
        server.put(2, updatedAtMs = DAY) {
            put("taxon", JSONObject("""{"id": 6, "preferred_common_name": null, "english_common_name": "Wren"}"""))
        }
        linkAndSync()

        assertEquals(setOf("Pit-roig", "Wren"), repository.observations.first().map { it.commonName }.toSet())
        assertEquals(emptyList<String?>(), server.requests.map { it["locale"] }.filter { it == "en" })
    }

    @Test
    fun `an unlicensed photo and unknown facts stay empty`() = runBlocking {
        server.species[5] = robin().apply {
            getJSONObject("default_photo").put("license_code", "cc-by-nc")
            put("wikipedia_summary", JSONObject.NULL)
            remove("conservation_statuses")
        }
        repository.downloadSpecies(5)
        repository.downloadSpecies(6)

        val info = repository.species(5).first()!!
        assertNull(info.images.photo)
        assertNull(info.summary)
        assertNull(info.conservationStatus)
        assertNull("iNaturalist does not know it", repository.species(6).first())
    }

    @Test
    fun `the guide wins and iNaturalist only fills its gaps`() = runBlocking {
        val guide = SpeciesInfo(
            taxonId = 5, scientificName = "Erithacus rubecula", commonName = "Guide robin",
            taxonClass = "Aves", family = null, summary = "Guide text.", wikipediaUrl = "guide",
            conservationStatus = null,
        )
        val withGuide = WildlifeRepository(
            database.dao(), server.api, { content }, { guide.takeIf { _ -> it == 5L } }, { now },
        )
        server.species[5] = robin()
        withGuide.downloadSpecies(5)

        val info = withGuide.species(5).first()!!
        assertEquals("Guide robin", info.commonName)
        assertEquals("Guide text.", info.summary)
        assertEquals("guide", info.wikipediaUrl)
        assertEquals("Muscicapidae", info.family)
        assertEquals("https://photos.test/medium.jpg", info.images.photo?.url)
    }

    private fun robin() = JSONObject(
        """{"id": 5, "name": "Erithacus rubecula", "english_common_name": "European Robin",
        "iconic_taxon_name": "Aves", "wikipedia_summary": "The <b>robin</b> is a small bird.",
        "wikipedia_url": "https://en.wikipedia.org/wiki/Erithacus rubecula",
        "ancestors": [{"rank": "class", "name": "Aves"}, {"rank": "family", "name": "Muscicapidae"}],
        "conservation_statuses": [
            {"status": "EN", "authority": "IUCN Red List", "place": {"id": 7}},
            {"status": "S4", "authority": "NatureServe", "place": null},
            {"status": "LC", "authority": "IUCN Red List", "place": null}],
        "default_photo": {"id": 9, "medium_url": "https://photos.test/medium.jpg",
            "license_code": "cc-by", "attribution": "(c) Photographer"}}""",
    )

    @Test
    fun `first sync downloads every page`() = runBlocking {
        (1L..450L).forEach { server.put(it, updatedAtMs = DAY) }
        server.put(900, updatedAtMs = DAY, userId = 2)
        link("robin")

        assertEquals(SyncResult(added = 450, removed = 0), repository.sync())
        assertEquals((1L..450L).toSet(), ids())
        assertEquals(now, repository.account.first()?.lastSyncedAtMs)
    }

    @Test
    fun `the first download says how far it is and later ones do not`() = runBlocking {
        (1L..450L).forEach { server.put(it, updatedAtMs = DAY) }
        link("robin")
        val seen = mutableListOf<Download?>()
        server.beforeResponse = { seen += repository.downloading.value }

        repository.sync()
        assertEquals(listOf(null, Download(200, 450), Download(400, 450)), seen)
        assertNull(repository.downloading.value)

        seen.clear()
        now += 40 * DAY
        repository.sync()
        assertTrue(seen.size > 1 && seen.all { it == null })
    }

    @Test
    fun `later syncs fetch only what changed`() = runBlocking {
        (1L..450L).forEach { server.put(it, updatedAtMs = DAY) }
        server.put(451, updatedAtMs = 10 * DAY)
        linkAndSync()

        server.put(7, updatedAtMs = 11 * DAY) { put("quality_grade", "research") }
        server.put(452, updatedAtMs = 11 * DAY)
        server.requests.clear()

        assertEquals(SyncResult(added = 1, removed = 0, confirmed = 1), repository.sync())
        assertEquals("one page of changes and one count", 2, server.requests.size)
        assertEquals("research", observation(7).qualityGrade)
        assertEquals(452, ids().size)
    }

    @Test
    fun `an update indexed late is still picked up`() = runBlocking {
        server.put(1, updatedAtMs = DAY)
        server.put(2, updatedAtMs = 10 * DAY)
        linkAndSync()

        server.put(1, updatedAtMs = 10 * DAY - 5 * MINUTE) { put("quality_grade", "research") }
        repository.sync()

        assertEquals("research", observation(1).qualityGrade)
    }

    @Test
    fun `removes observations deleted on iNaturalist`() = runBlocking {
        (1L..450L).forEach { server.put(it, updatedAtMs = DAY) }
        linkAndSync()

        server.observations.remove(3L)
        server.observations.remove(440L)
        server.put(500, updatedAtMs = 2 * DAY)

        assertEquals(SyncResult(added = 1, removed = 2), repository.sync())
        assertEquals(server.observations.keys, ids())
    }

    @Test
    fun `removes the last remaining observation`() = runBlocking {
        server.put(1, updatedAtMs = DAY)
        linkAndSync()
        server.observations.clear()

        assertEquals(SyncResult(added = 0, removed = 1), repository.sync())
        assertTrue(ids().isEmpty())
    }

    @Test
    fun `never deletes on an incomplete list`() = runBlocking {
        (1L..5L).forEach { server.put(it, updatedAtMs = DAY) }
        linkAndSync()
        server.observations.remove(5L)
        server.extraTotal = 3

        assertEquals(0, repository.sync()?.removed)
        assertEquals(5, ids().size)

        server.extraTotal = 0
        assertEquals(1, repository.sync()?.removed)
    }

    @Test
    fun `repairs observations missing from the phone`() = runBlocking {
        (1L..5L).forEach { server.put(it, updatedAtMs = it * DAY) }
        linkAndSync()
        database.dao().deleteObservations(listOf(2L))

        assertEquals(SyncResult(added = 1, removed = 0), repository.sync())
        assertEquals(5, ids().size)
    }

    @Test
    fun `a monthly full sync picks up silent changes`() = runBlocking {
        server.put(1, updatedAtMs = DAY)
        server.put(2, updatedAtMs = 10 * DAY)
        linkAndSync()
        server.put(1, updatedAtMs = DAY) { put("taxon", taxon(5, "New name", "species", 10)) }

        repository.sync()
        assertNull(observation(1).scientificName)
        now += 31 * DAY
        repository.sync()
        assertEquals("New name", observation(1).scientificName)
    }

    @Test
    fun `a sync that fails half way changes nothing and can be retried`() = runBlocking {
        linkAndSync()
        val before = repository.account.first()
        (1L..450L).forEach { server.put(it, updatedAtMs = DAY) }
        val start = server.requests.size
        server.beforeResponse = { if (it > start + 1) throw IOException("signal lost") }

        val error = runCatching { repository.sync() }.exceptionOrNull()

        assertTrue(error is RemoteDataException.NetworkFailure)
        assertTrue(ids().isEmpty())
        assertEquals(before, repository.account.first())

        server.beforeResponse = {}
        assertEquals(450, repository.sync()?.added)
    }

    @Test
    fun `an unreadable response changes nothing`() = runBlocking {
        server.put(1, updatedAtMs = DAY)
        linkAndSync()
        server.put(2, updatedAtMs = 2 * DAY) { remove("uuid") }

        val error = runCatching { repository.sync() }.exceptionOrNull()

        assertTrue(error is RemoteDataException.InvalidResponse)
        assertEquals(setOf(1L), ids())
    }

    @Test
    fun `switching account replaces the data and relinking keeps it`() = runBlocking {
        server.put(1, updatedAtMs = DAY, userId = 1)
        server.put(2, updatedAtMs = DAY, userId = 2)
        linkAndSync()

        link("robin")
        assertEquals(setOf(1L), ids())

        link("wren")
        assertTrue(ids().isEmpty())
        repository.sync()
        assertEquals(setOf(2L), ids())

        repository.unlinkAccount()
        assertTrue(ids().isEmpty())
        assertNull(repository.account.first())
    }

    @Test
    fun `discards a download if the account changes meanwhile`() = runBlocking {
        server.put(1, updatedAtMs = DAY, userId = 1)
        link("robin")
        val start = server.requests.size
        server.beforeResponse = {
            if (it == start + 1) runBlocking { database.dao().switchAccount(2, "wren") }
        }

        assertNull(repository.sync())
        assertTrue(ids().isEmpty())
        assertEquals("wren", repository.account.first()?.login)
    }

    @Test
    fun `progress follows a late identification and a deletion`() = runBlocking {
        server.put(1, updatedAtMs = DAY) { put("place_ids", JSONArray(listOf(6774))) }
        linkAndSync()
        val unidentified = repository.snapshot.first().progress
        assertEquals(0, unidentified.regions.single().essentialsFound)

        server.put(1, updatedAtMs = 2 * DAY) {
            put("place_ids", JSONArray(listOf(6774)))
            put("taxon", taxon(10, "Lynx pardinus", "species", 10))
        }
        repository.sync()
        val identified = repository.snapshot.first().progress
        assertEquals(1, identified.regions.single().essentialsFound)
        assertTrue(identified.xp > unidentified.xp)

        server.observations.clear()
        repository.sync()
        assertEquals(0, repository.snapshot.first().progress.xp)
    }

    @Test
    fun `place names are found once, and never for hidden or approximate places`() = runBlocking {
        fun at(id: Long, latitude: Double?) = testObservation(id).copy(latitude = latitude, longitude = 2.0)
        val sightings = listOf(
            at(1, 41.001), at(2, 41.002), at(3, 42.0), at(4, null), at(5, 43.0).copy(obscured = true), at(6, 44.0),
        )
        val asked = mutableListOf<String>()
        suspend fun find(language: String, offlineAt: String? = null) = repository.findPlaceNames(
            sightings, setOf("uuid-6"), language,
        ) { key, _, _ ->
            if (key == offlineAt) throw IOException("offline")
            asked += key
            PlaceName(key, language, null, null, null, null)
        }

        assertTrue(runCatching { find("ca", offlineAt = "42.00,2.00") }.exceptionOrNull() is IOException)
        assertEquals("what was found before the failure stays", setOf("41.00,2.00"), repository.placeNames.first().keys)
        find("ca")
        find("ca")
        assertEquals(listOf("41.00,2.00", "42.00,2.00"), asked)
        find("en")
        assertEquals(4, asked.size)
    }

    @Test
    fun `stores the details the game needs`() = runBlocking {
        server.put(1, updatedAtMs = DAY) {
            put("observed_on", "2026-05-02")
            put("time_observed_at", "2026-05-02T10:00:00+02:00")
            put("location", "41.5,-2.25")
            put("obscured", true)
            put("captive", true)
            put("description", "Cantava <b>molt</b> fort")
            put("place_ids", JSONArray(listOf(6774, 67952)))
            put("taxon", taxon(20, "Canis lupus signatus", "subspecies", 5, speciesId = 10))
            put(
                "photos",
                JSONArray(
                    listOf(
                        JSONObject().put("url", "https://example.test/photos/9/square.jpg")
                            .put("license_code", "cc-by").put("attribution", "(c) Robin")
                            .put("original_dimensions", JSONObject().put("width", 1500).put("height", 1000)),
                        JSONObject().put("url", "https://example.test/photos/10/square.jpg"),
                        JSONObject().put("url", "https://example.test/photos/11/square.jpg"),
                    ),
                ),
            )
        }
        server.put(2, updatedAtMs = DAY) { put("taxon", taxon(30, "Canis", "genus", 20)) }
        server.put(3, updatedAtMs = DAY) {
            put("location", JSONObject.NULL)
            put("taxon", JSONObject.NULL)
            put("observed_on", JSONObject.NULL)
        }
        linkAndSync()

        with(observation(1)) {
            assertEquals("2026-05-02", observedOn)
            assertEquals(1_777_708_800_000L, observedAtMs)
            assertEquals(41.5, latitude!!, 0.0)
            assertEquals(-2.25, longitude!!, 0.0)
            assertTrue(obscured && captive)
            assertEquals(listOf(6774L, 67952L), placeIds)
            assertEquals("a subspecies counts as its species", 10L, speciesId)
            assertEquals("https://example.test/photos/9/medium.jpg", photoUrl)
            assertEquals("cc-by", photoLicence)
            assertEquals("Cantava <b>molt</b> fort", note)
            assertEquals("the time there, not on this phone", "10:00", observedTime)
            assertEquals(1.5f, photoRatio)
            assertEquals((9..11).map { "https://example.test/photos/$it/medium.jpg" }, photoUrls)
        }
        assertNull("a genus is not yet a species", observation(2).speciesId)
        assertEquals(30L, observation(2).taxonId)
        with(observation(3)) {
            assertNull(latitude)
            assertNull(scientificName)
            assertNull(observedOn)
            assertNull(observedTime)
            assertEquals(emptyList<String>(), photoUrls)
            assertFalse(captive)
        }
    }

    @Test
    fun `existing observations are summarised once, then only news is celebrated`() = runBlocking {
        (1L..300L).forEach { server.put(it, updatedAtMs = DAY) }
        linkAndSync()

        val history = repository.celebration.first() as Celebration.History
        assertEquals(300, history.observationCount)
        repository.celebrationSeen(history)
        assertNull(repository.celebration.first())

        server.put(301, updatedAtMs = 2 * DAY)
        repository.sync()
        val public = repository.celebration.first() as Celebration.Sightings
        assertEquals(301L, public.sightings.single().observation.id)
        assertTrue(public.sightings.single().isNew)
        repository.celebrationSeen(public)
        repository.sync()
        assertNull("each piece of news is shown once", repository.celebration.first())

        server.put(5, updatedAtMs = 3 * DAY) { put("quality_grade", "research") }
        repository.sync()
        val confirmed = repository.celebration.first() as Celebration.Sightings
        assertEquals(5L, confirmed.sightings.single().observation.id)
        assertFalse(confirmed.sightings.single().isNew)
    }

    @Test
    fun `news waits until it has been seen`() = runBlocking {
        linkAndSync()
        server.put(1, updatedAtMs = DAY)
        repository.sync()
        val first = repository.celebration.first() as Celebration.Sightings
        server.put(2, updatedAtMs = 2 * DAY)
        repository.sync()
        // Closing the dialog that showed only the first one must not lose the second.
        repository.celebrationSeen(first)

        val second = repository.celebration.first() as Celebration.Sightings
        assertEquals(listOf(2L), second.sightings.map { it.observation.id })
    }

    @Test
    fun `the first ever observation is celebrated, not treated as history`() = runBlocking {
        linkAndSync()
        assertNull(repository.celebration.first())

        server.put(1, updatedAtMs = DAY)
        repository.sync()

        assertTrue(repository.celebration.first() is Celebration.Sightings)
    }

    @Test
    fun `a deleted observation is no longer news`() = runBlocking {
        linkAndSync()
        server.put(1, updatedAtMs = DAY)
        repository.sync()
        server.observations.clear()
        repository.sync()

        assertNull(repository.celebration.first())
    }

    private suspend fun link(username: String) = repository.linkAccount(repository.findAccount(username)!!)

    private suspend fun linkAndSync() {
        link("robin")
        repository.sync()
    }

    private suspend fun ids(): Set<Long> = repository.observations.first().map { it.id }.toSet()

    private suspend fun observation(id: Long) = repository.observations.first().single { it.id == id }

    private fun taxon(id: Long, name: String, rank: String, level: Int, speciesId: Long = id) =
        JSONObject().put("id", id).put("name", name).put("rank", rank).put("rank_level", level)
            .put("min_species_taxon_id", speciesId)

    private companion object {
        const val MINUTE = 60_000L
        const val DAY = 24 * 60 * MINUTE
    }
}
