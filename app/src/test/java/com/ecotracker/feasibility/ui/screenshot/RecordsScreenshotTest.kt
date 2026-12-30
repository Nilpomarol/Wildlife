package com.wildlife.feasibility.ui.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.wildlife.feasibility.CachedNearbyDiscovery
import com.wildlife.feasibility.NearbySpecies
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Download
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.PageDots
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.screens.collection.Locating
import com.wildlife.feasibility.ui.screens.nearby.nearbyResults
import com.wildlife.feasibility.ui.screens.profile.DataScreen
import com.wildlife.feasibility.ui.screens.profile.SettingsActions
import com.wildlife.feasibility.ui.screens.records.AnimalsScreen
import com.wildlife.feasibility.ui.screens.records.AnimalsView
import com.wildlife.feasibility.ui.screens.records.NotInAlbumScreen
import com.wildlife.feasibility.ui.screens.records.NotOnMapScreen
import com.wildlife.feasibility.ui.screens.records.OutingScreen
import com.wildlife.feasibility.ui.screens.records.PlaceScreen
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsScreen
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.screens.records.SightingScreen
import com.wildlife.feasibility.ui.screens.records.WaitingScreen
import com.wildlife.feasibility.ui.screens.records.records
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pictures of Records, an outing and a sighting with the real catalogue and invented sightings, in
 * `app/build/screenshots/records-*.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RecordsScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val species = catalogue.taxa("mediterranean_europe")
        .map { it.taxonId } - setOf(ROBIN, HOOPOE, LYNX)

    private fun seen(
        id: Long, taxonId: Long?, day: String, at: Pair<Double, Double> = HOME, photos: Int = 1, ratio: Float? = 1.5f,
    ): Observation {
        val urls = List(photos) { "https://photos.test/$id-$it/medium.jpg" }
        return testObservation(id, taxonId, SPAIN).copy(
            observedOn = day, observedTime = "07:29", latitude = at.first, longitude = at.second,
            photoUrl = urls.firstOrNull(), otherPhotoUrls = urls.drop(1), photoRatio = ratio,
        )
    }

    private val trip = listOf(
        seen(101, LYNX, "2026-01-16", ANDUJAR, photos = 3).copy(note = "Tres hores esperant amb fred. Va creuar el camí sense ni mirar-nos."),
        seen(102, species[0], "2026-01-16", ANDUJAR), seen(103, species[1], "2026-01-16", ANDUJAR, ratio = 0.75f),
        seen(104, species[2], "2026-01-16", ANDUJAR), seen(105, species[3], "2026-01-17", DONANA, ratio = 0.75f),
        seen(106, species[4], "2026-01-17", DONANA), seen(107, species[5], "2026-01-17", DONANA, photos = 0),
        seen(108, ROBIN, "2026-01-18", DONANA), seen(109, species[6], "2026-01-18", DONANA, ratio = 2.6f),
        seen(110, species[7], "2026-01-18", DONANA).copy(captive = true, qualityGrade = "casual"),
        seen(111, null, "2026-01-18", DONANA).copy(commonName = "Ànecs", scientificName = "Anatidae", qualityGrade = "needs_id"),
    )
    private val atHome = listOf("2024-11-03", "2025-02-10", "2025-12-08").flatMapIndexed { i, day ->
        listOf(
            seen(10L * i + 1, ROBIN, day), seen(10L * i + 2, species[10 + i], day), seen(10L * i + 3, species[20 + i], day),
        )
    }
    private val all = trip + atHome + seen(200, HOOPOE, "2024-12-26", ROSES, ratio = 0.7f) +
        seen(201, species[30], "2024-12-26", ROSES) + seen(202, species[31], "2024-12-26", ROSES)

    private fun state(sightings: List<Observation>, hidden: Set<String> = emptySet(), catalogue: Catalogue = this.catalogue): RecordsUiState {
        val newestFirst = sightings.sortedByDescending(Observation::observedOn)
        val content = catalogue.gameContent()
        return RecordsUiState(
            loading = false, login = "ocell", downloaded = true, syncedAtMs = 0, rank = RankLevel(Rank.Tracker, 3), rankProgress = 0.6f,
            today = LocalDate.of(2026, 12, 26),
            records = records(
                Snapshot(null, newestFirst, content, calculateProgress(newestFirst, content)), catalogue, hidden,
                mapOf(
                    "41.40,2.20" to "Sant Cugat del Vallès", "38.00,-4.00" to "Andújar", "37.00,-6.40" to "Doñana",
                    "42.30,3.20" to "Roses",
                ).mapValues { (key, name) -> PlaceName(key, "ca", name, null, null, null) },
            ),
        )
    }

    private val full by lazy { state(all) }
    private val empty by lazy { state(emptyList()) }

    private class Shot(val name: String, val content: @Composable () -> Unit)

    @Composable
    private fun Home(state: RecordsUiState, activity: RecordsActivity = RecordsActivity(nowMs = 0)) =
        RecordsScreen(state, RecordsActions(), activity, nearby.takeIf { state.records?.sightings?.isNotEmpty() == true })

    /** What others reported around here this month. */
    private val nearby by lazy {
        val album = full.records!!.albums.first()
        val reported = album.entries.filterIndexed { i, _ -> i % 40 == 3 }.map { NearbySpecies(it.taxonId, null, "", null, 9) }
        nearbyResults(
            CachedNearbyDiscovery(41.39, 2.17, 25, 12, 1_766_100_000_000, reported, album.regionKey), album, null, catalogue.images,
        )
    }

    @Composable
    private fun Sighting(id: Long, state: RecordsUiState = full) = SightingScreen(uuid(id), state, RecordsActions())

    private fun uuid(id: Long) = all.first { it.id == id }.uuid

    private val home = Shot("home") { Home(full) }
    private val homeAnimal = Shot("home-animal") { RecordsScreen(full, RecordsActions(), RecordsActivity(nowMs = 0), nearby, mapFirst = false) }
    private val animals = Shot("animals") { AnimalsScreen(full, RecordsActions()) }
    private val outing = Shot("outing") { OutingScreen(uuid(101), full, RecordsActions()) }
    private val sighting = Shot("sighting") { Sighting(101) }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2500dp-xhdpi")
    fun phone() = capture("", listOf(home, homeAnimal, animals, sightings, twoColumns, twoSightings, outing))

    private val begin = Shot("home-begin") { Home(empty.copy(login = null)) }
    private val downloading = Shot("home-download-count") {
        Home(empty.copy(downloaded = false), RecordsActivity(syncing = true, download = Download(400, 1_284)))
    }
    private val sightings = Shot("animals-sightings") { AnimalsScreen(full, RecordsActions(), AnimalsView.SIGHTINGS) }
    private val twoColumns = Shot("animals-two") { AnimalsScreen(full, RecordsActions(), chosenColumns = 2) }
    private val twoSightings = Shot("animals-sightings-two") { AnimalsScreen(full, RecordsActions(), AnimalsView.SIGHTINGS, chosenColumns = 2) }
    private val mapView = Shot("animals-map") { AnimalsScreen(special, RecordsActions(), AnimalsView.MAP) }
    private val outingInOnePlace = Shot("outing-one-place") {
        OutingScreen(uuid(110), state(trip.filter { it.observedOn!! > "2026-01-16" }), RecordsActions())
    }
    private val place = Shot("place") { PlaceScreen(uuid(1), full, RecordsActions()) }
    private val notOnMap = Shot("not-on-map") { NotOnMapScreen(special, RecordsActions()) }
    private val waiting = Shot("waiting") { WaitingScreen(special, RecordsActions()) }
    private val account = Shot("inaturalist") { DataScreen(special, RecordsActivity(), RecordsActions(), SettingsActions()) }
    private val notInAlbum = Shot("not-in-album") { NotInAlbumScreen(full, RecordsActions()) }

    /** With a sighting for each reason not to be on the map. */
    private val special by lazy {
        state(
            all.map {
                when (it.id) {
                    106L -> it.copy(latitude = null, longitude = null)
                    108L, 109L -> it.copy(obscured = true, latitude = 39.4, longitude = -5.6)
                    else -> it
                }
            },
            hidden = setOf(uuid(105)),
        )
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1250dp-xhdpi")
    fun lists() = capture("", listOf(sighting, sightings, mapView, outingInOnePlace, place, notOnMap, notInAlbum, waiting, account, begin, downloading))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1250dp-xhdpi")
    fun listsWithNothing() = capture(
        "-none",
        listOf(
            Shot("animals-map") { AnimalsScreen(state(listOf(trip[0].copy(latitude = null, longitude = null))), RecordsActions(), AnimalsView.MAP) },
            Shot("animals-species") { AnimalsScreen(state(listOf(trip.last())), RecordsActions()) }, Shot("place") { PlaceScreen("no", full, RecordsActions()) },
            Shot("not-on-map") { NotOnMapScreen(full, RecordsActions()) }, Shot("not-in-album") { NotInAlbumScreen(empty, RecordsActions()) },
        ),
        themes = listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theMapOpensAndDivides() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            AnimalsScreen(
                full,
                RecordsActions(
                    onPlace = { opened += full.records!!.place(it)!!.name!! }, onSighting = { opened += it },
                    onNotOnMap = { opened += "not on map" },
                ),
                AnimalsView.MAP,
            )
        }
        // Too close to each other to show both.
        composeRule.onNodeWithContentDescription("Roses, 3 observacions").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Sant Cugat del Vallès, 12 observacions").performClick()
        composeRule.waitForIdle()
        assertEquals("a group of places comes closer", emptyList<String>(), opened)
        // The list has only the places on the map.
        val list = composeRule.onAllNodes(hasScrollToIndexAction()).onFirst()
        list.performScrollToNode(hasText("Roses"))
        composeRule.onNodeWithText("2 de 4").assertIsDisplayed()
        composeRule.onNodeWithText("Doñana").assertDoesNotExist()
        composeRule.onRoot().capturePage("build/screenshots/records-animals-map-closer.png")
        list.performScrollToIndex(0)
        composeRule.onNodeWithContentDescription("Roses, 3 observacions").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("Mostra-ho tot").performClick()
        composeRule.onNodeWithContentDescription("Andújar", substring = true).assertIsDisplayed().performClick()
        assertEquals(listOf("Roses", "Andújar"), opened)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theAnimalsChangeTheirViewAndTheirGroups() {
        var view by mutableStateOf(AnimalsView.SPECIES)
        var columns by mutableStateOf(3)
        val opened = mutableListOf<String>()
        composeRule.setContent {
            AnimalsScreen(
                full, RecordsActions(onOuting = { opened += full.records!!.outing(it)!!.places.joinToString() }), view, { view = it },
                columns, { columns = it },
            )
        }
        fun picture(name: String) = composeRule.onRoot().capturePage("build/screenshots/records-animals-$name.png")
        composeRule.onNodeWithText("Observacions").performClick()
        composeRule.onNodeWithText("${all.size} observacions").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Agrupa i columnes").performClick()
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screenshots/records-animals-menu.png")
        composeRule.onNodeWithText("Per sortida").performClick()
        composeRule.waitForIdle()
        picture("by-outing")
        composeRule.onNodeWithText("Doñana i Andújar").performClick()
        assertEquals(listOf("Doñana, Andújar"), opened)

        // What was chosen stays in the other view.
        composeRule.onNodeWithText("Espècies").performClick()
        composeRule.onNodeWithText("Doñana i Andújar").assertIsDisplayed()
        // Only a species has a rarity.
        composeRule.onNodeWithContentDescription("Raresa, agrupa i columnes").performClick()
        composeRule.onNodeWithText("Rara").performClick()
        composeRule.onNodeWithText("Per any").performClick()
        composeRule.waitForIdle()
        picture("rarity")
        composeRule.onNodeWithContentDescription("Treu el filtre de raresa").performClick()
        composeRule.onNodeWithContentDescription("Raresa, agrupa i columnes").performClick()
        composeRule.onNodeWithText("Dues").performClick()
        composeRule.waitForIdle()
        assertEquals(2, columns)

        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Mapa").performClick()
        composeRule.mainClock.advanceTimeBy(100)
        picture("switching")
        composeRule.mainClock.autoAdvance = true
        composeRule.onNodeWithContentDescription("Mapa amb les teves fotos").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Agrupa i columnes").assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theAnimalsAreFoundByName() {
        composeRule.setContent { AnimalsScreen(full, RecordsActions()) }
        composeRule.onNodeWithText("Mamífers").performClick()
        composeRule.onNodeWithContentDescription("Cerca els teus animals").performClick()
        val field = composeRule.onNode(hasSetTextAction())
        field.performTextInput("pit")
        composeRule.waitForIdle()
        composeRule.onRoot().capturePage("build/screenshots/records-animals-search.png")
        // Also what the filter was hiding.
        composeRule.onNodeWithContentDescription("Pit-roig", substring = true).assertIsDisplayed()
        field.performTextInput("zzz")
        composeRule.onNodeWithText("Cap dels teus animals", substring = true).assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Esborra").performClick()
        composeRule.onNodeWithContentDescription("Tanca la cerca").performClick()
        composeRule.onNodeWithText("Mamífers").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pit-roig", substring = true).assertDoesNotExist()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1250dp-xhdpi")
    fun others() = capture(
        "",
        listOf(
            Shot("sighting-no-photo") { Sighting(107) },
            Shot("sighting-captive") { Sighting(110) },
            Shot("sighting-unknown") { Sighting(111) },
            Shot("sighting-hidden") { Sighting(108, state(all, hidden = setOf(uuid(108)))) },
            Shot("sighting-wide") { Sighting(108, state(all.map { it.copy(obscured = true) })) },
            Shot("sighting-private") { Sighting(108, state(all.map { it.copy(latitude = null, longitude = null) })) },
            Shot("sighting-needs-id") { Sighting(103, state(all.map { it.copy(qualityGrade = "needs_id") })) },
            Shot("sighting-casual") { Sighting(109, state(all.map { it.copy(qualityGrade = "casual") })) },
            Shot("sighting-other") { Sighting(108, state(trip + atHome.first())) },
            Shot("page-dots") {
                AlbumTheme {
                    Column { listOf(0f, 0.25f, 0.5f, 0.75f, 1f, 2f).forEach { PageDots(3, { it }, Modifier.padding(8.dp)) } }
                }
            },
            Shot("sighting-gone") { SightingScreen("no", full, RecordsActions()) },
            Shot("home-few") { Home(state(atHome.takeLast(3))) },
            Shot("home-newest") { Home(full.copy(today = LocalDate.of(2026, 10, 20)), RecordsActivity(nowMs = 0, offline = true)) },
            Shot("home-week") { Home(full.copy(today = LocalDate.of(2026, 12, 28)), RecordsActivity(nowMs = 9 * DAY_MS)) },
            Shot("home-no-place") {
                Home(state(all.map { if (it.id == 200L) it.copy(latitude = null, longitude = null) else it }))
            },
            Shot("home-no-species") { Home(state(listOf(trip.last()))) },
            Shot("animals-none") { AnimalsScreen(empty, RecordsActions()) },
            Shot("animals-begin") { AnimalsScreen(empty.copy(login = null), RecordsActions()) },
            Shot("animals-loading") { AnimalsScreen(RecordsUiState(), RecordsActions()) },
            Shot("animals-error") { AnimalsScreen(RecordsUiState(loading = false, failed = true), RecordsActions()) },
            Shot("home-shared") {
                Home(
                    state(atHome.takeLast(3)),
                    RecordsActivity(awaitingShared = true, sharedPhoto = "content://photos/1", nowMs = 9 * DAY_MS),
                )
            },
            Shot("home-begin-denied") {
                CompositionLocalProvider(LocalAppRegion provides null) {
                    Home(empty.copy(login = null), RecordsActivity(locating = Locating.DENIED))
                }
            },
            Shot("home-none") { Home(empty) },
            Shot("home-downloading") { Home(empty.copy(downloaded = false), RecordsActivity(syncing = true)) },
            Shot("home-stopped") { Home(empty.copy(downloaded = false), RecordsActivity(syncFailed = true)) },
            Shot("home-loading") { Home(RecordsUiState()) },
            Shot("home-error") { Home(RecordsUiState(loading = false, failed = true)) },
        ),
        themes = listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h2300dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", listOf(begin, home, animals, outing, sighting, sightings, mapView, place, notOnMap, notInAlbum, waiting, account), themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h3400dp-xhdpi")
    fun veryLargeText() = capture("-very-large", listOf(begin, home, animals, outing, sighting, sightings, mapView, place, notOnMap, notInAlbum, waiting, account), 1.8f, listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", listOf(begin, home, animals, outing, sighting, sightings, mapView), themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun everythingLeadsSomewhere() {
        val opened = mutableListOf<String>()
        var mapFirst by mutableStateOf(true)
        composeRule.setContent {
            RecordsScreen(
                full,
                RecordsActions(
                    onSpecies = { id, _, _ -> opened += "species $id" }, onProfile = { opened += "profile" },
                    onRegion = { opened += it }, onAnimals = { opened += "animals" },
                    onGoal = { opened += "goal ${it.regionKey}" }, onRegions = { opened += "regions" },
                ),
                RecordsActivity(nowMs = 0), mapFirst = mapFirst,
            )
        }
        composeRule.onNodeWithText("Les teves regions").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Mapa", substring = true).performClick()
        mapFirst = false
        val list = composeRule.onAllNodes(hasScrollToIndexAction()).onFirst()
        composeRule.onNodeWithText("Avui fa 2 anys").assertIsDisplayed()
        composeRule.onNodeWithText("26 de des. 2024, Roses").performClick()
        composeRule.onNodeWithContentDescription("El teu carnet.", substring = true).performClick()
        list.performScrollToNode(hasText("8 de noves el 2026"))
        composeRule.onNodeWithText("8 de noves el 2026").performClick()
        list.performScrollToNode(hasText("Les teves regions"))
        composeRule.onNode(
            hasScrollToIndexAction() and hasAnyAncestor(hasScrollToIndexAction()) and
                hasAnyDescendant(hasText("Europa mediterrània")),
            useUnmergedTree = true,
        ).performScrollToKey("boreal_europe")
        composeRule.onNodeWithText("Europa boreal", useUnmergedTree = true).performClick()
        list.performScrollToNode(hasText("El teu objectiu"))
        composeRule.onNodeWithText("El teu objectiu").performClick()
        assertEquals(listOf("regions", "species $HOOPOE", "profile", "animals", "boreal_europe", "goal mediterranean_europe"), opened)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theAnimalsLeadToTheirPages() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            AnimalsScreen(
                full,
                RecordsActions(onSpecies = { id, _, _ -> opened += "species $id" }),
            )
        }
        composeRule.onNodeWithText("Mamífers", substring = true).performClick()
        val list = composeRule.onAllNodes(hasScrollToIndexAction()).onFirst()
        list.performScrollToNode(hasContentDescription("Linx ibèric", substring = true))
        composeRule.onNodeWithContentDescription("Linx ibèric", substring = true).performClick()
        assertEquals(listOf("species $LYNX"), opened)
        composeRule.onNodeWithContentDescription("Pit-roig", substring = true).assertDoesNotExist()
    }

    private fun capture(suffix: String, shots: List<Shot>, fontScale: Float = 1f, themes: List<Boolean> = listOf(false, true)) {
        var shown by mutableStateOf(shots.first() to false)
        composeRule.setContent {
            key(shown) { ScaledFont(fontScale) { SystemTheme(dark = shown.second) { shown.first.content() } } }
        }
        for (shot in shots) for (dark in themes) {
            shown = shot to dark
            composeRule.waitForIdle()
            composeRule.onRoot().capturePage("build/screenshots/records-${shot.name}${if (dark) "-dark" else ""}$suffix.png")
        }
    }

    private companion object {
        const val ROBIN = 13094L
        const val HOOPOE = 20969L
        const val LYNX = 41975L
        const val SPAIN = 6774L
        const val DAY_MS = 86_400_000L
        val HOME = 41.4 to 2.2
        val ANDUJAR = 38.0 to -4.0
        val DONANA = 37.0 to -6.4
        val ROSES = 42.3 to 3.2
    }
}
