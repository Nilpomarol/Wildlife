package com.wildlife.feasibility.ui.album

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** How many cards fit in a row, and their size. */
@Immutable
data class SpeciesColumns(val count: Int, val size: SpeciesCardSize)

/**
 * Three or two columns as the user chose, or five for Essentials and Icons. Fewer with large text
 * and more in landscape.
 */
fun speciesColumns(chosen: Int, fontScale: Float, landscape: Boolean): SpeciesColumns {
    if (chosen == 5) return SpeciesColumns(if (fontScale >= LARGE_TEXT) 3 else 5, SpeciesCardSize.Five)
    val size = if (chosen == 2) SpeciesCardSize.Two else SpeciesCardSize.Three
    return when {
        fontScale >= VERY_LARGE_TEXT -> SpeciesColumns(1, SpeciesCardSize.Row)
        fontScale >= LARGE_TEXT -> SpeciesColumns(2, size)
        landscape -> SpeciesColumns(if (chosen == 2) 4 else 6, size)
        else -> SpeciesColumns(chosen, size)
    }
}

@Composable
fun rememberSpeciesColumns(chosen: Int): SpeciesColumns = speciesColumns(
    chosen,
    LocalDensity.current.fontScale,
    LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE,
)

/**
 * Rows of cards inside a `LazyColumn`, so that a page can have many series and stay fast. The cards
 * of a row have the same height.
 *
 * @param key different for each grid on the page.
 */
fun LazyListScope.speciesGrid(
    key: String,
    species: List<SpeciesCardModel>,
    columns: SpeciesColumns,
    onSpecies: (SpeciesCardModel) -> Unit,
) {
    items(species.chunked(columns.count), key = { "$key-${it.first().taxonId}" }, contentType = { "species" }) { row ->
        SpeciesCardRow(row, columns, onSpecies, Modifier.padding(horizontal = WildlifeSpacing.Screen))
    }
}

/**
 * One row of the grid. A row that is not full keeps the size of its cards.
 *
 * @param rest when it is not 0, one more space that stands for that many species still to find.
 */
@Composable
fun SpeciesCardRow(
    species: List<SpeciesCardModel>,
    columns: SpeciesColumns,
    onSpecies: (SpeciesCardModel) -> Unit,
    modifier: Modifier = Modifier,
    rest: Int = 0,
    onRest: () -> Unit = {},
) {
    val (columnGap, rowGap) = when (columns.size) {
        SpeciesCardSize.Two -> AlbumDimens.GridTwoColumnGap to AlbumDimens.GridTwoRowGap
        SpeciesCardSize.Five -> AlbumDimens.GridFiveColumnGap to AlbumDimens.GridFiveRowGap
        else -> AlbumDimens.GridColumnGap to AlbumDimens.GridRowGap
    }
    Row(
        modifier
            .padding(bottom = rowGap)
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(columnGap),
    ) {
        species.forEach {
            SpeciesCard(it, { onSpecies(it) }, Modifier.weight(1f).fillMaxHeight(), columns.size)
        }
        if (rest > 0) RestCard(rest, onRest, Modifier.weight(1f).fillMaxHeight(), columns.size)
        repeat(columns.count - species.size - (if (rest > 0) 1 else 0)) { Spacer(Modifier.weight(1f)) }
    }
}

/** From here three columns become two, and controls go one under another. */
internal const val LARGE_TEXT = 1.3f

/** From here a card is a whole row. */
internal const val VERY_LARGE_TEXT = 1.7f
