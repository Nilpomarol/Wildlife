package com.wildlife.feasibility.ui.screens.records

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.ChoiceRow
import com.wildlife.feasibility.ui.album.ChoiceTitle
import com.wildlife.feasibility.ui.album.ColumnChoices
import com.wildlife.feasibility.ui.album.FilterOption
import com.wildlife.feasibility.ui.album.FilterRow
import com.wildlife.feasibility.ui.album.RarityChoices
import com.wildlife.feasibility.ui.album.RarityStrip
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.MainPageTitle
import com.wildlife.feasibility.ui.album.SearchField
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SegmentedTabs
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.WideCardRow
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMenu
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.AlbumEntry
import com.wildlife.feasibility.ui.screens.collection.GROUPS
import com.wildlife.feasibility.ui.screens.collection.isOf
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The three ways to look at what the user has seen. */
enum class AnimalsView(@StringRes val title: Int) {
    SPECIES(R.string.animals_species),
    SIGHTINGS(R.string.animals_sightings),
    MAP(R.string.animals_map),
}

/** Everything the user has seen, in any region, as species, as sightings or on a map: `docs/style.md` §10.1b. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AnimalsScreen(
    state: RecordsUiState,
    actions: RecordsActions,
    view: AnimalsView = AnimalsView.SPECIES,
    onView: (AnimalsView) -> Unit = {},
    chosenColumns: Int = 3,
    onColumns: (Int) -> Unit = {},
    activity: RecordsActivity = RecordsActivity(),
) = AlbumTheme {
    var chosenGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var grouping by rememberSaveable { mutableStateOf(AnimalGrouping.YEAR) }
    var rarities by rememberSaveable { mutableStateOf(arrayListOf<EncounterRarity>()) }
    // Null while the filter is in its place.
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    BackHandler(query != null && view != AnimalsView.MAP) { query = null }
    // Each view keeps its place.
    val lists = AnimalsView.entries.map { rememberLazyListState() }
    val columns = rememberSpeciesColumns(chosenColumns)
    val controlsStay = LocalDensity.current.fontScale < LARGE_TEXT

    val records = state.records
    val cards = remember(records, view) { records?.animalCards(view).orEmpty() }
    // The filters cannot be seen while searching, so they do not count. Only a species has a rarity.
    val levels = if (view == AnimalsView.SPECIES && query == null) rarities.toSet() else emptySet()
    val ofLevel = remember(cards, levels) { cards.filter { it.species == null || it.species.card.isOf(levels) } }
    val groups = remember(cards, ofLevel) {
        (GROUPS + (OTHER_GROUP to R.string.animals_other)).mapNotNull { (key, name) ->
            if (cards.none { it.sighting.filterGroup == key }) null
            else Triple(key, name, ofLevel.count { it.sighting.filterGroup == key })
        }
    }
    val group = chosenGroup.takeIf { chosen -> groups.any { it.first == chosen } }
    val parts = remember(cards, ofLevel, group, grouping, query) {
        val shown = query.let { text ->
            if (text == null) ofLevel.filter { group == null || it.sighting.filterGroup == group }
            else if (text.isBlank()) cards else records?.named(cards, text).orEmpty()
        }
        records?.animalParts(shown, grouping).orEmpty()
    }
    val tabs = @Composable { modifier: Modifier ->
        SegmentedTabs(AnimalsView.entries.map { stringResource(it.title) }, view.ordinal, { onView(AnimalsView.entries[it]) }, modifier)
    }
    if (view == AnimalsView.MAP && !records?.onMap.isNullOrEmpty()) {
        AlbumBackground { AnimalsMap(records!!, actions, tabs) }
        return@AlbumTheme
    }
    // Over the keyboard.
    val end = WildlifeSpacing.Section + WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    AlbumBackground {
        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding(), lists[view.ordinal],
            contentPadding = PaddingValues(bottom = end),
        ) {
            item("title") {
                MainPageTitle(animalsTitle(records, view), state.rank, state.rankProgress, actions.onProfile, state.notice(activity))
            }
            if (records == null || records.sightings.isEmpty()) {
                item("state") { NoAnimals(state, actions, columns.count) }
                return@LazyColumn
            }
            val controls = @Composable {
                Column(
                    Modifier.fillMaxWidth().background(AlbumTheme.colors.page)
                        .padding(bottom = if (view == AnimalsView.MAP) WildlifeSpacing.Small else 0.dp),
                ) {
                    tabs(Modifier.padding(horizontal = WildlifeSpacing.Screen))
                    if (cards.isNotEmpty()) Row(
                        Modifier.padding(horizontal = WildlifeSpacing.Micro), verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val text = query
                        if (text != null) SearchField(
                            text, { query = it }, stringResource(R.string.animals_search),
                            Modifier.weight(1f).padding(start = WildlifeSpacing.Card), onClose = { query = null },
                        ) else IconCircle(AlbumIcons.Search, stringResource(R.string.animals_search), { query = "" })
                        if (text == null) FilterRow(
                            listOf(FilterOption(stringResource(R.string.all), count = ofLevel.size)) +
                                groups.map { (key, name, count) -> FilterOption(stringResource(name), key, count) },
                            selected = groups.indexOfFirst { it.first == group } + 1,
                            onSelect = { chosenGroup = groups.getOrNull(it - 1)?.first },
                            modifier = Modifier.weight(1f),
                            start = WildlifeSpacing.Small,
                        )
                        AnimalsMenu(
                            rarities.toSet().takeIf { view == AnimalsView.SPECIES }, { rarities = ArrayList(it) },
                            grouping, { grouping = it }, chosenColumns, onColumns,
                        )
                    }
                    RarityStrip(
                        levels, ofLevel.count { group == null || it.sighting.filterGroup == group }, { rarities = arrayListOf() },
                        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Micro),
                    )
                }
            }
            if (controlsStay) stickyHeader("controls") { controls() } else item("controls") { controls() }
            if (view == AnimalsView.MAP) {
                nothingOnMap(records, actions)
                return@LazyColumn
            }
            if (cards.isEmpty()) item("none") { NoAnimals(state, actions, columns.count) }
            else if (parts.isEmpty() && query == null) item("none-of-level") {
                WildlifeMessage(
                    stringResource(R.string.rarity_none_title), stringResource(R.string.rarity_none_text),
                    action = stringResource(R.string.rarity_clear), onAction = { rarities = arrayListOf() },
                )
            } else if (parts.isEmpty()) item("not-found") {
                Text(
                    stringResource(R.string.animals_not_found, query.orEmpty().trim()),
                    Modifier.padding(WildlifeSpacing.Screen), style = AlbumTheme.type.lead,
                )
            }
            parts.forEachIndexed { i, (part, own) ->
                item("part-${own.first().sighting.uuid}") { PartHeader(part, own.size, view, actions, first = i == 0) }
                items(own.chunked(columns.count), key = { it.first().sighting.uuid }, contentType = { "cards" }) { row ->
                    WideCardRow(row, columns.count, compact = true) { card, modifier ->
                        val year = part == AnimalPart.Outing(null)
                        if (card.species != null) SeenSpeciesCard(card.species, actions, modifier, columns.size, year = year)
                        else SeenSightingCard(card.sighting, actions, modifier, year)
                    }
                }
            }
        }
    }
}

/** @param rarities null where there is nothing to filter by them. */
@Composable
private fun AnimalsMenu(
    rarities: Set<EncounterRarity>?, onRarities: (Set<EncounterRarity>) -> Unit,
    grouping: AnimalGrouping, onGrouping: (AnimalGrouping) -> Unit, columns: Int, onColumns: (Int) -> Unit,
) =
    WildlifeMenu(AlbumIcons.Settings, stringResource(if (rarities == null) R.string.animals_options else R.string.animals_options_rarity)) { close ->
        if (rarities != null) RarityChoices(rarities, onRarities)
        ChoiceTitle(stringResource(R.string.animals_group), Modifier.padding(top = WildlifeSpacing.Small))
        listOf(
            Triple(AnimalGrouping.YEAR, R.string.animals_by_year, AlbumIcons.Calendar),
            Triple(AnimalGrouping.OUTING, R.string.animals_by_outing, AlbumIcons.Route),
        ).forEach { (option, name, icon) ->
            ChoiceRow(stringResource(name), option == grouping, { close(); onGrouping(option) }) { Icon(icon, null) }
        }
        ColumnChoices(columns) { close(); onColumns(it) }
    }

/** How many there are of what the page shows, or the name of the page when there is nothing. */
@Composable
private fun animalsTitle(records: Records?, view: AnimalsView): String {
    val (count, text) = when (view) {
        AnimalsView.SPECIES -> records?.speciesCount to R.plurals.species_count
        AnimalsView.SIGHTINGS -> records?.sightings?.size to R.plurals.sightings
        AnimalsView.MAP -> records?.places?.size to R.plurals.places_count
    }
    return if (count == null || count == 0) stringResource(R.string.tab_animals) else pluralStringResource(text, count, count)
}

/** A year, or an outing, which opens its page. */
@Composable
private fun PartHeader(part: AnimalPart, count: Int, view: AnimalsView, actions: RecordsActions, first: Boolean) {
    val species = view == AnimalsView.SPECIES
    when (part) {
        is AnimalPart.Year -> SectionHeader(
            part.year?.toString() ?: stringResource(R.string.species_no_date),
            detail = when {
                !species -> pluralStringResource(R.plurals.sightings, count, count)
                part.year == null -> ""
                else -> pluralStringResource(R.plurals.new_species, count, count)
            },
            first = first,
        )
        is AnimalPart.Outing ->
            if (part.outing == null) SectionHeader(stringResource(R.string.animals_no_outing), first = first)
            else SectionHeader(
                part.outing.title(), detail = part.outing.dates(), first = first, actionLabel = stringResource(R.string.outing_open),
            ) { actions.onOuting(part.outing.id) }
    }
}

/** The page before the first sighting. The home says how to begin. */
@Composable
private fun NoAnimals(state: RecordsUiState, actions: RecordsActions, columns: Int) = when {
    state.failed -> WildlifeMessage(
        stringResource(R.string.records_failed_title), stringResource(R.string.album_failed),
        action = stringResource(R.string.retry), onAction = actions.onRetry,
    )
    state.records == null -> WildlifeLoading(stringResource(R.string.records_loading), columns = columns)
    else -> Column(Modifier.padding(bottom = WildlifeSpacing.Section)) {
        WildlifeMessage(
            stringResource(R.string.animals_none_title), stringResource(R.string.animals_none),
            action = stringResource(R.string.begin_link).takeIf { state.login == null }, onAction = actions.onLink,
            actionIcon = AlbumIcons.INaturalist,
        )
        val here = LocalAppRegion.current ?: AlbumRegions.MEDITERRANEAN
        val album = state.records.albums.firstOrNull { it.regionKey == here }
        if (album != null) {
            SectionHeader(stringResource(R.string.animals_to_find), action = regionName(here), onAction = { actions.onRegion(here) })
            Carousel(album.icons, AlbumEntry::taxonId, AlbumDimens.CarouselSmall) { entry, modifier ->
                SpeciesCard(entry.card, { actions.onSpecies(entry.taxonId, entry.card.name, here) }, modifier, oneLine = true)
            }
        }
    }
}
