package com.wildlife.feasibility.ui.album

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pinch
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import coil.size.Size
import com.wildlife.feasibility.GeneratedProgressionConfig
import com.wildlife.feasibility.game.POSTER_LAYER_SPECIES
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.game.speciesToNextLayer
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.EncounterRarity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "ca-w412dp-h892dp")
class AlbumPiecesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `large text gives fewer columns and landscape gives more`() {
        assertEquals(SpeciesColumns(3, SpeciesCardSize.Compact), speciesColumns(3, 1f, landscape = false))
        assertEquals(SpeciesColumns(2, SpeciesCardSize.Compact), speciesColumns(2, 1f, landscape = false))
        assertEquals(SpeciesColumns(6, SpeciesCardSize.Compact), speciesColumns(3, 1f, landscape = true))
        assertEquals(SpeciesColumns(4, SpeciesCardSize.Compact), speciesColumns(2, 1f, landscape = true))
        assertEquals(SpeciesColumns(2, SpeciesCardSize.Compact), speciesColumns(3, 1.3f, landscape = false))
        assertEquals(SpeciesColumns(1, SpeciesCardSize.Row), speciesColumns(3, 2f, landscape = false))
    }

    @Test
    fun `the landscape fills in at the agreed counts`() {
        assertEquals(listOf(0, 1, 1, 2, 3, 4, 5, 6), listOf(0, 1, 9, 10, 25, 50, 249, 250).map(::posterLayers))
        assertEquals(1, speciesToNextLayer(0))
        assertEquals(2, speciesToNextLayer(48))
        assertNull(speciesToNextLayer(250))
    }

    @Test
    fun `every region has its six pictures`() {
        val assets = RuntimeEnvironment.getApplication().assets
        for (region in LANDSCAPE_REGIONS) {
            val pictures = assets.list("landscapes/$region").orEmpty().toList()
            assertEquals(region, (1..POSTER_LAYER_SPECIES.size).map { "$it.webp" }, pictures.sorted())
        }
    }

    @Test
    fun `every level of the progression rules has its emblem`() {
        assertEquals(GeneratedProgressionConfig.levels.map { it.key }, Rank.entries.map { it.key })
    }

    @Test
    fun `an approximate silhouette is pale with a solid edge`() = runBlocking {
        val solid = Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888)
        for (x in 4 until 16) for (y in 4 until 16) solid.setPixel(x, y, Color.BLACK)

        val pale = PaleShape(outlinePx = 2f).transform(solid, Size.ORIGINAL)

        assertEquals("outside", 0, Color.alpha(pale.getPixel(2, 10)))
        assertEquals("edge", 255, Color.alpha(pale.getPixel(5, 10)))
        assertEquals("inside", 66f, Color.alpha(pale.getPixel(10, 10)).toFloat(), 1f)
    }

    @Test
    fun `cards say whether the species is found, in Catalan`() {
        val lynx = SpeciesCardModel(41975, "Linx ibèric", "mammals", 364, found = true, icon = true, rarity = EncounterRarity.VERY_RARE)
        var opened = 0
        composeRule.setContent {
            AlbumTheme {
                SpeciesCardRow(
                    listOf(lynx, lynx.copy(icon = false, name = "Guineu"), lynx.copy(found = false, icon = false, essential = true, name = "Llop")),
                    SpeciesColumns(3, SpeciesCardSize.Three),
                    { opened++ },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Guineu, molt rara, trobada").assertExists()
        composeRule.onNodeWithContentDescription("Llop, imprescindible, encara per trobar").assertExists()
        composeRule.onNodeWithContentDescription("Linx ibèric, icona, molt rara, trobada").assertHasClickAction().performClick()
        assertEquals(1, opened)
    }

    @Test
    fun `one finger goes to the next photo, unless this one is enlarged`() {
        composeRule.setContent {
            AlbumTheme { WholePhotos(listOf("https://photos.test/1/medium.jpg", "https://photos.test/2/medium.jpg"), "Pit-roig", {}) }
        }
        // The page and not the photo, whose own coordinates change with its size.
        val page = composeRule.onRoot()
        page.performTouchInput { pinch(center, center, center + Offset(20f, 0f), center + Offset(100f, 0f)) }
        page.performTouchInput { swipeLeft() }
        composeRule.onNodeWithContentDescription("Foto 1 de 2").assertIsDisplayed()
        page.performTouchInput { pinch(center, center, center + Offset(100f, 0f), center + Offset(10f, 0f)) }
        page.performTouchInput { swipeLeft() }
        composeRule.onNodeWithContentDescription("Foto 2 de 2").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "+en")
    fun `texts are in English on an English phone`() {
        composeRule.setContent {
            AlbumTheme {
                androidx.compose.foundation.layout.Column {
                    RegionPosterCaption(speciesFound = 48)
                    AwardBadge(Award.AllYear, 1, 6 to 8)
                }
            }
        }
        composeRule.onNodeWithText("2 more species and the landscape gains the trees.").assertExists()
        val award = composeRule.onNodeWithText("All year").fetchSemanticsNode()
        assertEquals("1 of 3 stars", award.config.getOrNull(SemanticsProperties.StateDescription))
    }
}
