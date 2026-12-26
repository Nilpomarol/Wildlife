package com.wildlife.feasibility.ui.screens.records

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.daysOfYearText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Every outing, year by year. */
@Composable
fun TimelineScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.timeline_title), state, actions) { records ->
        if (records.outings.isEmpty()) {
            return@RecordsPage WildlifeMessage(stringResource(R.string.timeline_none_title), stringResource(R.string.timeline_none))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            records.outings.groupBy { it.lastDay.year }.forEach { (year, outings) ->
                item(year) { SectionHeader(year.toString()) }
                items(outings, key = RecordOuting::id) { OutingRow(it) { actions.onOuting(it.id) } }
            }
        }
    }

@Composable
private fun OutingRow(outing: RecordOuting, onOpen: () -> Unit) {
    val colors = AlbumTheme.colors
    // An outing with only captive or unidentified animals has none.
    val species = pluralStringResource(R.plurals.species_count, outing.speciesCount, outing.speciesCount)
        .takeIf { outing.speciesCount > 0 }
    val new = pluralStringResource(R.plurals.new_count, outing.new.size, outing.new.size).takeIf { outing.new.isNotEmpty() }
    val large = LocalDensity.current.fontScale >= LARGE_TEXT
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.outing_open), role = Role.Button, onClick = onOpen)
            .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Screen),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Thumbnail(outing.best, 62.dp)
        Column(Modifier.weight(1f)) {
            Text(outing.title(), style = AlbumTheme.type.cardNameTwo)
            Text(daysOfYearText(outing.firstDay, outing.lastDay, appLocale()), style = AlbumTheme.type.small, color = colors.inkSoft)
            // There is no room for two columns.
            if (large && species != null) Text(listOfNotNull(species, new).joinToString(), style = AlbumTheme.type.small)
        }
        if (!large && species != null) {
            Column(
                Modifier.clearAndSetSemantics { contentDescription = listOfNotNull(species, new).joinToString() },
                horizontalAlignment = Alignment.End,
            ) {
                Text(outing.speciesCount.toString(), style = AlbumTheme.type.section)
                if (new != null) Text(new, style = AlbumTheme.type.small, color = colors.inkSoft)
            }
        }
    }
}
