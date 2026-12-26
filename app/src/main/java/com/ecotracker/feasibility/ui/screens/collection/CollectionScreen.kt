package com.wildlife.feasibility.ui.screens.collection

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.OpenAlbumReason
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.FilterOption
import com.wildlife.feasibility.ui.album.FilterRow
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankButton
import com.wildlife.feasibility.ui.album.RegionPoster
import com.wildlife.feasibility.ui.album.SegmentedTabs
import com.wildlife.feasibility.ui.album.SeriesHeader
import com.wildlife.feasibility.ui.album.SpeciesCardRow
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** Where Collection can lead. [onSpecies] gets null as its region for a species of no album. */
data class CollectionActions(
    val onSpecies: (AlbumEntry, regionKey: String?) -> Unit = { _, _ -> },
    val onRegion: (String) -> Unit = {},
    val onRegions: () -> Unit = {},
    val onSearch: () -> Unit = {},
    val onIndex: () -> Unit = {},
    val onOpenAlbum: (regionKey: String, seriesKey: String?) -> Unit = { _, _ -> },
    val onLocate: () -> Unit = {},
    val onLink: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onProfile: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * The album of one region: `docs/style.md` §10.5. The page does not know why it has the state it
 * has; it only shows it.
 */
@Composable
fun CollectionScreen(
    state: CollectionUiState,
    actions: CollectionActions,
    offline: Boolean = false,
    locating: Locating = Locating.IDLE,
    jump: AlbumJump? = null,
    onJumped: () -> Unit = {},
    rank: Rank = Rank.Tourist,
    rankProgress: Float = 0f,
) = AlbumTheme(state.open?.regionKey) {
    val album = state.album
    when {
        album != null -> key(album.regionKey) {
            AlbumPage(state, album, actions, offline, jump, onJumped) {
                RankButton(rank, rankProgress, actions.onProfile, Modifier.align(Alignment.TopEnd))
            }
        }
        state.failed -> AlbumBackground {
            WildlifeMessage(
                stringResource(R.string.album_failed_title), stringResource(R.string.album_failed),
                Modifier.statusBarsPadding(), stringResource(R.string.retry), actions.onRetry,
            )
        }
        state.loading -> AlbumBackground {
            WildlifeLoading(stringResource(R.string.album_loading), Modifier.statusBarsPadding())
        }
        else -> PickAlbum(state.albums, locating, actions)
    }
}

@Composable
internal fun AlbumBackground(content: @Composable () -> Unit) =
    Box(Modifier.fillMaxSize().background(AlbumTheme.colors.page)) { content() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AlbumPage(
    state: CollectionUiState,
    album: Album,
    actions: CollectionActions,
    offline: Boolean,
    jump: AlbumJump?,
    onJumped: () -> Unit,
    emblem: @Composable BoxScope.() -> Unit,
) {
    var group by rememberSaveable { mutableStateOf<String?>(null) }
    var filter by rememberSaveable { mutableStateOf(FoundFilter.ALL) }
    var order by rememberSaveable { mutableStateOf(AlbumOrder.SERIES) }
    var chosenColumns by rememberSaveable { mutableIntStateOf(3) }
    var opened by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var options by rememberSaveable { mutableStateOf(false) }
    var controlsHeight by remember { mutableIntStateOf(0) }

    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val controlsStay = LocalDensity.current.fontScale < LARGE_TEXT
    val columns = rememberSpeciesColumns(chosenColumns)
    val rows = remember(album, group, filter, order, opened, columns.count) {
        albumRows(album, group, filter, order, opened.toSet(), columns.count)
    }
    val currentRows by rememberUpdatedState(rows)
    val list = rememberLazyListState()

    // A page that opens the album at some place starts from the usual view of it.
    LaunchedEffect(jump) {
        if (jump == null || jump.regionKey != album.regionKey) return@LaunchedEffect
        group = null
        filter = FoundFilter.ALL
        order = AlbumOrder.SERIES
        repeat(2) { withFrameNanos {} }
        val row = if (jump.seriesKey == null) -1 else currentRows.indexOfFirst {
            it is AlbumRow.SeriesHeading && it.progress.series.key == jump.seriesKey ||
                it is AlbumRow.OutsideHeading && jump.seriesKey == AlbumJump.OUTSIDE
        }
        if (row < 0) list.scrollToItem(0)
        else list.scrollToItem(ROWS_START + row, if (controlsStay) -controlsHeight else 0)
        onJumped()
    }

    val posterHeight = when {
        landscape -> 128.dp
        LocalConfiguration.current.smallestScreenWidthDp < 400 -> 180.dp
        else -> 214.dp
    }
    val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    AlbumBackground {
        ScrollingPoster(album, list, posterHeight)
        LazyColumn(
            Modifier.fillMaxSize().padding(top = statusBar),
            state = list,
            contentPadding = PaddingValues(bottom = WildlifeSpacing.Section),
        ) {
            // The first items are always these, whatever they show, so that ROWS_START is right.
            item("poster") {
                val description = stringResource(R.string.album_open_region, regionName(album.regionKey))
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height((posterHeight - statusBar).coerceAtLeast(AlbumDimens.Target)),
                ) {
                    Spacer(
                        Modifier
                            .fillMaxSize()
                            .clickable(role = Role.Button) { actions.onRegion(album.regionKey) }
                            .semantics { contentDescription = description },
                    )
                    emblem()
                }
            }
            item("title") { AlbumTitle(album, actions) }
            item("strip") { AlbumStrip(state, offline, actions.onLink) }
            val controls = @Composable {
                AlbumControls(
                    album, group, filter, landscape && controlsStay,
                    onGroup = { group = it },
                    onFilter = { filter = it },
                    onSearch = actions.onSearch,
                    onIndex = actions.onIndex,
                    onOptions = { options = true },
                    modifier = Modifier.onSizeChanged { controlsHeight = it.height },
                )
            }
            if (controlsStay) stickyHeader("controls") { controls() } else item("controls") { controls() }
            if (rows.isEmpty()) {
                item("empty") {
                    NothingToShow(album, group, filter, onFilter = { filter = it })
                }
            }
            items(rows, key = AlbumRow::key, contentType = { it::class }) { row ->
                when (row) {
                    is AlbumRow.SeriesHeading ->
                        SeriesHeader(row.progress.series.name.text(), row.progress.found, row.progress.total)
                    is AlbumRow.OutsideHeading -> OutsideHeading()
                    is AlbumRow.Cards -> {
                        val outside = row.section == AlbumJump.OUTSIDE
                        SpeciesCardRow(
                            row.entries.map { it.card.copy(line = it.line(order, chosenColumns)) },
                            columns,
                            onSpecies = { card ->
                                val entry = row.entries.first { it.taxonId == card.taxonId }
                                actions.onSpecies(entry, album.regionKey)
                            },
                            modifier = Modifier.padding(horizontal = WildlifeSpacing.Screen),
                            rest = row.rest,
                            onRest = { opened = ArrayList(opened + row.section) },
                        )
                    }
                }
            }
        }
    }
    if (options) {
        AlbumOptions(order, { order = it }, chosenColumns, { chosenColumns = it }, onDismiss = { options = false })
    }
}

/** The poster, title, strip and controls. */
private const val ROWS_START = 4

/** The landscape goes behind the status bar, and leaves with the first item of the list. */
@Composable
private fun ScrollingPoster(album: Album, list: LazyListState, height: Dp) = Box(
    Modifier
        .fillMaxWidth()
        .height(height)
        .graphicsLayer {
            translationY = if (list.firstVisibleItemIndex == 0) -list.firstVisibleItemScrollOffset.toFloat() else -size.height
        },
) { RegionPoster(album.regionKey, posterLayers(album.found), decorative = true) }

@Composable
private fun AlbumTitle(album: Album, actions: CollectionActions) = Column(Modifier.fillMaxWidth()) {
    Row(
        Modifier
            .heightIn(min = AlbumDimens.Target)
            .clickable(
                onClickLabel = stringResource(R.string.album_change_region),
                role = Role.Button,
                onClick = actions.onRegions,
            )
            .padding(start = WildlifeSpacing.Screen, top = 14.dp, end = WildlifeSpacing.Screen),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            regionName(album.regionKey),
            Modifier.weight(1f, fill = false).semantics { heading() },
            style = AlbumTheme.type.pageTitle,
        )
        Icon(AlbumIcons.Down, null, Modifier.size(28.dp))
    }
    val text = if (album.found > 0) {
        pluralStringResource(R.plurals.album_found, album.found, album.found, album.total)
    } else {
        pluralStringResource(R.plurals.album_to_find, album.total, album.total)
    }
    Text(
        leadingNumber(text, if (album.found > 0) album.found else album.total),
        Modifier.padding(start = WildlifeSpacing.Screen, top = 4.dp, end = WildlifeSpacing.Screen, bottom = 6.dp),
        style = AlbumTheme.type.body,
    )
    if (album.outside.isNotEmpty()) {
        TextLink(
            pluralStringResource(R.plurals.album_outside_link, album.outside.size, album.outside.size),
            { actions.onOpenAlbum(album.regionKey, AlbumJump.OUTSIDE) },
            Modifier.padding(start = WildlifeSpacing.Small),
        )
    }
}

/** The number stands out, because it is what the user has. */
@Composable
private fun leadingNumber(text: String, number: Int) = buildAnnotatedString {
    append(text)
    val at = text.indexOf(number.toString())
    val style: SpanStyle = AlbumTheme.type.cardNameTwo.toSpanStyle().copy(color = AlbumTheme.colors.number)
    if (at >= 0) addStyle(style, at, at + number.toString().length)
}

/** At most one line, about what matters most now. */
@Composable
private fun AlbumStrip(state: CollectionUiState, offline: Boolean, onLink: () -> Unit) {
    val place = Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = 6.dp)
    val reason = when (state.open?.reason) {
        OpenAlbumReason.LAST_REGION -> R.string.album_last_region
        OpenAlbumReason.LAST_ALBUM -> R.string.album_last_album
        OpenAlbumReason.NO_ALBUM_HERE -> R.string.album_none_here
        else -> null
    }
    when {
        offline -> WildlifeStrip(AlbumIcons.Offline, stringResource(R.string.album_offline), place)
        reason != null -> WildlifeStrip(AlbumIcons.Compass, stringResource(reason), place)
        !state.linked -> WildlifeStrip(
            AlbumIcons.Camera, stringResource(R.string.album_not_linked), place,
            stringResource(R.string.album_link), onLink,
        )
        // An item of a list without height would not be measured well.
        else -> Spacer(Modifier.height(1.dp))
    }
}

internal val GROUPS = listOf(
    "birds" to R.string.group_birds,
    "mammals" to R.string.group_mammals,
    "reptiles" to R.string.group_reptiles,
    "amphibians" to R.string.group_amphibians,
    "fish" to R.string.group_fish,
)

@Composable
private fun AlbumControls(
    album: Album,
    group: String?,
    filter: FoundFilter,
    sideBySide: Boolean,
    onGroup: (String?) -> Unit,
    onFilter: (FoundFilter) -> Unit,
    onSearch: () -> Unit,
    onIndex: () -> Unit,
    onOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val groups = @Composable { place: Modifier ->
        Row(place, verticalAlignment = Alignment.CenterVertically) {
            IconCircle(
                AlbumIcons.Search, stringResource(R.string.search), onSearch,
                Modifier.padding(start = WildlifeSpacing.Micro),
            )
            FilterRow(
                listOf(FilterOption(stringResource(R.string.all), count = album.foundIn(null))) +
                    GROUPS.map { (key, name) -> FilterOption(stringResource(name), key, album.foundIn(key)) },
                selected = GROUPS.indexOfFirst { it.first == group } + 1,
                onSelect = { onGroup(GROUPS.getOrNull(it - 1)?.first) },
                start = WildlifeSpacing.Micro,
            )
        }
    }
    val tabs = @Composable { place: Modifier ->
        SegmentedTabs(
            listOf(R.string.all, R.string.found, R.string.filter_to_find).map { stringResource(it) },
            filter.ordinal, { onFilter(FoundFilter.entries[it]) }, place,
        )
    }
    val buttons = @Composable {
        IconCircle(AlbumIcons.Index, stringResource(R.string.album_index), onIndex)
        IconCircle(AlbumIcons.Settings, stringResource(R.string.album_options), onOptions)
    }
    val page = modifier.fillMaxWidth().background(AlbumTheme.colors.page).padding(top = 4.dp, bottom = 8.dp)
    val side = Modifier.padding(start = WildlifeSpacing.Screen, top = 6.dp, end = WildlifeSpacing.Small)
    when {
        sideBySide -> Row(page, verticalAlignment = Alignment.CenterVertically) {
            groups(Modifier.weight(1f).padding(end = WildlifeSpacing.Small))
            tabs(Modifier.width(270.dp))
            buttons()
        }
        LocalDensity.current.fontScale >= LARGE_TEXT -> Column(page) {
            groups(Modifier)
            tabs(side.padding(end = WildlifeSpacing.Small))
            Row(side) { buttons() }
        }
        else -> Column(page) {
            groups(Modifier)
            Row(side, verticalAlignment = Alignment.CenterVertically) {
                tabs(Modifier.weight(1f).padding(end = 2.dp))
                buttons()
            }
        }
    }
}

@Composable
private fun OutsideHeading() = Column {
    Text(
        stringResource(R.string.outside_title),
        Modifier
            .padding(start = WildlifeSpacing.Screen, top = WildlifeSpacing.Large, end = WildlifeSpacing.Screen)
            .semantics { heading() },
        style = AlbumTheme.type.series,
    )
    Text(
        stringResource(R.string.outside_text),
        Modifier.padding(start = WildlifeSpacing.Screen, top = 4.dp, end = WildlifeSpacing.Screen, bottom = 10.dp),
        style = AlbumTheme.type.small,
        color = AlbumTheme.colors.inkSoft,
    )
}

/** What goes under the name: how often in that order, and the day when there is room or it matters. */
@Composable
private fun AlbumEntry.line(order: AlbumOrder, columns: Int): String? = when {
    !found -> null
    order == AlbumOrder.MOST_SEEN -> pluralStringResource(R.plurals.sightings, sightings, sightings)
    order == AlbumOrder.NEWEST || columns == 2 -> foundOn?.shortText(appLocale())
    else -> null
}

@Composable
private fun NothingToShow(album: Album, group: String?, filter: FoundFilter, onFilter: (FoundFilter) -> Unit) {
    val missing = album.entries.count { !it.found && (group == null || it.card.group == group) }
    if (filter == FoundFilter.TO_FIND) {
        WildlifeMessage(
            stringResource(R.string.none_missing_title), stringResource(R.string.none_missing_text),
            action = stringResource(R.string.none_missing_action), onAction = { onFilter(FoundFilter.FOUND) },
        )
    } else {
        WildlifeMessage(
            stringResource(R.string.none_found_title),
            pluralStringResource(R.plurals.none_found_text, missing, missing),
            action = stringResource(R.string.none_found_action), onAction = { onFilter(FoundFilter.TO_FIND) },
        )
    }
}

@Composable
private fun AlbumOptions(
    order: AlbumOrder,
    onOrder: (AlbumOrder) -> Unit,
    columns: Int,
    onColumns: (Int) -> Unit,
    onDismiss: () -> Unit,
) = WildlifeSheet(stringResource(R.string.album_options_title), onDismiss) {
    AlbumOptionsContent(order, onOrder, columns, onColumns)
    WildlifeButton(stringResource(R.string.done), onDismiss, Modifier.padding(top = WildlifeSpacing.Section))
}

@Composable
internal fun AlbumOptionsContent(
    order: AlbumOrder,
    onOrder: (AlbumOrder) -> Unit,
    columns: Int,
    onColumns: (Int) -> Unit,
) = Column {
    Text(stringResource(R.string.album_order), style = AlbumTheme.type.label, color = AlbumTheme.colors.inkSoft)
    listOf(
        AlbumOrder.SERIES to R.string.album_order_series,
        AlbumOrder.NEWEST to R.string.album_order_newest,
        AlbumOrder.MOST_SEEN to R.string.album_order_most_seen,
        AlbumOrder.NAME to R.string.album_order_name,
    ).forEach { (option, name) ->
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = AlbumDimens.Target)
                .selectable(option == order, role = Role.RadioButton) { onOrder(option) },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(name), Modifier.weight(1f),
                style = if (option == order) AlbumTheme.type.label else AlbumTheme.type.body,
            )
            if (option == order) Icon(AlbumIcons.Check, null)
        }
    }
    Text(
        stringResource(R.string.album_columns),
        Modifier.padding(top = WildlifeSpacing.Card, bottom = WildlifeSpacing.Small),
        style = AlbumTheme.type.label,
        color = AlbumTheme.colors.inkSoft,
    )
    SegmentedTabs(
        listOf(stringResource(R.string.album_columns_three), stringResource(R.string.album_columns_two)),
        if (columns == 3) 0 else 1, { onColumns(3 - it) }, onPanel = true,
    )
}
