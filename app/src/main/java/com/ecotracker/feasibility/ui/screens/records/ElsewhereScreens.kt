package com.wildlife.feasibility.ui.screens.records

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.longText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The sightings that are not cards, with the reason: `docs/style.md` §10.16. */
@Composable
fun NotInAlbumScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.outing_not_in_album), state, actions) { records ->
        if (records.unidentified.isEmpty() && records.captive.isEmpty()) {
            return@RecordsPage WildlifeMessage(
                stringResource(R.string.not_in_album_none_title), stringResource(R.string.not_in_album_none), icon = AlbumIcons.Album,
            )
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            reason(R.string.not_in_album_unidentified, R.string.not_in_album_unidentified_text, records.unidentified, actions)
            reason(R.string.sighting_captive, R.string.not_in_album_captive_text, records.captive, actions)
        }
    }

/** The sightings that the map does not show, or not exactly: §10.17. */
@Composable
fun NotOnMapScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.not_on_map_title), state, actions) { records ->
        if (records.hidden.isEmpty() && records.private.isEmpty() && records.approximate.isEmpty()) {
            return@RecordsPage WildlifeMessage(
                stringResource(R.string.not_on_map_none_title), stringResource(R.string.not_on_map_none), icon = AlbumIcons.Place,
            )
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            item("text") { Explanation(R.string.not_on_map_text) }
            reason(R.string.not_on_map_hidden, R.string.sighting_hidden, records.hidden, actions, AlbumIcons.NoMap) { sighting ->
                val name = stringResource(R.string.not_on_map_show_name, sighting.title())
                TextLink(
                    stringResource(R.string.not_on_map_show), { actions.onHiddenFromMap(sighting.uuid, false) },
                    Modifier.semantics { contentDescription = name },
                )
            }
            reason(R.string.sighting_private_title, R.string.not_on_map_private, records.private, actions, AlbumIcons.Question)
            reason(R.string.not_on_map_approximate, R.string.not_on_map_approximate_text, records.approximate, actions, AlbumIcons.Compass)
        }
    }

/** The sightings that the community has still to confirm. */
@Composable
fun WaitingScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.waiting_title), state, actions) { records ->
        if (records.waiting.isEmpty()) {
            return@RecordsPage WildlifeMessage(stringResource(R.string.waiting_none_title), stringResource(R.string.waiting_none), icon = AlbumIcons.Seal)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            item("text") { Explanation(R.string.waiting_text) }
            sightings(records.waiting, actions)
        }
    }

private fun LazyListScope.reason(
    title: Int,
    text: Int,
    sightings: List<Sighting>,
    actions: RecordsActions,
    icon: ImageVector? = null,
    action: (@Composable (Sighting) -> Unit)? = null,
) {
    if (sightings.isEmpty()) return
    item(title) {
        SectionHeader(stringResource(title))
        Explanation(text, icon)
    }
    sightings(sightings, actions, action)
}

private fun LazyListScope.sightings(
    sightings: List<Sighting>, actions: RecordsActions, action: (@Composable (Sighting) -> Unit)? = null,
) {
    items(sightings, key = Sighting::uuid) { sighting ->
        SightingRow(
            sighting,
            listOfNotNull(
                sighting.placeName, sighting.day?.longText(appLocale()) ?: stringResource(R.string.species_no_date),
            ).joinToString(),
            actions.onSighting, action?.let { { it(sighting) } },
        )
    }
}

@Composable
private fun Explanation(text: Int, icon: ImageVector? = null) = Row(
    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Small),
    Arrangement.spacedBy(WildlifeSpacing.Small),
) {
    if (icon != null) Icon(icon, null, Modifier.size(24.dp), tint = AlbumTheme.colors.number)
    Text(stringResource(text), style = AlbumTheme.type.body)
}
