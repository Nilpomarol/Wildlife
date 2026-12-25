package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Every species of an album at once, as small squares. A series leads to its place in the album. */
@Composable
fun AlbumIndexScreen(album: Album, actions: CollectionActions) = AlbumTheme(album.regionKey) {
    val across = if (LocalDensity.current.fontScale >= LARGE_TEXT) 1 else 2
    AlbumBackground {
        Column(Modifier.statusBarsPadding()) {
            PageBar(stringResource(R.string.album_index), AlbumIcons.Close, stringResource(R.string.close), actions.onBack)
            LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
                item {
                    Text(stringResource(R.string.index_text), Modifier.padding(horizontal = WildlifeSpacing.Screen))
                }
                album.series.groupBy { it.series.group }.forEach { (group, series) ->
                    item(group) {
                        Text(
                            stringResource(GROUPS.first { it.first == group }.second),
                            Modifier
                                .padding(start = WildlifeSpacing.Screen, top = WildlifeSpacing.Section, bottom = WildlifeSpacing.Small)
                                .semantics { heading() },
                            style = AlbumTheme.type.label,
                            color = AlbumTheme.colors.inkSoft,
                        )
                    }
                    items(series.chunked(across), key = { it.first().series.key }) { row ->
                        Row(
                            Modifier.padding(horizontal = WildlifeSpacing.Screen),
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                        ) {
                            row.forEach {
                                SeriesSquares(it, { actions.onOpenAlbum(album.regionKey, it.series.key) }, Modifier.weight(1f))
                            }
                            repeat(across - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                }
            }
        }
    }
}

/** The bar of a page without a picture. */
@Composable
internal fun PageBar(title: String, icon: ImageVector, description: String, onBack: () -> Unit) = Row(
    Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Micro, vertical = WildlifeSpacing.Small),
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
    verticalAlignment = Alignment.CenterVertically,
) {
    IconCircle(icon, description, onBack)
    Text(title, Modifier.weight(1f).semantics { heading() }, style = AlbumTheme.type.pageTitle)
}

@Composable
private fun SeriesSquares(progress: SeriesProgress, onOpen: () -> Unit, modifier: Modifier) {
    val colors = AlbumTheme.colors
    val name = progress.series.name.text()
    val description = stringResource(R.string.index_series, name, progress.found, progress.total)
    Column(
        modifier
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(vertical = 9.dp)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onOpen(); true }
            },
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val perRow = ((maxWidth + GAP) / (SQUARE_WIDTH + GAP)).toInt().coerceAtLeast(1)
            val rows = (progress.total + perRow - 1) / perRow
            // Found ones first, and the Icons among them darker, as on their cards.
            val fills = progress.entries.sortedBy { !it.found }.map {
                if (!it.found) null else if (it.card.icon) colors.ink else colors.accent
            }
            Canvas(Modifier.fillMaxWidth().height(SQUARE_HEIGHT * rows + GAP * (rows - 1))) {
                val line = 1.dp.toPx()
                fills.forEachIndexed { i, fill ->
                    val at = Offset(
                        (i % perRow) * (SQUARE_WIDTH + GAP).toPx(), (i / perRow) * (SQUARE_HEIGHT + GAP).toPx(),
                    )
                    val size = Size(SQUARE_WIDTH.toPx(), SQUARE_HEIGHT.toPx())
                    val corner = CornerRadius(2.dp.toPx())
                    if (fill != null) drawRoundRect(fill, at, size, corner) else {
                        drawRoundRect(
                            colors.dash, at + Offset(line / 2, line / 2),
                            Size(size.width - line, size.height - line), corner, Stroke(line),
                        )
                    }
                }
            }
        }
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
            Text(name, Modifier.weight(1f), style = AlbumTheme.type.small)
            Text("${progress.found}/${progress.total}", style = AlbumTheme.type.small)
        }
    }
}

private val SQUARE_WIDTH = 9.dp
private val SQUARE_HEIGHT = 11.dp
private val GAP = 3.dp
