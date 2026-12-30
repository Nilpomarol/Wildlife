package com.wildlife.feasibility.ui.screenshot

import com.wildlife.feasibility.ObservationDensityCell
import com.wildlife.feasibility.ui.album.GeoPoint
import com.wildlife.feasibility.ui.album.WholePhotos
import com.wildlife.feasibility.ui.screens.species.CommonAreas
import com.wildlife.feasibility.ui.screens.species.commonAreas
import com.wildlife.feasibility.ui.theme.AlbumTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.species.ReportedNearby
import com.wildlife.feasibility.ui.screens.species.SpeciesActions
import com.wildlife.feasibility.ui.screens.species.SpeciesScreen
import com.wildlife.feasibility.ui.screens.species.SpeciesUiState
import com.wildlife.feasibility.ui.screens.species.speciesPage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Pictures of the species page with the real catalogue and invented sightings, in
 * `app/build/screenshots/species-*.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SpeciesScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())

    private val others = catalogue.taxa(MEDITERRANEAN).take(120).filter { it.taxonId !in setOf(ROBIN, IBEX, HOOPOE) }
        .mapIndexed { i, taxon -> testObservation(1_000L + i, taxon.taxonId, SPAIN) }

    private fun seen(taxonId: Long, id: Long, day: String?, lat: Double? = 41.4, photo: Boolean = true) =
        testObservation(id, taxonId, SPAIN).copy(
            observedOn = day, latitude = lat, longitude = lat?.let { it - 39.2 },
            photoUrl = "https://photos.test/$id.jpg".takeIf { photo },
        )

    private fun state(
        taxonId: Long, sightings: List<Observation>, region: String? = MEDITERRANEAN, nearby: ReportedNearby? = null,
        described: Boolean = true,
    ): SpeciesUiState {
        val all = sightings + others
        val content = catalogue.gameContent()
        val page = speciesPage(
            taxonId, "Cargol bover", region, null, catalogue.species(taxonId).takeIf { described },
            Snapshot(null, all, content, calculateProgress(all, content)), catalogue,
            placeNames = mapOf("41.40,2.20" to "Sant Cugat del Vallès", "42.30,3.10" to "Roses")
                .mapValues { (key, name) -> PlaceName(key, "ca", name, null, null, null) },
            nearby = nearby,
        )
        val common = CommonAreas(listOf(GeoPoint(-10f, 36f), GeoPoint(18f, 46f)), when (taxonId) {
            ROBIN -> commonAreas(common("robin"))
            IBEX -> commonAreas(common("ibex"))
            else -> emptyList()
        })
        return SpeciesUiState(page.regionKey, page, common = common.takeIf { region != null })
    }

    /** What iNaturalist answered on 27 December 2026 for the Mediterranean. */
    private fun common(name: String) = javaClass.getResource("/common-$name.txt")!!.readText().trim().lines().map { line ->
        val (latitude, longitude, count) = line.split(' ')
        ObservationDensityCell(latitude.toDouble(), longitude.toDouble(), count.toInt())
    }

    private val robin by lazy {
        state(
            ROBIN,
            listOf(
                seen(ROBIN, 5, "2026-05-12"), seen(ROBIN, 4, "2026-01-20", photo = false),
                seen(ROBIN, 3, "2025-11-02", 42.3), seen(ROBIN, 2, "2025-05-03"), seen(ROBIN, 1, "2024-02-09", 42.3),
            ),
        )
    }
    private val lynx by lazy { state(LYNX, listOf(seen(LYNX, 1, "2025-04-18").copy(obscured = true))) }
    private val missing by lazy { state(IBEX, emptyList(), nearby = ReportedNearby(14, 25)) }

    private class Shot(val name: String, val tap: String? = null, val content: @Composable () -> Unit)

    @Composable
    private fun Species(state: SpeciesUiState, reference: Boolean = false) =
        SpeciesScreen(state, SpeciesActions(), reference)

    private val main = listOf(
        Shot("found") { Species(robin) },
        Shot("found-reference", tap = "Foto de referència") { Species(robin) },
        Shot("missing") { Species(missing) },
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1900dp-xhdpi")
    fun phone() = capture(
        "", main + listOf(
            Shot("from-nearby") { Species(missing, reference = true) },
            Shot("map-loading") { Species(missing.copy(common = missing.common!!.copy(areas = null))) },
            Shot("map-year") { Species(missing.copy(common = missing.common!!.copy(pastYear = true))) },
            Shot("map-failed") { Species(robin.copy(common = robin.common!!.copy(areas = null, failed = true))) },
            Shot("photo") {
                AlbumTheme(MEDITERRANEAN) { WholePhotos(listOf("https://photos.test/5/medium.jpg"), "Pit-roig", {}) { Text("Foto: Ann / CC BY") } }
            },
            Shot("found-icon") { Species(lynx) },
            Shot("missing-here") {
                Species(state(HOOPOE, listOf(testObservation(1, HOOPOE, KENYA)), region = MEDITERRANEAN))
            },
            Shot("east-africa") { Species(state(LION, emptyList(), region = "east_africa")) },
            Shot("outside") { Species(state(SNAIL, listOf(seen(SNAIL, 1, "2025-06-01")))) },
            Shot("no-album") { Species(state(ROBIN, listOf(testObservation(1, ROBIN, AUSTRALIA)), region = null)) },
            Shot("nothing-known") { Species(state(SNAIL, emptyList(), region = null, described = false).copy(updateFailed = true)) },
            Shot("loading") { Species(SpeciesUiState(MEDITERRANEAN)) },
            Shot("error") { Species(SpeciesUiState(MEDITERRANEAN, failed = true)) },
        ),
    )

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h1700dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", listOf(main[0], main[2]))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2600dp-xhdpi")
    fun veryLargeText() = capture("-very-large", main, 1.8f, listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", listOf(main[0], main[2]), themes = listOf(false))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h2600dp-xhdpi")
    fun theTextOpensAndTheSpeciesIsOnINaturalist() {
        val opened = mutableListOf<String>()
        composeRule.setContent { SpeciesScreen(robin, SpeciesActions(onUrl = { opened += it })) }
        val button = composeRule.onNodeWithText("Obre-la a iNaturalist")
        val before = button.getUnclippedBoundsInRoot().top
        composeRule.onNodeWithText("Llegeix-ne més").performClick()
        composeRule.onNodeWithText("Llegeix-ne més").assertDoesNotExist()
        assertTrue(button.getUnclippedBoundsInRoot().top > before)
        button.performClick()
        assertEquals(listOf("https://www.inaturalist.org/taxa/$ROBIN"), opened)
    }

    /** What is under the card stays where it is. */
    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun referencePhotoComesWithItsCreditAndMovesNothing() {
        composeRule.setContent { Species(missing) }
        val before = composeRule.onNodeWithText("14 observacions", substring = true).getUnclippedBoundsInRoot()
        composeRule.onNodeWithText("Foto: ", substring = true).assertDoesNotExist()
        composeRule.mainClock.autoAdvance = false
        composeRule.onNodeWithText("Foto de referència").performClick()
        composeRule.mainClock.advanceTimeBy(200)
        composeRule.onRoot().capturePage("build/screenshots/species-turning.png")
        composeRule.mainClock.autoAdvance = true
        composeRule.onNodeWithText("Foto: ", substring = true).assertIsDisplayed()
        assertEquals(before, composeRule.onNodeWithText("14 observacions", substring = true).getUnclippedBoundsInRoot())
        composeRule.onNodeWithText("Silueta").performClick()
        composeRule.onNodeWithText("Foto: ", substring = true).assertDoesNotExist()
    }

    private fun capture(suffix: String, shots: List<Shot>, fontScale: Float = 1f, themes: List<Boolean> = listOf(false, true)) {
        var shown by mutableStateOf(shots.first() to false)
        composeRule.setContent {
            key(shown) { ScaledFont(fontScale) { SystemTheme(dark = shown.second) { shown.first.content() } } }
        }
        for (shot in shots) for (dark in themes) {
            shown = shot to dark
            composeRule.waitForIdle()
            shot.tap?.let { composeRule.onNodeWithText(it, useUnmergedTree = true).performClick() }
            composeRule.waitForIdle()
            composeRule.onRoot().capturePage(
                "build/screenshots/species-${shot.name}${if (dark) "-dark" else ""}$suffix.png",
            )
        }
    }

    private companion object {
        const val MEDITERRANEAN = "mediterranean_europe"
        const val ROBIN = 13094L
        const val HOOPOE = 20969L
        const val LYNX = 41975L
        const val IBEX = 42350L
        const val LION = 41964L
        const val SNAIL = 999_999_999L
        const val SPAIN = 6774L
        const val KENYA = 7042L
        const val AUSTRALIA = 6744L
    }
}
