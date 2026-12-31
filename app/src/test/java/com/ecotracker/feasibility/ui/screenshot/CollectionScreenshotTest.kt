package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.wildlife.feasibility.OpenAlbum
import com.wildlife.feasibility.OpenAlbumReason
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Lineage
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Notice
import com.wildlife.feasibility.ui.screens.collection.AlbumJump
import com.wildlife.feasibility.ui.screens.collection.CollectionActions
import com.wildlife.feasibility.ui.screens.collection.CollectionScreen
import com.wildlife.feasibility.ui.screens.collection.CollectionUiState
import com.wildlife.feasibility.ui.screens.collection.Locating
import com.wildlife.feasibility.ui.screens.collection.RegionsScreen
import com.wildlife.feasibility.ui.screens.collection.SearchScreen
import com.wildlife.feasibility.ui.screens.collection.albums
import com.wildlife.feasibility.ui.screens.collection.mapRegions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
                seen(900_000_000L + i, 6774, 41.0, 2.0).copy(
                    commonName = name,
                    scientificName = if (i == 0) "Trachemys scripta" else "Unlisted $i", iconicTaxon = if (i == 0) "Reptilia" else null,
                )
            } +
            listOf("Swallowtail" to "Insecta", "Painted Lady" to "Insecta", "Emperor Dragonfly" to "Insecta", "Wasp Spider" to "Arachnida")
                .mapIndexed { i, (name, iconic) ->
                    seen(910_000_000L + i, 6774, 41.0, 2.0).copy(
                        commonName = name, scientificName = "Unlisted invertebrate $i", iconicTaxon = iconic,
                        photoUrl = "https://photos.test/$i.jpg".takeIf { i != 1 },
                    )
                } +
            listOf(13094L, 42069L).map { seen(it, 7207, 50.0, 10.0).copy(id = 1_000_000_000 + it, uuid = "north-$it") }
    }

    private val slider = mapOf(900_000_000L to Lineage(900_000_000L, "Reptilia", "Testudines", "Emydidae")) +
        listOf("Insecta" to "Lepidoptera", "Insecta" to "Lepidoptera", "Insecta" to "Odonata", "Arachnida" to "Araneae")
            .mapIndexed { i, (ofClass, order) -> (910_000_000L + i).let { it to Lineage(it, ofClass, order, null) } }

    private fun state(sightings: List<Observation>, open: OpenAlbum?, linked: Boolean = true): CollectionUiState {
        val content = catalogue.gameContent()
        val snapshot = Snapshot(null, sightings, content, calculateProgress(sightings, content), slider)
        return CollectionUiState(
            loading = false, linked = linked, albums = albums(snapshot, catalogue), open = open,
            here = MEDITERRANEAN.takeIf { sightings.isNotEmpty() }, regions = mapRegions(snapshot, catalogue),
        )
    }

    private val full by lazy { state(sampleSightings(), OpenAlbum(MEDITERRANEAN, OpenAlbumReason.HERE)) }
    private val empty by lazy { state(emptyList(), OpenAlbum(EAST_AFRICA, OpenAlbumReason.LAST_REGION), linked = false) }
    private val northAmerica by lazy { firstFound("temperate_boreal_north_america", taxonId = 208700, placeId = 6712) }
    private val eastAsia by lazy { firstFound("temperate_east_asia", taxonId = 39, placeId = 6737) }
    private val borealEurope by lazy { firstFound("boreal_europe", taxonId = 233598, placeId = 7278) }
    private val easternEuropeSteppe by lazy { firstFound("eastern_europe_steppe", taxonId = 77, placeId = 8860) }
    private val siberiaBorealAsia by lazy { firstFound("siberia_boreal_asia", taxonId = 41967, placeId = 7161) }
    private val maghrebSahara by lazy { firstFound("maghreb_sahara", taxonId = 42058, placeId = 7306) }
    private val sahel by lazy { firstFound("sahel", taxonId = 74319, placeId = 7846) }
    private val westCentralTropicalAfrica by lazy { firstFound("west_central_tropical_africa", taxonId = 43580, placeId = 7112) }

    /** A region where the user is, with one Icon found. */
    private fun firstFound(region: String, taxonId: Long, placeId: Long): CollectionUiState {
        val icon = testObservation(1, taxonId, placeId).copy(photoUrl = "https://photos.test/$taxonId.jpg")
        return state(listOf(icon), OpenAlbum(region, OpenAlbumReason.HERE)).copy(here = region)
    }

    private val lion by lazy { full.albums.first { it.regionKey == EAST_AFRICA }.entries.first { it.scientificName == "Panthera leo" } }
    /** One of another region, and one that is in no catalogue any more. */
    private val recent by lazy { full.album!!.entries.take(3).map { it.taxonId } + lion.taxonId + -1L }

    @Composable
    private fun Album(state: CollectionUiState = full, jump: String? = null) =
        CollectionScreen(state, actions, jump = jump?.let { AlbumJump(state.open!!.regionKey, it) })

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
            Shot("outside") { Album(jump = "tort") },
            Shot("squares", tap = "Quadrets") { Album() },
            Shot("invertebrates") { Album(jump = "alta") },
            Shot("search-first") { SearchScreen(full.album!!, full.albums, actions) },
            Shot("search-start") { SearchScreen(full.album!!, full.albums, actions, recent = recent) },
            Shot("search") { SearchScreen(full.album!!, full.albums, actions, "anec") },
            Shot("search-english") { SearchScreen(full.album!!, full.albums, actions, "king") },
            Shot("search-elsewhere") { SearchScreen(full.album!!, full.albums, actions, "lion") },
            Shot("regions") { RegionsScreen(full, actions) },
            Shot("regions-search-start") { SearchScreen(full.album, full.albums, actions, everywhere = true) },
            Shot("search-guess") { SearchScreen(full.album!!, full.albums, actions, "colverd") },
            Shot("search-only-elsewhere") { SearchScreen(full.album!!, full.albums, actions, "ushbuck") },
            Shot("search-icon") { SearchScreen(full.album!!, full.albums, actions, "linx") },
            Shot("regions-search") { SearchScreen(full.album, full.albums, actions, "anec", everywhere = true) },
            Shot("regions-search-region") { SearchScreen(full.album, full.albums, actions, "carib", everywhere = true) },
            Shot("regions-search-none") { SearchScreen(null, full.albums, actions, "xyzxyz") },
            Shot("search-none") { SearchScreen(full.album!!, full.albums, actions, "xyzxyz") },
            Shot("offline") { CollectionScreen(full, actions, notice = Notice(AlbumIcons.Offline, "Sense connexió")) },
            Shot("boreal-europe-offline") { CollectionScreen(borealEurope, actions, notice = Notice(AlbumIcons.Offline, "Sense connexió")) },
            Shot("eastern-europe-steppe-offline") { CollectionScreen(easternEuropeSteppe, actions, notice = Notice(AlbumIcons.Offline, "Sense connexió")) },
            Shot("siberia-boreal-asia-offline") { CollectionScreen(siberiaBorealAsia, actions, notice = Notice(AlbumIcons.Offline, "Sense connexió")) },
            Shot("maghreb-sahara-offline") { CollectionScreen(maghrebSahara, actions, notice = Notice(AlbumIcons.Offline, "Sense connexió")) },
            Shot("sahel-offline") { CollectionScreen(sahel, actions, notice = Notice(AlbumIcons.Offline, "Sense connexió")) },
            Shot("west-central-tropical-africa-offline") { CollectionScreen(westCentralTropicalAfrica, actions, notice = Notice(AlbumIcons.Offline, "Sense connexió")) },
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
        Shot("region-mediterranean") { Album() },
        Shot("region-east-africa") { Album(full.copy(open = OpenAlbum(EAST_AFRICA, OpenAlbumReason.CHOSEN))) },
        Shot("region-caribbean") { Album(full.copy(open = OpenAlbum("caribbean", OpenAlbumReason.CHOSEN))) },
        Shot("region-southern-africa") { Album(full.copy(open = OpenAlbum("southern_africa", OpenAlbumReason.CHOSEN))) },
    )

    private val newRegions = listOf(
        Shot("region-north-america") { Album(northAmerica) },
        Shot("region-east-asia") { Album(eastAsia) },
        Shot("region-boreal-europe") { Album(borealEurope) },
        Shot("region-eastern-europe-steppe") { Album(easternEuropeSteppe) },
        Shot("region-siberia-boreal-asia") { Album(siberiaBorealAsia) },
        Shot("region-maghreb-sahara") { Album(maghrebSahara) },
        Shot("region-sahel") { Album(sahel) },
        Shot("region-west-central-tropical-africa") { Album(westCentralTropicalAfrica) },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2300dp-xhdpi")
    fun regions() = capture("", longPages + newRegions)

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h1400dp-xhdpi")
    fun smallPhoneInEnglish() = capture(
        "-small-en", listOf(
            Shot("album") { Album() },
            Shot("squares", tap = "Squares") { Album() },
            Shot("search") { SearchScreen(full.album!!, full.albums, actions, "swift") }, Shot("search-start") { SearchScreen(full.album, full.albums, actions, recent = recent) },
        ) + longPages.take(1) + newRegions + Shot("regions") { RegionsScreen(full, actions) },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1700dp-xhdpi")
    fun largeText() = capture(
        "-large",
        listOf(Shot("album") { Album() }, longPages.first()) + newRegions + Shot("regions") { RegionsScreen(full, actions) },
        1.4f,
        listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2300dp-xhdpi")
    fun veryLargeText() = capture(
        "-very-large", listOf(
            Shot("album") { Album() },
            Shot("squares", tap = "Quadrets") { Album() },
            Shot("search") { SearchScreen(full.album!!, full.albums, actions, "anec") }, Shot("search-start") { SearchScreen(full.album, full.albums, actions, recent = recent) },
            Shot("search-icon") { SearchScreen(full.album, full.albums, actions, "linx", everywhere = true) },
        ) + longPages.take(1) + Shot("regions") { RegionsScreen(full, actions) },
        1.8f, listOf(false),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", listOf(Shot("album") { Album() }, Shot("jump") { Album(jump = "carn") }) + longPages.take(1) + Shot("regions") { RegionsScreen(full, actions) })

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun anotherRegionStartsFromItsTop() {
        var state by mutableStateOf(full)
        var changes = 0
        composeRule.setContent { CollectionScreen(state, CollectionActions(onRegions = { changes++ })) }
        val list = composeRule.onNode(page)
        list.performScrollToNode(hasText("Per trobar"))
        composeRule.onNodeWithText("Per trobar").performClick()
        state = state.copy(open = OpenAlbum(EAST_AFRICA, OpenAlbumReason.CHOSEN))
        composeRule.onNodeWithText("Àfrica oriental").assertIsDisplayed()
        composeRule.onNodeWithText("${full.album(EAST_AFRICA)!!.found} de ${full.album(EAST_AFRICA)!!.total} espècies", substring = true).assertIsDisplayed()
        composeRule.onNodeWithText("Totes les regions").performClick()
        assertEquals(1, changes)
        // What was chosen to see stays.
        list.performScrollToNode(hasText("Per trobar"))
        composeRule.onNodeWithText("Per trobar").assertIsSelected()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1700dp-xhdpi")
    fun theSearchGoesToEveryRegionAndBack() {
        val opened = mutableListOf<String?>()
        val species = mutableListOf<Long>()
        composeRule.setContent {
            SearchScreen(
                full.album, full.albums,
                CollectionActions(onSpecies = { entry, _ -> species += entry.taxonId }, onOpenAlbum = { region, series -> opened += series ?: region }),
                recent = recent,
            )
        }
        fun type(text: String) = composeRule.onNode(hasSetTextAction()).performTextReplacement(text)
        composeRule.onNodeWithText("Obertes fa poc").assertExists()
        composeRule.onNode(hasContentDescription(lion.card.name, substring = true) and hasContentDescription("Àfrica oriental", substring = true)).performClick()
        assertEquals(listOf(lion.taxonId), species)
        // Only part of a word, and in another region.
        type("ushbuck")
        composeRule.onNodeWithText("Cerca a totes les regions").performClick()
        composeRule.onNode(hasContentDescription("Northern Bushbuck", substring = true)).assertExists()
        type("carib")
        composeRule.onNodeWithText("Carib").performClick()
        type("")
        composeRule.onNodeWithText("Àfrica oriental").performClick()
        type("anec")
        composeRule.onNodeWithText("Ànecs, oques i cignes").assertDoesNotExist()
        composeRule.onNodeWithText("Europa mediterrània").performClick()
        composeRule.onNodeWithText("Ànecs, oques i cignes").performClick()
        val duck = hasContentDescription("Ànec cuallarg", substring = true)
        composeRule.onNode(duck).assertExists()
        composeRule.onNodeWithText("Trobades").performClick()
        composeRule.onNode(duck).assertDoesNotExist()
        assertEquals(listOf("caribbean", "east_africa", "anec"), opened)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theListOfRegions() {
        val opened = mutableListOf<String>()
        composeRule.setContent {
            RegionsScreen(full, CollectionActions(onOpenAlbum = { region, _ -> opened += region }, onSearchAll = { opened += "search" }))
        }
        composeRule.onNodeWithText("Ets aquí", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("Per començar").performClick()
        composeRule.onNodeWithText("Àfrica oriental").assertDoesNotExist()
        composeRule.onNode(page).performScrollToNode(hasText("Carib"))
        composeRule.onNodeWithText("Carib").performClick()
        composeRule.onNodeWithText("Cerca una regió o una espècie").performClick()
        assertEquals(listOf("caribbean", "search"), opened)
        composeRule.onNodeWithText("Totes").performClick()
        // Down, the map has nearly the whole page.
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.Collapse)).performSemanticsAction(SemanticsActions.Collapse)
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Europa mediterrània").assertIsNotDisplayed()
        composeRule.onRoot().capturePage("build/screenshots/collection-regions-map.png")
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun aSeriesOpensUnderTheControls() {
        composeRule.setContent { Album(jump = "carn") }
        val heading = composeRule.onNodeWithText("Carnívors", useUnmergedTree = true).getBoundsInRoot()
        val controls = composeRule.onNodeWithText("Per trobar").getBoundsInRoot()
        assertTrue("$heading, $controls", heading.top >= controls.bottom)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun aSeriesOpensAndCloses() {
        composeRule.setContent { Album(jump = "carn") }
        composeRule.onNodeWithText("+8").performClick()
        composeRule.onNode(page).performScrollToNode(hasText("Mostra’n menys"))
        composeRule.waitForIdle()
        composeRule.onRoot().capturePage("build/screenshots/collection-opened.png")
        composeRule.onNodeWithText("Mostra’n menys").performClick()
        composeRule.onNodeWithText("Carnívors", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithText("+8").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun aSeriesCollapses() {
        composeRule.setContent { Album(jump = "carn") }
        composeRule.onNodeWithText("Carnívors").performSemanticsAction(SemanticsActions.Collapse)
        composeRule.onNodeWithText("+8").assertDoesNotExist()
        composeRule.onNodeWithText("Ungulats i elefants").performClick()
        composeRule.waitForIdle()
        composeRule.onRoot().capturePage("build/screenshots/collection-collapsed.png")
        composeRule.onNodeWithText("Carnívors").performClick()
        composeRule.onNodeWithText("+8").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun aSeriesOfSquaresOpensItsCards() {
        composeRule.setContent { Album() }
        val list = composeRule.onNode(page)
        list.performScrollToNode(hasContentDescription("Quadrets"))
        composeRule.onNodeWithContentDescription("Quadrets").performClick()
        list.performScrollToNode(hasContentDescription("Carnívors", substring = true))
        composeRule.onNodeWithContentDescription("Carnívors", substring = true).performClick()
        composeRule.onNodeWithText("Carnívors").assertIsDisplayed()
        composeRule.onNodeWithText("+8").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Raresa, ordre i columnes").assertIsDisplayed()
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theMenuHasTheOrderAndTheColumns() {
        var columns by mutableStateOf(3)
        composeRule.setContent {
            CollectionScreen(full, actions, jump = AlbumJump(MEDITERRANEAN, "carn"), chosenColumns = columns, onColumns = { columns = it })
        }
        composeRule.onNodeWithContentDescription("Raresa, ordre i columnes").performClick()
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screenshots/collection-menu.png")
        composeRule.onNodeWithText("Dues").performClick()
        assertEquals(2, columns)
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun theSpeciesAreFilteredByRarity() {
        composeRule.setContent { Album(jump = "carn") }
        val menu = composeRule.onNodeWithContentDescription("Raresa, ordre i columnes")
        menu.performClick()
        composeRule.onNodeWithText("Rara").performClick()
        // It stays open, to choose more than one.
        composeRule.onNodeWithText("Molt rara").performClick()
        composeRule.waitForIdle()
        captureScreenRoboImage("build/screenshots/collection-rarity-menu.png")
        composeRule.onNodeWithText("Per sèries").performClick()
        composeRule.onNodeWithText("Rara, Molt rara · ", substring = true).assertIsDisplayed()
        composeRule.waitForIdle()
        composeRule.onRoot().capturePage("build/screenshots/collection-rarity.png")
        composeRule.onNodeWithContentDescription("Treu el filtre de raresa").performClick()
        composeRule.onNodeWithText("Rara, Molt rara · ", substring = true).assertDoesNotExist()
    }

    private fun capture(suffix: String, shots: List<Shot>, fontScale: Float = 1f, themes: List<Boolean> = listOf(false, true)) {
        var shown by mutableStateOf(shots.first() to false)
        composeRule.setContent {
            // The screens follow the theme of the phone.
            // Use the preview renderer so the bundled poster is ready when the screenshot is taken.
            CompositionLocalProvider(LocalInspectionMode provides true) {
                key(shown) { ScaledFont(fontScale) { SystemTheme(dark = shown.second) { shown.first.content() } } }
            }
        }
        for (shot in shots) for (dark in themes) {
            shown = shot to dark
            composeRule.waitForIdle()
            shot.tap?.let {
                composeRule.onNode(page).performScrollToNode(hasText(it) or hasContentDescription(it))
                composeRule.onNode(hasText(it) or hasContentDescription(it), useUnmergedTree = true).performClick()
            }
            composeRule.waitForIdle()
            composeRule.onRoot().capturePage(
                "build/screenshots/collection-${shot.name}${if (dark) "-dark" else ""}$suffix.png",
            )
        }
    }

    private companion object {
        /** The page itself, and not a carousel in it. */
        val page = hasScrollToIndexAction() and SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
        const val MEDITERRANEAN = "mediterranean_europe"
        const val EAST_AFRICA = "east_africa"
    }
}
