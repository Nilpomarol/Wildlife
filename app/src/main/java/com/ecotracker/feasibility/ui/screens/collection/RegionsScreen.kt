package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.LandMap
import com.wildlife.feasibility.ui.album.MapWindow
import com.wildlife.feasibility.ui.album.RegionCard
import com.wildlife.feasibility.ui.album.RegionOnMap
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.album.speciesGrid
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The world and the album of each region: `docs/style.md` §10.6. */
@Composable
fun RegionsScreen(state: CollectionUiState, actions: CollectionActions) = AlbumTheme(state.open?.regionKey) {
    val columns = rememberSpeciesColumns(3)
    AlbumBackground {
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            item("map") {
                LandMap(
                    MapWindow.World,
                    stringResource(R.string.regions_map),
                    Modifier.fillMaxWidth().height(318.dp),
                    regions = state.albums.associate {
                        it.regionKey to if (it.found > 0) RegionOnMap.Found else RegionOnMap.ToFind
                    },
                    onRegion = actions.onRegion,
                )
            }
            item("title") {
                Column(Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = 20.dp)) {
                    Text(
                        stringResource(R.string.regions_title),
                        Modifier.semantics { heading() },
                        style = AlbumTheme.type.pageTitle,
                    )
                    Text(stringResource(R.string.regions_text), Modifier.padding(top = WildlifeSpacing.Micro))
                }
            }
            regionCards(state.albums, actions.onRegion)
            val other = state.withoutAlbum
            if (other.species.isNotEmpty()) {
                item("no-album") {
                    SectionHeader(stringResource(R.string.no_album_title))
                    Text(
                        pluralStringResource(
                            R.plurals.no_album_text, other.species.size, other.species.size,
                            other.regions.map { it.text() }.joinToString(", "),
                        ),
                        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Card),
                    )
                }
                speciesGrid("no-album", other.species.map(AlbumEntry::card), columns) { card ->
                    actions.onSpecies(other.species.first { it.taxonId == card.taxonId }, null)
                }
            }
        }
        BackOverPicture(actions.onBack)
    }
}

/** The first time, when nothing says which album to open: `docs/style.md` §10.12. */
@Composable
internal fun PickAlbum(albums: List<Album>, locating: Locating, actions: CollectionActions) = AlbumBackground {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = WildlifeSpacing.Section),
    ) {
        item("title") {
            Column(
                Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen),
                verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            ) {
                Text(
                    stringResource(R.string.pick_title),
                    Modifier.semantics { heading() },
                    style = AlbumTheme.type.pageTitle,
                )
                Text(stringResource(R.string.pick_text))
                val problem = when (locating) {
                    Locating.DENIED -> R.string.pick_denied
                    Locating.FAILED -> R.string.pick_failed
                    Locating.NO_ALBUM -> R.string.pick_no_album
                    else -> null
                }
                if (problem != null) WildlifeStrip(AlbumIcons.Compass, stringResource(problem))
                val searching = locating == Locating.SEARCHING
                WildlifeButton(
                    stringResource(if (searching) R.string.pick_locating else R.string.pick_locate),
                    { if (!searching) actions.onLocate() },
                )
            }
        }
        regionCards(albums) { actions.onOpenAlbum(it, null) }
    }
}

private fun LazyListScope.regionCards(albums: List<Album>, onRegion: (String) -> Unit) =
    items(albums, key = Album::regionKey) { album ->
        RegionCard(
            album.regionKey,
            album.found,
            if (album.found == 0) {
                pluralStringResource(R.plurals.region_line_empty, album.total, album.total)
            } else {
                pluralStringResource(
                    R.plurals.region_line, album.found, album.found,
                    album.essentials.count(AlbumEntry::found), album.essentials.size,
                )
            },
            { onRegion(album.regionKey) },
            Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = 14.dp),
        )
    }

/** The back button of a page that starts with a picture. It stays while the page scrolls. Screen readers find it first. */
@Composable
internal fun BackOverPicture(onBack: () -> Unit) = Box(
    Modifier
        .statusBarsPadding()
        .padding(WildlifeSpacing.Small)
        .semantics {
            isTraversalGroup = true
            traversalIndex = -1f
        },
) {
    IconCircle(AlbumIcons.Back, stringResource(R.string.back), onBack, floating = true)
}

/** Room under the last item of a page without a bar. */
@Composable
internal fun pageEnd() = PaddingValues(
    bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + WildlifeSpacing.Section,
)
