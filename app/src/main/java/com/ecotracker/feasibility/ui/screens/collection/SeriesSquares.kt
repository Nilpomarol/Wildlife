package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** What each square of [SeriesSquares] means. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SquareNames(outside: Boolean) {
    val colors = AlbumTheme.colors
    FlowRow(
        Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
        Arrangement.spacedBy(WildlifeSpacing.Screen),
    ) {
        SquareName(stringResource(R.string.squares_found)) { square(colors.accent) }
        SquareName(stringResource(R.string.squares_icon)) { square(colors.iconFrame, hole = colors.page) }
        SquareName(stringResource(R.string.squares_to_find)) { square(colors.line) }
        if (outside) SquareName(stringResource(R.string.outside_title)) { square(colors.accent, filled = false) }
    }
}

@Composable
private fun SquareName(name: String, square: DrawScope.() -> Unit) = Row(
    horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically,
) {
    Canvas(Modifier.size(SQUARE), square)
    Text(name, style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
}

/**
 * @param hole tells an Icon from the others without its colour.
 * @param filled false for only the edge, of a species outside the catalogue.
 */
private fun DrawScope.square(color: Color, at: Offset = Offset.Zero, hole: Color? = null, filled: Boolean = true) {
    val size = Size(SQUARE.toPx(), SQUARE.toPx())
    val corner = CornerRadius(AlbumShapes.Photo.topStart.toPx(size, this))
    val line = AlbumDimens.Outline.toPx()
    if (filled) drawRoundRect(color, at, size, corner)
    else drawRoundRect(color, at + Offset(line / 2, line / 2), Size(size.width - line, size.height - line), corner, Stroke(line))
    if (hole != null) drawCircle(hole, SQUARE.toPx() / 5, at + size.center)
}

/** One square for each species of a series: the found ones, then those outside the catalogue and those to find. */
@Composable
internal fun SeriesSquares(row: AlbumRow.Squares, onOpen: () -> Unit) {
    val colors = AlbumTheme.colors
    val heading = row.heading as? AlbumRow.SeriesHeading
    val progress = heading?.progress
    val outside = stringResource(R.string.outside_title)
    val name = progress?.series?.name?.text() ?: outside
    val count = progress?.takeIf { it.total > 0 }?.let { stringResource(R.string.count_of, it.found, it.total) }
        ?: heading?.takeIf { it.isExtra }?.let { pluralStringResource(R.plurals.species_count, it.outside, it.outside) }
    val description = listOfNotNull(name, count, outside.takeIf { count == null && progress != null }).joinToString()
    Column(
        Modifier
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = WildlifeSpacing.Screen)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onOpen(); true }
            },
    ) {
        HorizontalDivider(color = colors.line)
        Row(
            Modifier.padding(top = WildlifeSpacing.Card, bottom = WildlifeSpacing.Small),
            Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically,
        ) {
            Text(name, Modifier.weight(1f), style = AlbumTheme.type.body)
            if (count != null) Text(count, style = AlbumTheme.type.small, color = colors.inkSoft)
            Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = colors.inkSoft)
        }
        BoxWithConstraints(Modifier.fillMaxWidth().padding(bottom = WildlifeSpacing.Card)) {
            val perRow = ((maxWidth + GAP) / (SQUARE + GAP)).toInt().coerceAtLeast(1)
            val rows = (row.entries.size + perRow - 1) / perRow
            Canvas(Modifier.fillMaxWidth().height(SQUARE * rows + GAP * (rows - 1))) {
                val step = (SQUARE + GAP).toPx()
                row.entries.forEachIndexed { i, entry ->
                    val at = Offset(i % perRow * step, i / perRow * step)
                    when {
                        !entry.found -> square(colors.line, at)
                        entry.card.isOutside -> square(colors.accent, at, filled = false)
                        entry.card.icon -> square(colors.iconFrame, at, colors.page)
                        else -> square(colors.accent, at)
                    }
                }
            }
        }
    }
}

private val SQUARE = 12.dp
private val GAP = 3.dp
