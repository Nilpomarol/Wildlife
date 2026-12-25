package com.wildlife.feasibility.ui.album

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import coil.size.Size
import com.wildlife.feasibility.GeneratedProgressionConfig
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.game.speciesToNextLayer
import com.wildlife.feasibility.ui.theme.AlbumTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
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
        assertEquals(SpeciesColumns(3, SpeciesCardSize.Three), speciesColumns(3, 1f, landscape = false))
        assertEquals(SpeciesColumns(2, SpeciesCardSize.Two), speciesColumns(2, 1f, landscape = false))
        assertEquals(SpeciesColumns(6, SpeciesCardSize.Three), speciesColumns(3, 1f, landscape = true))
        assertEquals(SpeciesColumns(4, SpeciesCardSize.Two), speciesColumns(2, 1f, landscape = true))
        assertEquals(SpeciesColumns(2, SpeciesCardSize.Three), speciesColumns(3, 1.3f, landscape = false))
        assertEquals(SpeciesColumns(3, SpeciesCardSize.Five), speciesColumns(5, 1.3f, landscape = false))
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
        val lynx = SpeciesCardModel(41975, "Linx ibèric", "mammals", 364, found = true, icon = true)
        var opened = 0
        composeRule.setContent {
            AlbumTheme {
                SpeciesCardRow(
                    listOf(lynx, lynx.copy(icon = false, name = "Guineu"), lynx.copy(found = false, name = "Llop")),
                    SpeciesColumns(3, SpeciesCardSize.Three),
                    { opened++ },
                )
            }
        }
        composeRule.onNodeWithContentDescription("Guineu, trobada").assertExists()
        composeRule.onNodeWithContentDescription("Llop, encara per trobar").assertExists()
        composeRule.onNodeWithContentDescription("Linx ibèric, icona, trobada").assertHasClickAction().performClick()
        assertEquals(1, opened)
    }

    @Test
    @Config(qualifiers = "+en")
    fun `texts are in English on an English phone`() {
        composeRule.setContent {
            AlbumTheme {
                androidx.compose.foundation.layout.Column {
                    RegionPosterCaption(speciesFound = 48)
                    AwardBadge(Award.FourSeasons, 3, 4)
                }
            }
        }
        composeRule.onNodeWithText("2 more species and the landscape gains the foreground.").assertExists()
        val award = composeRule.onNodeWithText("Four seasons").fetchSemanticsNode()
        assertEquals("3 of 4", award.config.getOrNull(SemanticsProperties.StateDescription))
    }
}
