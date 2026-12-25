package com.wildlife.feasibility.ui.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.OpenAlbum
import com.wildlife.feasibility.OpenAlbumReason
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.WildlifeSheetContent
import com.wildlife.feasibility.ui.album.readLandShapes
import com.wildlife.feasibility.ui.screens.collection.AlbumIndexScreen
import com.wildlife.feasibility.ui.screens.collection.AlbumJump
import com.wildlife.feasibility.ui.screens.collection.AlbumOptionsContent
import com.wildlife.feasibility.ui.screens.collection.AlbumOrder
import com.wildlife.feasibility.ui.screens.collection.CollectionActions
import com.wildlife.feasibility.ui.screens.collection.CollectionScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionUiState
import com.wildlife.feasibility.ui.screens.collection.Locating
import com.wildlife.feasibility.ui.screens.collection.RegionScreen
import com.wildlife.feasibility.ui.screens.collection.RegionsScreen
import com.wildlife.feasibility.ui.screens.collection.SearchScreen
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.collection.withoutAlbum
import com.wildlife.feasibility.ui.theme.AlbumTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pictures of Collection, the regions and the search with the real catalogue and invented
 * sightings, in `app/build/screenshots/collection-*.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CollectionScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val actions = CollectionActions()

    /** One species in three of the Mediterranean, one in eight of East Africa and none of the Caribbean. */
    private fun sampleSightings(): List<Observation> {
        fun seen(taxonId: Long, place: Long, lat: Double, lng: Double) = testObservation(taxonId, taxonId, place).copy(
            photoUrl = if (taxonId % 11 == 0L) null else "https://photos.test/$taxonId.jpg",
            observedOn = "2025-%02d-%02d".format(taxonId % 12 + 1, taxonId % 28 + 1),
            latitude = lat + taxonId % 7 * 0.3, longitude = lng + taxonId % 5 * 0.5,
        )
        val essentials = catalogue.achievements(MEDITERRANEAN).first { it.label == "essentials" }.taxonIds
        val icons = catalogue.achievements(MEDITERRANEAN).first { it.label == "icons" }.taxonIds.take(3)
        return catalogue.taxa(MEDITERRANEAN).map { it.taxonId }
            .filter { it % 3 == 0L && it !in icons || it in essentials || it in icons }
            .map { seen(it, 6774, 40.5, 0.4) } +
            catalogue.taxa(EAST_AFRICA).map { it.taxonId }.filter { it % 8 == 0L }
                .map { seen(it, 7042, -2.0, 35.0).copy(id = -it, uuid = "africa-$it") } +
            listOf("Red-eared Slider", "Garden Snail", "Common Poppy").mapIndexed { i, name ->
                seen(900_000_000L + i, 6774, 41.0, 2.0).copy(commonName = name)
            } +
            listOf(13094L, 42069L).map { seen(it, 7207, 50.0, 10.0).copy(id = 1_000_000_000 + it, uuid = "north-$it") }
    }

    private fun state(sightings: List<Observation>, open: OpenAlbum?, linked: Boolean = true): CollectionUiState {
        val content = catalogue.gameContent()
        val snapshot = Snapshot(null, sightings, content, calculateProgress(sightings, content))
        return CollectionUiState(
            loading = false, linked = linked, albums = albums(snapshot, catalogue), open = open,
            withoutAlbum = withoutAlbum(snapshot, catalogue),
        )
    }

    private val full by lazy { state(sampleSightings(), OpenAlbum(MEDITERRANEAN, OpenAlbumReason.HERE)) }
    private val empty by lazy { state(emptyList(), OpenAlbum(EAST_AFRICA, OpenAlbumReason.LAST_REGION), linked = false) }

    @Composable
    private fun Album(state: CollectionUiState = full, offline: Boolean = false, jump: String? = null) =
        CollectionScreen(state, actions, offline, jump = jump?.let { AlbumJump(state.open!!.regionKey, it) })

    /** Collection as the user would find it on the phone, after one tap on [tap] if there is one. */
    private class Shot(val name: String, val tap: String? = null, val content: @Composable () -> Unit)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun phone() = capture(
        "", listOf(
            Shot("album") { Album() },
            Shot("to-find", tap = "Per trobar") { Album() },
            Shot("birds", tap = "Ocells") { Album() },
            Shot("jump") { Album(jump = "carn") },
            Shot("outside") { Album(jump = AlbumJump.OUTSIDE) },
            Shot("index") { AlbumIndexScreen(full.album!!, actions) },
            Shot("options") {
                AlbumTheme {
                    Column(Modifier.background(AlbumTheme.colors.surface)) {
                        WildlifeSheetContent("Com vols veure-la?") { AlbumOptionsContent(AlbumOrder.SERIES, {}, 3, {}) }
                    }
                }
            },
            Shot("search-start") { SearchScreen(full.album!!, full.albums, actions) },
            Shot("search") { SearchScreen(full.album!!, full.albums, actions, "anec") },
            Shot("search-english") { SearchScreen(full.album!!, full.albums, actions, "king") },
            Shot("search-elsewhere") { SearchScreen(full.album!!, full.albums, actions, "lion") },
            Shot("search-none") { SearchScreen(full.album!!, full.albums, actions, "xyzxyz") },
            Shot("offline") { Album(offline = true) },
            Shot("no-account") { Album(empty.copy(open = OpenAlbum(EAST_AFRICA, OpenAlbumReason.HERE))) },
            Shot("last-region") { Album(empty) },
            Shot("nothing-found", tap = "Trobades") { Album(empty) },
            Shot("pick") { Album(empty.copy(open = null)) },
            Shot("pick-failed") { CollectionScreen(full.copy(open = null), actions, locating = Locating.FAILED) },
            Shot("loading") { Album(CollectionUiState()) },
            Shot("error") { Album(CollectionUiState(loading = false, failed = true)) },
        ),
    )

    private val longPages = listOf(
        Shot("regions") { RegionsScreen(full, actions) },
        Shot("region-mediterranean") { RegionScreen(full.albums[0], actions) },
        Shot("region-east-africa") { RegionScreen(full.album(EAST_AFRICA)!!, actions) },
        Shot("region-caribbean") { RegionScreen(full.album("caribbean")!!, actions) },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2300dp-xhdpi")
    fun regions() = capture("", longPages)

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h1400dp-xhdpi")
    fun smallPhoneInEnglish() = capture(
        "-small-en", listOf(
            Shot("album") { Album() },
            Shot("index") { AlbumIndexScreen(full.album!!, actions) },
            Shot("search") { SearchScreen(full.album!!, full.albums, actions, "swift") },
        ) + longPages.take(2),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1700dp-xhdpi")
    fun largeText() = capture("-large", listOf(Shot("album") { Album() }) + longPages.take(2), 1.4f, listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2300dp-xhdpi")
    fun veryLargeText() = capture(
        "-very-large", listOf(
            Shot("album") { Album() },
            Shot("index") { AlbumIndexScreen(full.album!!, actions) },
            Shot("search") { SearchScreen(full.album!!, full.albums, actions, "anec") },
        ) + longPages.take(2),
        1.8f, listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", listOf(Shot("album") { Album() }, Shot("jump") { Album(jump = "carn") }) + longPages.take(2))

    private fun capture(suffix: String, shots: List<Shot>, fontScale: Float = 1f, themes: List<Boolean> = listOf(false, true)) {
        // Read before drawing, because the test does not wait for other threads.
        readLandShapes(ApplicationProvider.getApplicationContext())
        var shown by mutableStateOf(shots.first() to false)
        composeRule.setContent {
            // The screens follow the theme of the phone.
            key(shown) { ScaledFont(fontScale) { SystemTheme(dark = shown.second) { shown.first.content() } } }
        }
        for (shot in shots) for (dark in themes) {
            shown = shot to dark
            composeRule.waitForIdle()
            shot.tap?.let { composeRule.onNodeWithText(it, useUnmergedTree = true).performClick() }
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage(
                "build/screenshots/collection-${shot.name}${if (dark) "-dark" else ""}$suffix.png",
            )
        }
    }

    private companion object {
        const val MEDITERRANEAN = "mediterranean_europe"
        const val EAST_AFRICA = "east_africa"
    }
}
