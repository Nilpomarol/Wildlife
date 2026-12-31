package com.wildlife.feasibility.ui.screens.records

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.Download
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.DoorButton
import com.wildlife.feasibility.ui.album.EarnedStamp
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.LargeCard
import com.wildlife.feasibility.ui.album.MainPageTitle
import com.wildlife.feasibility.ui.album.Notice
import com.wildlife.feasibility.ui.album.OutlinedLabel
import com.wildlife.feasibility.ui.album.ProgressBar
import com.wildlife.feasibility.ui.album.RegionCard
import com.wildlife.feasibility.ui.album.RegionLandscape
import com.wildlife.feasibility.ui.album.RegionOnMap
import com.wildlife.feasibility.ui.album.RegionsPicture
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SmallButton
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.Step
import com.wildlife.feasibility.ui.album.StepLine
import com.wildlife.feasibility.ui.album.StepList
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.screens.account.CreateAccountSheet
import com.wildlife.feasibility.ui.screens.collection.Album
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.Locating
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.problem
import com.wildlife.feasibility.ui.screens.collection.shortText
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.nearby.NearbyResults
import com.wildlife.feasibility.ui.screens.nearby.monthName
import com.wildlife.feasibility.ui.screens.profile.number
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** What the app is doing now, which is not stored. */
data class RecordsActivity(
    val syncing: Boolean = false,
    val syncFailed: Boolean = false,
    val offline: Boolean = false,
    /** Photos were shared with iNaturalist and have not come back yet. */
    val awaitingShared: Boolean = false,
    /** The first of them, while the phone still allows reading it. */
    val sharedPhoto: String? = null,
    /** How much of the first download is here. */
    val download: Download? = null,
    /** Looking for the region of the phone, before any sighting. */
    val locating: Locating = Locating.IDLE,
    val nowMs: Long = System.currentTimeMillis(),
)

/** The page that opens first: `docs/style.md` §10.1. Each block shows a few things and leads to the page that has the rest. */
@Composable
fun RecordsScreen(
    state: RecordsUiState,
    actions: RecordsActions,
    activity: RecordsActivity = RecordsActivity(),
    nearby: NearbyResults? = null,
    regions: List<RegionOnMap> = emptyList(),
    /** It begins with the map of the [regions], or else with an animal. */
    mapFirst: Boolean = true,
) = AlbumTheme {
    AlbumBackground {
        when {
            state.failed -> WildlifeMessage(
                stringResource(R.string.records_failed_title), stringResource(R.string.album_failed),
                Modifier.statusBarsPadding(), stringResource(R.string.retry), actions.onRetry,
            )
            state.records == null ->
                WildlifeLoading(stringResource(R.string.records_loading), Modifier.statusBarsPadding(), large = true)
            else -> Page(state, state.records, activity, nearby, regions, mapFirst, actions)
        }
    }
}

@Composable
private fun Page(
    state: RecordsUiState,
    records: Records,
    activity: RecordsActivity,
    nearby: NearbyResults?,
    regions: List<RegionOnMap>,
    mapFirst: Boolean,
    actions: RecordsActions,
) {
    val highlight = state.highlight
    val showMap = records.sightings.isNotEmpty() && (mapFirst || highlight == null)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = WildlifeSpacing.Section)) {
        item("top") {
            Column(Modifier.statusBarsPadding()) {
                val title = when {
                    records.sightings.isEmpty() -> beginTitle(state, activity)
                    showMap || highlight == null -> stringResource(R.string.home_regions)
                    highlight.years == null -> stringResource(R.string.home_newest)
                    else -> pluralStringResource(
                        if (highlight.sameDay) R.plurals.home_years_ago else R.plurals.home_years_ago_week,
                        highlight.years, highlight.years,
                    )
                }
                MainPageTitle(title, state.rank, state.rankProgress, actions.onProfile, state.notice(activity))
                if (showMap) {
                    RegionsPicture(
                        regions, stringResource(R.string.regions_map), actions.onRegions,
                        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Screen),
                    )
                    RegionCards(records.albums, actions)
                } else if (highlight != null) Highlighted(highlight.sighting, actions) else BeginPicture(state, activity, actions)
            }
        }
        if (activity.awaitingShared) item("on its way") { OnItsWay(activity, actions) }
        if (records.sightings.isEmpty()) {
            item("begin") { Begin(state, activity, actions) }
            item("regions") { Regions(records.albums, actions, R.string.meanwhile_albums) }
            item("meanwhile") {
                DoorButton(
                    AlbumIcons.Compass, stringResource(R.string.meanwhile_nearby), stringResource(R.string.meanwhile_nearby_text), actions.onNearby,
                    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section).fillMaxWidth(),
                )
            }
            return@LazyColumn
        }
        if (records.species.isNotEmpty()) item("species") { LatestSpecies(state, records, onTop = highlight.takeIf { !showMap }, actions) }
        if (!showMap) item("regions") { Regions(records.albums, actions) }
        records.goal?.let { goal -> item("goal") { GoalSoFar(goal, actions) } }
        // What was seen around in another month says little about today.
        if (nearby != null && nearby.month == state.today.monthValue && nearby.toFind.isNotEmpty()) {
            item("nearby") { ToFindNearby(nearby, actions) }
        }
    }
    StatusBarCover()
}

/** One animal, in the frame of a found species. */
@Composable
private fun Highlighted(sighting: Sighting, actions: RecordsActions) {
    val card = sighting.card ?: return
    Box(Modifier.padding(horizontal = WildlifeSpacing.Screen)) {
        LargeCard(
            // Together with other regions, the number in one album says nothing.
            card.copy(number = null), scientificName = null,
            Modifier.shadow(AlbumDimens.CardElevation, AlbumShapes.Large),
            line = listOfNotNull(sighting.day?.shortText(appLocale()), sighting.placeName ?: sighting.regionText?.text())
                .joinToString().ifEmpty { null },
            rarity = sighting.card?.rarity,
            onClick = { actions.onSpecies(card.taxonId, card.name, null) },
        ) {
            Box(Modifier.clip(AlbumShapes.Photo)) { PagePhoto(sighting.photoUrl, sighting.group, card.silhouette) }
        }
        EarnedStamp(card)
    }
}

/** How many there are and the last ones, without the one on top. */
@Composable
private fun LatestSpecies(state: RecordsUiState, records: Records, onTop: Highlight?, actions: RecordsActions) = Column {
    val new = records.newIn(state.today.year)
    SectionHeader(
        pluralStringResource(R.plurals.species_count, records.speciesCount, records.speciesCount),
        action = if (new == 0) stringResource(R.string.all) else pluralStringResource(R.plurals.home_new_year, new, new, state.today.year),
        onAction = actions.onAnimals,
    )
    val latest = records.justAdded.filter { it.card.taxonId != onTop?.sighting?.card?.taxonId }.take(FEW)
    Carousel(latest, { it.card.taxonId }, AlbumDimens.CarouselCard) { seen, modifier ->
        SeenSpeciesCard(seen, actions, modifier, oneLine = true)
    }
}

@Composable
private fun Regions(albums: List<Album>, actions: RecordsActions, @StringRes title: Int = R.string.home_regions) = Column {
    SectionHeader(stringResource(title), action = stringResource(R.string.all), onAction = actions.onRegions)
    RegionCards(albums, actions)
}

/** The ones with more species found go first. */
@Composable
private fun RegionCards(albums: List<Album>, actions: RecordsActions) =
    Carousel(albums.sortedByDescending(Album::found).take(FEW), Album::regionKey, AlbumDimens.CarouselWide) { album, modifier ->
        RegionCard(
            album.regionKey, album.inLandscape, stringResource(R.string.count_of, album.found, album.total),
            { actions.onRegion(album.regionKey) }, modifier, small = true,
        )
    }

/** Only how far it is. Its species are on its own page. */
@Composable
private fun GoalSoFar(goal: Goal, actions: RecordsActions) = Column {
    val done = goal.entries.size - goal.missing.size
    SectionHeader(
        stringResource(R.string.goal_title), detail = stringResource(R.string.count_of, done, goal.entries.size),
        onAction = { actions.onGoal(goal) },
    )
    GoalBar(goal)
}

@Composable
private fun ToFindNearby(nearby: NearbyResults, actions: RecordsActions) = Column {
    SectionHeader(
        stringResource(R.string.home_nearby),
        action = stringResource(R.string.home_nearby_from, nearby.radiusKm, nearby.monthName()), onAction = actions.onNearby,
    )
    Carousel(nearby.toFind.take(FEW).map { it.entry.card }, SpeciesCardModel::taxonId, AlbumDimens.CarouselSmall) { card, modifier ->
        // Without its number there is room for more of the name.
        SpeciesCard(
            card.copy(number = null), { actions.onSpecies(card.taxonId, card.name, nearby.regionKey) }, modifier, oneLine = true,
        )
    }
}

/** Old data or no connection, once there is something to see. */
@Composable
internal fun RecordsUiState.notice(activity: RecordsActivity): Notice? {
    val age = dataAge(activity.nowMs) ?: 0
    return when {
        records?.sightings.isNullOrEmpty() -> null
        age >= OLD_DATA_DAYS && activity.syncing -> Notice(AlbumIcons.Clock, stringResource(R.string.updating))
        age >= OLD_DATA_DAYS -> Notice(AlbumIcons.Clock, pluralStringResource(R.plurals.data_age, age, age), why = true)
        activity.offline -> Notice(AlbumIcons.Offline, stringResource(R.string.album_offline))
        else -> null
    }
}

/** Sharing leaves the app, so all it knows is that nothing new has come back yet. */
@Composable
private fun OnItsWay(activity: RecordsActivity, actions: RecordsActions) = Column(
    Modifier
        .padding(horizontal = WildlifeSpacing.Screen)
        .padding(top = WildlifeSpacing.Card)
        .fillMaxWidth()
        .background(AlbumTheme.colors.surface, AlbumShapes.Card)
        .padding(bottom = WildlifeSpacing.Small),
    Arrangement.spacedBy(WildlifeSpacing.Small),
) {
    Row(
        Modifier.padding(start = WildlifeSpacing.Card, top = WildlifeSpacing.Small),
        Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
    ) {
        activity.sharedPhoto?.let { UserPhoto(it, "", Modifier.size(56.dp).clip(AlbumShapes.Photo)) }
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.shared_title), style = AlbumTheme.type.series)
            Text(
                stringResource(if (activity.syncing) R.string.shared_checking else R.string.shared_text),
                style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
            )
        }
        IconCircle(AlbumIcons.Close, stringResource(R.string.shared_hide), actions.onHideShared)
    }
    StepLine(listOf(R.string.shared_step_shared, R.string.shared_step_public, R.string.shared_step_region).map { stringResource(it) }, done = 1)
    val open = stringResource(R.string.open_inaturalist)
    SmallButton(AlbumIcons.INaturalist, open, open, actions.onINaturalist, Modifier.align(Alignment.CenterHorizontally))
}

@Composable
private fun beginTitle(state: RecordsUiState, activity: RecordsActivity) = stringResource(
    when {
        state.login == null -> R.string.begin_title
        state.downloaded -> R.string.begin_empty_title
        activity.syncFailed && !activity.syncing -> R.string.begin_stopped_title
        else -> R.string.begin_downloading_title
    },
)

/** The landscape before there are sightings, grey until an account is linked. Without one it also says how the app works. */
@Composable
private fun BeginPicture(state: RecordsUiState, activity: RecordsActivity, actions: RecordsActions) = Column(
    Modifier.padding(horizontal = WildlifeSpacing.Screen).fillMaxWidth()
        .clip(AlbumShapes.Card).background(AlbumTheme.colors.surface),
) {
    val color = when {
        state.login == null -> 0f
        state.downloaded -> 1f
        else -> activity.download?.takeIf { it.total > 0 }?.let { it.done.toFloat() / it.total } ?: 0f
    }
    Box(Modifier.fillMaxWidth().height(if (state.login == null) 180.dp else 214.dp)) {
        RegionLandscape(Modifier.fillMaxSize(), color.coerceIn(0f, 1f))
        Where(activity.locating, actions.onLocate)
    }
    if (state.login == null) {
        StepList(
            listOf(
                Step(AlbumIcons.Camera, stringResource(R.string.begin_step_see), stringResource(R.string.begin_step_see_text)),
                Step(AlbumIcons.INaturalist, stringResource(R.string.begin_step_share), stringResource(R.string.begin_step_share_text)),
                Step(AlbumIcons.Globe, stringResource(R.string.begin_step_fill), stringResource(R.string.begin_step_fill_text)),
            ),
            Modifier.padding(WildlifeSpacing.Screen),
        )
    }
}

/** On the landscape: which region it is, or a button to find out. */
@Composable
private fun BoxScope.Where(locating: Locating, onLocate: () -> Unit) {
    val corner = Modifier.align(Alignment.BottomStart).padding(WildlifeSpacing.Small)
    val region = LocalAppRegion.current
    if (region != null) {
        OutlinedLabel(regionName(region), AlbumTheme.colors.ink, corner, AlbumTheme.colors.surface, large = true)
        return
    }
    val searching = locating == Locating.SEARCHING
    val text = stringResource(if (searching) R.string.pick_locating else R.string.pick_locate)
    SmallButton(AlbumIcons.Place, text, text, { if (!searching) onLocate() }, corner)
}

/** What to do under the landscape before there are sightings: `docs/style.md` §10.12. */
@Composable
private fun Begin(state: RecordsUiState, activity: RecordsActivity, actions: RecordsActions) = Column(
    Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen),
    Arrangement.spacedBy(WildlifeSpacing.Small),
) {
    val problem = activity.locating.problem
    if (problem != null) WildlifeStrip(AlbumIcons.Compass, stringResource(problem))
    // The space inside a link lines it up with the text.
    val link = Modifier.offset(x = -WildlifeSpacing.Small)
    val login = state.login
    when {
        login == null -> {
            var creating by rememberSaveable { mutableStateOf(false) }
            WildlifeButton(stringResource(R.string.begin_link), actions.onLink) { ButtonIcon(AlbumIcons.INaturalist) }
            WildlifeButton(stringResource(R.string.begin_create), { creating = true }, secondary = true) {
                Icon(AlbumIcons.Plus, null, tint = AlbumTheme.colors.ink)
            }
            if (creating) {
                CreateAccountSheet(
                    actions.onCreateAccount,
                    onHave = {
                        creating = false
                        actions.onLink()
                    },
                ) { creating = false }
            }
        }
        state.downloaded -> {
            BeginText(stringResource(R.string.begin_empty, login))
            WildlifeButton(stringResource(R.string.begin_first_photos), actions.onCapture) { ButtonIcon(AlbumIcons.Photos) }
            TextLink(stringResource(R.string.begin_other_account), actions.onData, link, AlbumIcons.Link)
        }
        activity.syncFailed && !activity.syncing -> {
            BeginText(stringResource(R.string.begin_stopped))
            WildlifeButton(stringResource(R.string.retry), actions.onSync) { ButtonIcon(AlbumIcons.Again) }
        }
        else -> Downloading(login, activity.download)
    }
}

@Composable
private fun Downloading(login: String, download: Download?) {
    if (download == null || download.total == 0) return BeginText(stringResource(R.string.begin_downloading, login))
    val (done, total) = download
    BeginText(pluralStringResource(R.plurals.begin_downloaded, total, number(done), number(total), login))
    ProgressBar((done.toFloat() / total).coerceAtMost(1f))
    Text(stringResource(R.string.begin_keep_looking), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
}

@Composable
private fun BeginText(text: String) =
    Text(text, Modifier.padding(bottom = WildlifeSpacing.Small), style = AlbumTheme.type.lead)

@Composable
private fun ButtonIcon(icon: ImageVector) = Icon(icon, null, tint = AlbumTheme.colors.onButton)

private const val OLD_DATA_DAYS = 7

/** How many cards a carousel of the home has. */
private const val FEW = 8
