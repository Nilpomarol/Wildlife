package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * The heading of a series or of a page of cards, with how much of it is found: dots when they fit,
 * and always the count. Its cards follow as [SpeciesCardRow]s, the last one with the rest to find.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeriesHeader(title: String, found: Int, total: Int, modifier: Modifier = Modifier) {
    val ink = AlbumTheme.colors.ink
    FlowRow(
        modifier
            .fillMaxWidth()
            .padding(horizontal = WildlifeSpacing.Screen)
            .padding(top = 22.dp, bottom = 10.dp)
            .semantics(mergeDescendants = true) { heading() },
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.padding(end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, Modifier.weight(1f, fill = false), style = AlbumTheme.type.series, color = ink)
            if (found < total) ProgressDots(found, total)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (found == total) {
                Icon(AlbumIcons.Check, null, Modifier.padding(end = 4.dp).size(20.dp), tint = AlbumTheme.colors.number)
            }
            Text(stringResource(R.string.count_of, found, total), style = AlbumTheme.type.cardNameTwo, color = ink)
        }
    }
}
