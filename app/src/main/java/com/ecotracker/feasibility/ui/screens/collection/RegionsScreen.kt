package com.wildlife.feasibility.ui.screens.collection

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.traversalIndex
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.CORNERS
import com.wildlife.feasibility.ui.album.FilterOption
import com.wildlife.feasibility.ui.album.FilterRow
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.MapWindow
import com.wildlife.feasibility.ui.album.MapWithSheet
import com.wildlife.feasibility.ui.album.PictureTitle
import com.wildlife.feasibility.ui.album.ProgressDots
import com.wildlife.feasibility.ui.album.RegionCard
import com.wildlife.feasibility.ui.album.RegionOnMap
import com.wildlife.feasibility.ui.album.RegionRow
import com.wildlife.feasibility.ui.album.SearchButton
import com.wildlife.feasibility.ui.album.WideCardRow
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WORLD
import com.wildlife.feasibility.ui.album.RegionsKey
import com.wildlife.feasibility.ui.album.Swatch
import com.wildlife.feasibility.ui.album.WildlifeMap
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.regionsStyle
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The world, and over it the list of the regions: `docs/style.md` §10.6. */
@Composable
fun RegionsScreen(state: CollectionUiState, actions: CollectionActions) = AlbumTheme(state.open?.regionKey) {
    val title = stringResource(R.string.regions_title)
    AlbumBackground {
        Box(Modifier.semantics { paneTitle = title }) {
            MapWithSheet(
                // Down, it leaves the whole map and the filters.
                AlbumDimens.Target + pageBottom(), { RegionsMap(state, actions, it) }, { RegionList(state, actions, it) },
            )
        }
    }
}

/** How every region stands, for this map and the one of the home. */
@Composable
internal fun CollectionUiState.regionsOnMap(): List<RegionOnMap> = regions.map { region ->
    val album = album(region.key)
    RegionOnMap(
        region.key, region.name.text(), album?.found ?: region.species, hasAlbum = album != null,
        allIcons = album?.icons.isAllFound(), allEssentials = album?.essentials.isAllFound(),
    )
}

@Composable
private fun RegionsMap(state: CollectionUiState, actions: CollectionActions, modifier: Modifier) = BoxWithConstraints(modifier) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + WildlifeSpacing.Small
    // Higher with large text.
    var controls by remember { mutableStateOf(AlbumDimens.Target) }
    val density = LocalDensity.current
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val regions = state.regionsOnMap()
    val colors = AlbumTheme.colors
    WildlifeMap(
        remember(regions, colors) { regionsStyle(colors, regions) }, stringResource(R.string.regions_map),
        remember(top, controls) { { width, height -> wholeWorld(width, height, (top + controls).value) } },
        Modifier.fillMaxSize(), onRegion = { selected = it.takeIf { key -> regions.any { region -> region.key == key } } },
        selected = selected, top = top + controls, bottom = CORNERS,
    )
    Row(
        Modifier
            .padding(horizontal = WildlifeSpacing.Small)
            .padding(top = top)
            .onSizeChanged { controls = with(density) { it.height.toDp() } }
            .semantics {
                isTraversalGroup = true
                traversalIndex = -1f
            },
        Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically,
    ) {
        IconCircle(AlbumIcons.Back, stringResource(R.string.back), actions.onBack, floating = true)
        SearchButton(stringResource(R.string.regions_search), actions.onSearchAll, Modifier.weight(1f))
    }
    val below = Modifier.align(Alignment.BottomCenter).padding(WildlifeSpacing.Small).padding(bottom = CORNERS + CREDIT)
    val region = regions.firstOrNull { it.key == selected }
    if (region != null) SelectedRegion(region, state.album(region.key), below) { actions.onOpenAlbum(region.key, null) }
    // On a small phone the map needs its room.
    else if (maxHeight > KEY_FROM) RegionsKey(
        below.background(AlbumTheme.colors.surface, AlbumShapes.Large).padding(horizontal = WildlifeSpacing.Card, vertical = WildlifeSpacing.Small),
    )
}

/** What the region that was touched is, and the way into it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SelectedRegion(region: RegionOnMap, album: Album?, modifier: Modifier, onOpen: () -> Unit) {
    val panel = modifier.widthIn(max = PANEL).fillMaxWidth().clip(AlbumShapes.Large).background(AlbumTheme.colors.surface)
    if (album == null) return Column(panel.padding(WildlifeSpacing.Card).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
        Text(region.name, style = AlbumTheme.type.cardNameTwo)
        val seen = if (region.found == 0) "" else pluralStringResource(R.plurals.species_count, region.found, region.found) + ". "
        Text(seen + stringResource(R.string.region_no_catalogue), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
    }
    Box(panel) {
        RegionRow(
            album.regionKey, album.inLandscape, listOf(albumCount(album)), onOpen, divider = false,
        ) {
            FlowRow(
                Modifier.padding(top = WildlifeSpacing.Micro),
                Arrangement.spacedBy(WildlifeSpacing.Card), Arrangement.spacedBy(WildlifeSpacing.Micro),
            ) {
                ListDots(R.string.icons, AlbumTheme.colors.iconFrame, album.icons)
                ListDots(R.string.essentials, AlbumTheme.colors.essentialFrame, album.essentials)
            }
        }
    }
}

/** How many of the Icons or the Essentials are found, as a dot for each. */
@Composable
private fun ListDots(name: Int, frame: Color, entries: List<AlbumEntry>) {
    val found = entries.count(AlbumEntry::found)
    val text = stringResource(name) + ": " + stringResource(R.string.count_of, found, entries.size)
    Row(Modifier.clearAndSetSemantics { contentDescription = text }, Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
        Swatch(Color.Transparent, frame, AlbumDimens.FrameMarkSmall)
        ProgressDots(found, entries.size)
    }
}

private fun List<AlbumEntry>?.isAllFound() = !isNullOrEmpty() && all(AlbumEntry::found)

/** The land where people live, in the part of the map that nothing covers. */
private fun wholeWorld(width: Float, height: Float, top: Float): MapWindow =
    MapWindow.around(WORLD, width * 1.25f, height - top).movedDown(-top / 2)

/** A panel on a tablet does not go from side to side. */
private val PANEL = 420.dp
private val KEY_FROM = 300.dp
/** The credit of the map, which is always in view. */
private val CREDIT = 16.dp

/** Where the user is first, then the regions with something found, and then the others. */
@Composable
private fun RegionList(state: CollectionUiState, actions: CollectionActions, modifier: Modifier) = Column(modifier) {
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val (started, toStart) = state.albums.partition { it.found > 0 }
    // With only one kind of region there is nothing to choose.
    val kinds = listOf(state.albums, started, toStart).takeIf { started.isNotEmpty() && toStart.isNotEmpty() }
    if (kinds != null) FilterRow(
        listOf(R.string.all, R.string.regions_found, R.string.regions_to_start)
            .mapIndexed { i, name -> FilterOption(stringResource(name), count = kinds[i].size) },
        filter, { filter = it },
    )
    val shown = (kinds?.get(filter) ?: state.albums).sortedWith(compareBy({ it.regionKey != state.here }, { it.found == 0 }))
    LazyColumn(contentPadding = pageEnd()) {
        items(shown, key = Album::regionKey) { AlbumRow(it, state.here) { actions.onOpenAlbum(it.regionKey, null) } }
    }
}

/** The album of a region in a list, with what the user has of it. */
@Composable
internal fun AlbumRow(album: Album, here: String?, onClick: () -> Unit) = RegionRow(
    album.regionKey, album.inLandscape,
    if (album.found == 0) listOf(pluralStringResource(R.plurals.album_to_find, album.total, album.total)) else listOf(
        albumCount(album),
        stringResource(
            R.string.region_pages, album.icons.count(AlbumEntry::found), album.icons.size,
            album.essentials.count(AlbumEntry::found), album.essentials.size,
        ),
    ),
    onClick, here = album.regionKey == here,
)

@Composable
private fun albumCount(album: Album) = pluralStringResource(R.plurals.album_found, album.found, album.found, album.total)

/** Why the region of the phone was not found, and what to do instead. */
internal val Locating.problem: Int?
    @StringRes get() = when (this) {
        Locating.DENIED -> R.string.pick_denied
        Locating.FAILED -> R.string.pick_failed
        Locating.NO_ALBUM -> R.string.pick_no_album
        else -> null
    }

/** The first time, when neither the location nor a sighting says which album to open: `docs/style.md` §10.12. */
@Composable
internal fun PickAlbum(albums: List<Album>, locating: Locating, actions: CollectionActions) = AlbumBackground {
    val cards = rememberSpeciesColumns(2).count
    // It says where the phone is before asking the user.
    LaunchedEffect(Unit) { if (locating == Locating.IDLE) actions.onLocate() }
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(bottom = WildlifeSpacing.Section),
    ) {
        item("title") {
            PictureTitle(stringResource(R.string.pick_title), Modifier.padding(bottom = WildlifeSpacing.Screen)) {
                Text(stringResource(R.string.pick_text))
                val problem = locating.problem
                if (problem != null) WildlifeStrip(AlbumIcons.Compass, stringResource(problem))
                val searching = locating == Locating.SEARCHING
                WildlifeButton(
                    stringResource(if (searching) R.string.pick_locating else R.string.pick_locate),
                    { if (!searching) actions.onLocate() },
                ) { Icon(AlbumIcons.Place, null, tint = AlbumTheme.colors.onButton) }
            }
        }
        regionCards(albums, cards) { actions.onOpenAlbum(it, null) }
    }
}

private fun LazyListScope.regionCards(albums: List<Album>, columns: Int, onRegion: (String) -> Unit) =
    items(albums.chunked(columns), key = { it.first().regionKey }) { row ->
        WideCardRow(row, columns) { album, modifier ->
            RegionCard(
                album.regionKey,
                album.inLandscape,
                if (album.found == 0) {
                    pluralStringResource(R.plurals.region_line_empty, album.total, album.total)
                } else {
                    pluralStringResource(
                        R.plurals.region_line, album.found, album.found,
                        album.essentials.count(AlbumEntry::found), album.essentials.size,
                    )
                },
                { onRegion(album.regionKey) },
                modifier,
                small = true,
            )
        }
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
internal fun pageEnd() = PaddingValues(bottom = pageBottom() + WildlifeSpacing.Section)

@Composable
private fun pageBottom() = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
