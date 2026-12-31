package com.wildlife.feasibility.ui.screens.collection

import android.content.res.Configuration
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.OpenAlbumReason
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.INVERTEBRATES
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.ChoiceRow
import com.wildlife.feasibility.ui.album.ChoiceTitle
import com.wildlife.feasibility.ui.album.ColumnChoices
import com.wildlife.feasibility.ui.album.FilterOption
import com.wildlife.feasibility.ui.album.FilterRow
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.IconTabs
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.Notice
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.album.RankButton
import com.wildlife.feasibility.ui.album.RarityChoices
import com.wildlife.feasibility.ui.album.RarityStrip
import com.wildlife.feasibility.ui.album.RestCard
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SegmentedTabs
import com.wildlife.feasibility.ui.album.SpeciesCardRow
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMenu
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import kotlinx.coroutines.launch

/** Where Collection can lead. */
data class CollectionActions(
    val onSpecies: (AlbumEntry, regionKey: String) -> Unit = { _, _ -> },
    val onRegions: () -> Unit = {},
    val onSearch: () -> Unit = {},
    val onSearchAll: () -> Unit = {},
    val onOpenAlbum: (regionKey: String, seriesKey: String?) -> Unit = { _, _ -> },
    val onLocate: () -> Unit = {},
    val onLink: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onProfile: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * Everything about one region: `docs/style.md` §10.5. The page
 * does not know why it has the state it has; it only shows it.
 */
@Composable
fun CollectionScreen(
    state: CollectionUiState,
    actions: CollectionActions,
    locating: Locating = Locating.IDLE,
    jump: AlbumJump? = null,
    onJumped: () -> Unit = {},
    rank: RankLevel = RankLevel(Rank.Tourist),
    rankProgress: Float = 0f,
    notice: Notice? = null,
    chosenColumns: Int = 3,
    onColumns: (Int) -> Unit = {},
) = AlbumTheme(state.open?.regionKey) {
    val album = state.album
    when {
        album != null -> AlbumBackground {
            Column(Modifier.statusBarsPadding()) {
                AlbumPage(state, album, actions, jump, onJumped, chosenColumns, onColumns) {
                    RankButton(rank, rankProgress, actions.onProfile, Modifier.align(Alignment.TopEnd), notice)
                }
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
    jump: AlbumJump?,
    onJumped: () -> Unit,
    chosenColumns: Int,
    onColumns: (Int) -> Unit,
    emblem: @Composable BoxScope.() -> Unit,
) {
    var chosenGroup by rememberSaveable { mutableStateOf<String?>(null) }
    // Not every region has invertebrates.
    val group = chosenGroup?.takeIf { it in album.groups.map { (key) -> key } }
    var filter by rememberSaveable { mutableStateOf(FoundFilter.ALL) }
    var order by rememberSaveable { mutableStateOf(AlbumOrder.SERIES) }
    var rarities by rememberSaveable { mutableStateOf(arrayListOf<EncounterRarity>()) }
    var opened by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var collapsed by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var squares by rememberSaveable { mutableStateOf(false) }
    var controlsHeight by remember { mutableIntStateOf(0) }

    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val controlsStay = LocalDensity.current.fontScale < LARGE_TEXT
    val columns = rememberSpeciesColumns(chosenColumns)
    val rows = remember(album, group, filter, order, opened, collapsed, columns.count, squares, rarities) {
        albumRows(album, group, filter, order, opened.toSet(), columns.count, collapsed.toSet(), squares, rarities.toSet())
    }
    val currentRows by rememberUpdatedState(rows)
    // Each region starts from the top. The filters and the order stay.
    val list = key(album.regionKey) { rememberLazyListState() }
    val scope = rememberCoroutineScope()

    /** Goes to where a series starts, or to the top. */
    suspend fun goTo(heading: String?) {
        repeat(2) { withFrameNanos {} }
        val row = currentRows.indexOfFirst { it.key == heading }
        list.scrollToItem(if (row < 0) 0 else ROWS_START + row)
        if (row >= 0 && controlsStay) {
            // The controls cover the top of the list, and have no height until they are on the screen.
            withFrameNanos {}
            list.scrollToItem(ROWS_START + row, -controlsHeight)
        }
    }

    // A page that opens the album at some series starts from the usual view of it.
    LaunchedEffect(jump, album.regionKey) {
        if (jump == null || jump.regionKey != album.regionKey) return@LaunchedEffect
        if (jump.seriesKey != null) {
            chosenGroup = null
            filter = FoundFilter.ALL
            rarities = arrayListOf()
            order = AlbumOrder.SERIES
            collapsed = ArrayList(collapsed - jump.seriesKey)
            squares = false
        }
        goTo(jump.seriesKey?.let { "series-$it" })
        onJumped()
    }

    val posterHeight = when {
        landscape -> 120.dp
        LocalConfiguration.current.smallestScreenWidthDp < 400 -> 150.dp
        else -> 180.dp
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(bottom = WildlifeSpacing.Section),
    ) {
        // The first items are always these, whatever they show, so that ROWS_START is right.
        item("head") { RegionHead(album, posterHeight, actions.onRegions, emblem) }
        item("strip") { AlbumStrip(state, actions.onLink) }
        item("icons") { SpecialPage(stringResource(R.string.icons), album.icons, album, actions) }
        item("essentials") { SpecialPage(stringResource(R.string.essentials), album.essentials, album, actions) }
        item("species") {
            Row(Modifier.padding(end = WildlifeSpacing.Screen), verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(stringResource(R.string.region_species), Modifier.weight(1f))
                IconTabs(
                    listOf(
                        AlbumIcons.TwoColumns to stringResource(R.string.view_cards),
                        AlbumIcons.Index to stringResource(R.string.view_squares),
                    ),
                    if (squares) 1 else 0, { squares = it == 1 }, Modifier.padding(top = WildlifeSpacing.Card),
                )
            }
        }
        val controls = @Composable {
            AlbumControls(
                album, group, filter, rarities.toSet(), landscape && controlsStay,
                onGroup = { chosenGroup = it },
                onFilter = { filter = it },
                onSearch = actions.onSearch,
                onAnyRarity = { rarities = arrayListOf() },
                menu = { AlbumMenu(rarities.toSet(), { rarities = ArrayList(it) }, squares, order, { order = it }, chosenColumns, onColumns) },
                modifier = Modifier.onSizeChanged { controlsHeight = it.height },
            )
        }
        if (controlsStay) stickyHeader("controls") { controls() } else item("controls") { controls() }
        if (rows.isEmpty()) {
            item("empty") {
                if (rarities.isEmpty()) NothingToShow(album, group, filter, onFilter = { filter = it })
                else WildlifeMessage(
                    stringResource(R.string.rarity_none_title), stringResource(R.string.rarity_none_text),
                    action = stringResource(R.string.rarity_clear), onAction = { rarities = arrayListOf() },
                )
            }
        }
        if (squares && rows.isNotEmpty()) item("names") { SquareNames(outside = album.outside.any { it.card.isOutside }) }
        items(rows, key = AlbumRow::key, contentType = { it::class }) { row ->
            when (row) {
                is AlbumRow.SeriesHeading -> {
                    val key = row.progress.series.key
                    val open = key !in collapsed
                    SectionHeader(
                        row.progress.series.name.text(), small = true,
                        detail = if (row.isExtra) pluralStringResource(R.plurals.species_count, row.outside, row.outside) else "",
                        progress = (row.progress.found to row.progress.total).takeIf { row.progress.total > 0 },
                        open = open, onAction = { collapsed = ArrayList(if (open) collapsed + key else collapsed - key) },
                    )
                }
                is AlbumRow.OutsideHeading -> OutsideHeading()
                is AlbumRow.ExtraSeriesNote -> SeriesNote(stringResource(R.string.extra_series_text), Modifier.padding(top = WildlifeSpacing.Screen))
                is AlbumRow.Squares -> SeriesSquares(row) {
                    order = AlbumOrder.SERIES
                    (row.heading as? AlbumRow.SeriesHeading)?.let { collapsed = ArrayList(collapsed - it.progress.series.key) }
                    squares = false
                    scope.launch { goTo(row.heading.key) }
                }
                is AlbumRow.Cards -> {
                    SpeciesCardRow(
                        row.entries.map { it.card.copy(line = it.line(order, chosenColumns)) },
                        columns,
                        onSpecies = { card ->
                            val entry = row.entries.first { it.taxonId == card.taxonId }
                            actions.onSpecies(entry, album.regionKey)
                        },
                        modifier = Modifier.padding(horizontal = WildlifeSpacing.Screen),
                        last = when {
                            row.rest > 0 -> { place -> RestCard(row.rest, { opened = ArrayList(opened + row.section) }, place, columns.size) }
                            row.closes -> { place ->
                                val close = {
                                    val heading = rows.indexOfFirst { it is AlbumRow.SeriesHeading && it.progress.series.key == row.section }
                                    opened = ArrayList(opened - row.section)
                                    // What was on the screen is gone, so go back to where the series starts.
                                    scope.launch { list.scrollToItem(ROWS_START + heading, if (controlsStay) -controlsHeight else 0) }
                                    Unit
                                }
                                RestCard(null, close, place, columns.size)
                            }
                            else -> null
                        },
                    )
                }
            }
        }
    }
}

/** The head, strip, Icons, Essentials, heading and controls. */
private const val ROWS_START = 6

/** At most one line, about what matters most now. */
@Composable
private fun AlbumStrip(state: CollectionUiState, onLink: () -> Unit) {
    val place = Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = 6.dp)
    val reason = when (state.open?.reason) {
        OpenAlbumReason.LAST_REGION -> R.string.album_last_region
        OpenAlbumReason.LAST_ALBUM -> R.string.album_last_album
        OpenAlbumReason.NO_ALBUM_HERE -> R.string.album_none_here
        OpenAlbumReason.LAST_SIGHTING -> R.string.album_last_sighting
        else -> null
    }
    when {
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
    INVERTEBRATES to R.string.group_invertebrates,
)

/** The ones of its filter. The invertebrates are there once it has one. */
private val Album.groups get() = GROUPS.filter { (key) -> key != INVERTEBRATES || has(key) }

@Composable
private fun AlbumControls(
    album: Album,
    group: String?,
    filter: FoundFilter,
    rarities: Set<EncounterRarity>,
    sideBySide: Boolean,
    onGroup: (String?) -> Unit,
    onFilter: (FoundFilter) -> Unit,
    onSearch: () -> Unit,
    onAnyRarity: () -> Unit,
    menu: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = remember(album) { album.groups }
    val groups = @Composable { place: Modifier ->
        Row(place.padding(horizontal = WildlifeSpacing.Micro), verticalAlignment = Alignment.CenterVertically) {
            IconCircle(
                AlbumIcons.Search, stringResource(R.string.search), onSearch,
                Modifier,
            )
            FilterRow(
                listOf(FilterOption(stringResource(R.string.all), count = album.count(null, filter, rarities))) +
                    options.map { (key, name) -> FilterOption(stringResource(name), key, album.count(key, filter, rarities)) },
                selected = options.indexOfFirst { it.first == group } + 1,
                onSelect = { onGroup(options.getOrNull(it - 1)?.first) },
                modifier = Modifier.weight(1f),
                start = WildlifeSpacing.Small,
            )
            menu()
        }
    }
    val tabs = @Composable { place: Modifier ->
        SegmentedTabs(
            listOf(R.string.all, R.string.found, R.string.filter_to_find).map { stringResource(it) },
            filter.ordinal, { onFilter(FoundFilter.entries[it]) }, place,
        )
    }
    Column(modifier.fillMaxWidth().background(AlbumTheme.colors.page)) {
        if (sideBySide) Row(verticalAlignment = Alignment.CenterVertically) {
            tabs(Modifier.width(270.dp).padding(start = WildlifeSpacing.Screen))
            groups(Modifier.weight(1f))
        } else {
            tabs(Modifier.padding(horizontal = WildlifeSpacing.Screen))
            groups(Modifier)
        }
        RarityStrip(
            rarities, album.count(group, filter, rarities), onAnyRarity,
            Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Micro),
        )
    }
}

@Composable
private fun OutsideHeading() = Column {
    SectionHeader(stringResource(R.string.outside_title), small = true)
    SeriesNote(stringResource(R.string.outside_text), Modifier.padding(bottom = WildlifeSpacing.Card))
}

@Composable
private fun SeriesNote(text: String, modifier: Modifier) = Text(
    text, modifier.padding(horizontal = WildlifeSpacing.Screen),
    style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
)

/** What goes under the name: how often in that order, and the day when there is room or it matters. */
@Composable
private fun AlbumEntry.line(order: AlbumOrder, columns: Int): String? = when {
    !found -> null
    card.isOutside -> stringResource(R.string.outside_title)
    order == AlbumOrder.MOST_SEEN -> pluralStringResource(R.plurals.sightings, sightings, sightings)
    order == AlbumOrder.NEWEST || columns == 2 -> foundOn?.shortText(appLocale())
    else -> null
}

@Composable
private fun NothingToShow(album: Album, group: String?, filter: FoundFilter, onFilter: (FoundFilter) -> Unit) {
    val missing = album.entries.count { !it.found && (group == null || it.card.group == group) }
    if (filter == FoundFilter.TO_FIND) {
        val listed = group != INVERTEBRATES || album.entries.any { it.card.group == group }
        WildlifeMessage(
            stringResource(if (listed) R.string.none_missing_title else R.string.none_listed_title),
            stringResource(if (listed) R.string.none_missing_text else R.string.none_listed_text),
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

/** @param squares they have one order and take the whole width, so only the rarity is left to choose. */
@Composable
private fun AlbumMenu(
    rarities: Set<EncounterRarity>, onRarities: (Set<EncounterRarity>) -> Unit, squares: Boolean,
    order: AlbumOrder, onOrder: (AlbumOrder) -> Unit, columns: Int, onColumns: (Int) -> Unit,
) = WildlifeMenu(AlbumIcons.Settings, stringResource(R.string.album_options)) { close ->
    RarityChoices(rarities, onRarities)
    if (squares) return@WildlifeMenu
    ChoiceTitle(stringResource(R.string.album_order), Modifier.padding(top = WildlifeSpacing.Small))
    listOf(
        AlbumOrder.SERIES to R.string.album_order_series,
        AlbumOrder.NEWEST to R.string.album_order_newest,
        AlbumOrder.MOST_SEEN to R.string.album_order_most_seen,
        AlbumOrder.NAME to R.string.album_order_name,
    ).forEach { (option, name) -> ChoiceRow(stringResource(name), option == order, { close(); onOrder(option) }) }
    ColumnChoices(columns) { close(); onColumns(it) }
}
