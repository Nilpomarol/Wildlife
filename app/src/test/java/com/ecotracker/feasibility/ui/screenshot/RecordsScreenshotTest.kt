package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipe
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.onFirst
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Download
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.readLandShapes
import com.wildlife.feasibility.ui.screens.records.NotInAlbumScreen
import com.wildlife.feasibility.ui.screens.records.NotOnMapScreen
import com.wildlife.feasibility.ui.screens.records.OutingScreen
import com.wildlife.feasibility.ui.screens.records.PhotosScreen
import com.wildlife.feasibility.ui.screens.records.PlaceScreen
import com.wildlife.feasibility.ui.screens.records.PlacesScreen
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsActivity
import com.wildlife.feasibility.ui.screens.records.RecordsScreen
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.screens.records.SightingScreen
import com.wildlife.feasibility.ui.screens.records.TimelineScreen
import com.wildlife.feasibility.ui.screens.records.records
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
        seen(110, species[7], "2026-01-18", DONANA).copy(captive = true),
        seen(111, null, "2026-01-18", DONANA).copy(commonName = "Ànecs", scientificName = "Anatidae"),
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
            loading = false, login = "ocell", downloaded = true, syncedAtMs = 0, rank = Rank.Tracker, rankProgress = 0.6f,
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
        RecordsScreen(state, RecordsActions(), activity)

    @Composable
    private fun Sighting(id: Long, state: RecordsUiState = full) = SightingScreen(uuid(id), state, RecordsActions())

    private fun uuid(id: Long) = all.first { it.id == id }.uuid

    private val home = Shot("home") { Home(full) }
    private val outing = Shot("outing") { OutingScreen(uuid(101), full, RecordsActions()) }
    private val sighting = Shot("sighting") { Sighting(101) }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2500dp-xhdpi")
    fun phone() = capture("", listOf(home, outing))

    private val photos = Shot("photos") { PhotosScreen(full, RecordsActions()) }
    private val timeline = Shot("timeline") { TimelineScreen(full, RecordsActions()) }
    private val places = Shot("places") { PlacesScreen(special, RecordsActions()) }
    private val place = Shot("place") { PlaceScreen(uuid(1), full, RecordsActions()) }
    private val notOnMap = Shot("not-on-map") { NotOnMapScreen(special, RecordsActions()) }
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
    fun lists() = capture("", listOf(photos, timeline, places, place, notOnMap, notInAlbum))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1250dp-xhdpi")
    fun listsWithNothing() = capture(
        "-none",
        listOf(
            Shot("photos") { PhotosScreen(empty, RecordsActions()) }, Shot("timeline") { TimelineScreen(empty, RecordsActions()) },
            Shot("places") { PlacesScreen(empty, RecordsActions()) }, Shot("place") { PlaceScreen("no", full, RecordsActions()) },
            Shot("not-on-map") { NotOnMapScreen(full, RecordsActions()) }, Shot("not-in-album") { NotInAlbumScreen(empty, RecordsActions()) },
            Shot("photos-loading") { PhotosScreen(RecordsUiState(), RecordsActions()) },
            Shot("places-loading") { PlacesScreen(RecordsUiState(), RecordsActions()) },
        ),
        themes = listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theMapOpensAndDivides() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            PlacesScreen(
                full,
                RecordsActions(
                    onPlace = { opened += full.records!!.place(it)!!.name!! }, onSighting = { opened += it },
                    onNotOnMap = { opened += "not on map" },
                ),
            )
        }
        // Too close to each other to show both.
        composeRule.onNodeWithContentDescription("Roses, 3 trobades").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Sant Cugat del Vallès, 12 trobades").performClick()
        composeRule.waitForIdle()
        assertEquals("a group of places comes closer", emptyList<String>(), opened)
        composeRule.onNodeWithContentDescription("Roses, 3 trobades").assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("Mostra-ho tot").performClick()
        composeRule.onNodeWithContentDescription("Andújar", substring = true).assertIsDisplayed().performClick()
        assertEquals(listOf("Roses", "Andújar"), opened)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theMapFollowsTheFingers() {
        composeRule.setContent { PlacesScreen(full, RecordsActions()) }
        val map = composeRule.onNodeWithContentDescription("Mapa amb les teves fotos")
        fun at(place: String) =
            composeRule.onNodeWithContentDescription(place, substring = true).fetchSemanticsNode().positionInRoot
        val before = at("Andújar")
        val apart = before - at("Doñana")

        // Up, which must move the map and not scroll the page.
        map.performTouchInput { swipe(center, center - Offset(100f, 300f), 500) }
        val dragged = at("Andújar") - before
        assertTrue("$dragged", dragged.x in -100f..-60f && dragged.y in -300f..-260f)
        assertEquals(Offset.Zero, map.fetchSemanticsNode().positionInRoot)

        map.performTouchInput {
            pinch(center - Offset(50f, 0f), center - Offset(100f, 0f), center + Offset(50f, 0f), center + Offset(100f, 0f), 500)
        }
        val now = at("Andújar") - at("Doñana")
        assertTrue("$apart to $now", now.getDistance() > apart.getDistance() * 1.4f)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun thePhotosChangeTheirView() {
        composeRule.setContent { PhotosScreen(full, RecordsActions()) }
        composeRule.onNodeWithText("Totes").performClick()
        composeRule.onRoot().captureRoboImage("build/screenshots/records-photos-all.png")
        composeRule.onNodeWithText("Anys").performClick()
        composeRule.onRoot().captureRoboImage("build/screenshots/records-photos-years.png")
        composeRule.onNodeWithText("2026").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1250dp-xhdpi")
    fun others() = capture(
        "",
        listOf(
            sighting,
            Shot("sighting-no-photo") { Sighting(107) },
            Shot("sighting-captive") { Sighting(110) },
            Shot("sighting-unknown") { Sighting(111) },
            Shot("sighting-hidden") { Sighting(108, state(all, hidden = setOf(uuid(108)))) },
            Shot("sighting-wide") { Sighting(108, state(all.map { it.copy(obscured = true) })) },
            Shot("sighting-private") { Sighting(108, state(all.map { it.copy(latitude = null, longitude = null) })) },
            Shot("sighting-gone") { SightingScreen("no", full, RecordsActions()) },
            Shot("home-few") { Home(state(atHome.takeLast(3))) },
            Shot("home-shared") {
                Home(
                    state(atHome.takeLast(3)),
                    RecordsActivity(awaitingShared = true, sharedPhoto = "content://photos/1", nowMs = 9 * DAY_MS),
                )
            },
            Shot("home-begin") { Home(empty.copy(login = null)) },
            Shot("home-none") { Home(empty) },
            Shot("home-downloading") { Home(empty.copy(downloaded = false), RecordsActivity(syncing = true)) },
            Shot("home-download-count") {
                Home(empty.copy(downloaded = false), RecordsActivity(syncing = true, download = Download(400, 1_284)))
            },
            Shot("home-stopped") { Home(empty.copy(downloaded = false), RecordsActivity(syncFailed = true)) },
            Shot("home-loading") { Home(RecordsUiState()) },
            Shot("home-error") { Home(RecordsUiState(loading = false, failed = true)) },
        ),
        themes = listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h2300dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", listOf(home, outing, sighting, photos, timeline, places, place, notOnMap, notInAlbum), themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h3400dp-xhdpi")
    fun veryLargeText() = capture("-very-large", listOf(home, outing, sighting, photos, timeline, places, place, notOnMap, notInAlbum), 1.8f, listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", listOf(home, outing, sighting, photos, places), themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun everythingLeadsSomewhere() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            RecordsScreen(
                full,
                RecordsActions(
                    onOuting = { opened += "outing $it" }, onProfile = { opened += "profile" },
                    onPhotos = { opened += "photos" }, onGoal = { opened += "goal ${it.regionKey}" },
                ),
                RecordsActivity(nowMs = 0),
            )
        }
        composeRule.onNodeWithText("Avui fa 2 anys: Roses", useUnmergedTree = true).assertIsDisplayed().performClick()
        composeRule.onNodeWithContentDescription("El teu carnet.", substring = true).performClick()
        composeRule.onNodeWithText("fotos", useUnmergedTree = true).performClick()
        composeRule.onAllNodes(hasScrollToIndexAction()).onFirst().performScrollToNode(hasText("El teu objectiu"))
        composeRule.onNodeWithText("Te’n falten", substring = true).performClick()
        assertEquals(
            listOf("outing ${full.records!!.outing(uuid(200))!!.id}", "profile", "photos", "goal mediterranean_europe"), opened,
        )
    }

    private fun capture(suffix: String, shots: List<Shot>, fontScale: Float = 1f, themes: List<Boolean> = listOf(false, true)) {
        // Read before drawing, because the test does not wait for other threads.
        readLandShapes(ApplicationProvider.getApplicationContext())
        var shown by mutableStateOf(shots.first() to false)
        composeRule.setContent {
            key(shown) { ScaledFont(fontScale) { SystemTheme(dark = shown.second) { shown.first.content() } } }
        }
        for (shot in shots) for (dark in themes) {
            shown = shot to dark
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage("build/screenshots/records-${shot.name}${if (dark) "-dark" else ""}$suffix.png")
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
