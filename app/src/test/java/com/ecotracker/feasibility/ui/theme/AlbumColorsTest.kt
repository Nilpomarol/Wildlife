package com.wildlife.feasibility.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test

/** `docs/style.md` §3.5: all text has a contrast of at least 4.5, in every region and theme. */
class AlbumColorsTest {
    @Test
    fun `text can be read on every page and card`() {
        val regions = listOf(AlbumRegions.MEDITERRANEAN, AlbumRegions.EAST_AFRICA, AlbumRegions.CARIBBEAN)
        val pages = regions.flatMap { region ->
            listOf(false, true).flatMap { dark ->
                val colors = albumColors(region, dark)
                listOf("$region dark=$dark" to colors, "$region dark=$dark completed" to colors.completedPage(dark))
            }
        } + listOf("sighting" to SightingColors, "celebration" to CelebrationColors)

        // Only the statistics use it, and they belong to no region.
        val heat = listOf(false, true).map { dark ->
            val colors = albumColors(null, dark)
            colors.heat.mapIndexed { i, step -> "heat $i dark=$dark" to ((if (i < 2) colors.ink else colors.onButton) to step) }
        }.flatten()

        val tooFaint = pages.flatMap { (name, colors) -> colors.texts().map { (text, pair) -> "$name $text" to pair } }.plus(heat)
            .map { (name, pair) -> name to contrast(pair.first, pair.second) }
            .filter { (_, contrast) -> contrast < 4.5f }
        assertTrue(tooFaint.toString(), tooFaint.isEmpty())
    }

    private fun AlbumColors.texts() = mapOf(
        "ink" to (ink to page),
        "inkSoft" to (inkSoft to page),
        "number" to (number to page),
        "card" to (onCard to card),
        "card secondary" to (onCardSoft to card),
        "card number" to (cardNumber to card),
        "Icon card" to (onIconCard to iconCard),
        "Icon card secondary" to (onIconCardSoft to iconCard),
        "Icon card number" to (iconCardNumber to iconCard),
        "button" to (onButton to button),
        "navigation" to (navIdle to nav),
        "current tab" to (navActive to nav),
    )

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
