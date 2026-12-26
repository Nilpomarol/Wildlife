package com.wildlife.feasibility.ui.screens.records

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.Download
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.EMBLEM
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.ProgressBar
import com.wildlife.feasibility.ui.album.RankButton
import com.wildlife.feasibility.ui.album.RegionPoster
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.VERY_LARGE_TEXT
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.dashedEdge
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.album.speciesGrid
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.profile.number
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.RegionTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.text.NumberFormat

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
    val nowMs: Long = System.currentTimeMillis(),
)

/** The page that opens first: `docs/style.md` §10.1. */
@Composable
fun RecordsScreen(
    state: RecordsUiState,
    actions: RecordsActions,
    activity: RecordsActivity = RecordsActivity(),
) {
    val pager = rememberPagerState { state.memories.size }
    val region = state.memories.getOrNull(pager.currentPage)?.main?.regionKey
    AlbumTheme(region) {
        AlbumBackground {
            when {
                state.failed -> WildlifeMessage(
                    stringResource(R.string.records_failed_title), stringResource(R.string.album_failed),
                    Modifier.statusBarsPadding(), stringResource(R.string.retry), actions.onRetry,
                )
                state.records == null ->
                    WildlifeLoading(stringResource(R.string.records_loading), Modifier.statusBarsPadding())
                else -> Page(state, state.records, activity, pager, actions)
            }
        }
    }
}

@Composable
private fun Page(
    state: RecordsUiState,
    records: Records,
    activity: RecordsActivity,
    pager: PagerState,
    actions: RecordsActions,
) {
    val list = rememberLazyListState()
    val columns = rememberSpeciesColumns(3)
    val scrolled by remember { derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0 } }
    val onSpecies = { species: SpeciesCardModel, regionKey: String? ->
        actions.onSpecies(species.taxonId, species.name, regionKey)
    }
    LazyColumn(Modifier.fillMaxSize(), list, contentPadding = PaddingValues(bottom = WildlifeSpacing.Section)) {
        // The panel is not an item of its own: the list would keep it out of view when it appears.
        item("top") {
            if (activity.awaitingShared) {
                OnItsWay(
                    activity, actions,
                    Modifier.statusBarsPadding().padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Card),
                )
            }
            Box(if (activity.awaitingShared) Modifier.consumeWindowInsets(WindowInsets.statusBars) else Modifier) {
                if (records.sightings.isEmpty()) Begin(state, activity, actions)
                else if (state.memories.isEmpty()) PosterBand(null, 0)
                else Memories(state.memories, records, pager, actions)
                RankButton(state.rank, state.rankProgress, actions.onProfile, Modifier.align(Alignment.TopEnd).statusBarsPadding())
            }
        }
        item("news") { News(state, activity, actions) }
        if (records.sightings.isEmpty()) {
            item("meanwhile") { Meanwhile(actions) }
            return@LazyColumn
        }
        item("counts") { Counts(records, actions) }
        // Without trips, the user's own outings take their place.
        if (records.trips.isNotEmpty()) covers("trips", R.string.trips, records.trips, tall = true, actions)
        else covers("outings", R.string.your_outings, records.outings, tall = true, actions)
        if (records.justAdded.isNotEmpty()) {
            item("just-added") {
                SectionHeader(
                    stringResource(R.string.just_added), action = stringResource(R.string.collection),
                    onAction = actions.onCollection,
                )
            }
            speciesGrid("just-added", records.justAdded, columns) { onSpecies(it, null) }
        }
        records.goal?.let { goal ->
            item("goal") { GoalHeader(goal, actions) }
            speciesGrid("goal", goal.missing.take(3).map { it.card }, columns) { onSpecies(it, goal.regionKey) }
        }
        if (records.trips.isNotEmpty()) {
            covers("close", R.string.close_to_home, records.closeToHome, tall = false, actions)
        }
    }
    if (scrolled) StatusBarCover()
}

private fun LazyListScope.covers(
    key: String,
    title: Int,
    outings: List<RecordOuting>,
    tall: Boolean,
    actions: RecordsActions,
) {
    if (outings.isEmpty()) return
    item(key) {
        SectionHeader(stringResource(title), action = stringResource(R.string.all), onAction = actions.onTimeline)
        LazyRow(
            contentPadding = PaddingValues(horizontal = WildlifeSpacing.Screen),
            horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridTwoColumnGap),
        ) {
            items(outings, key = RecordOuting::id) { OutingCover(it, { actions.onOuting(it.id) }, tall = tall) }
        }
    }
}

/** The landscape behind the photo. A region without an album has none, only a plain strip. */
@Composable
private fun PosterBand(regionKey: String?, layers: Int, height: Int = 214) {
    val band = Modifier.fillMaxWidth().height(height.dp)
    if (regionKey == null) Spacer(band.background(AlbumTheme.colors.slot))
    else Box(band) { RegionPoster(regionKey, layers, decorative = true) }
}

@Composable
private fun Memories(memories: List<Memory>, records: Records, pager: PagerState, actions: RecordsActions) = Column {
    HorizontalPager(
        pager,
        // All the pages count for the height, so that nothing below moves.
        beyondViewportPageCount = memories.size,
        verticalAlignment = Alignment.Top,
    ) { page ->
        val memory = memories[page]
        RegionTheme(memory.main.regionKey) {
            Box(Modifier.fillMaxWidth().background(AlbumTheme.colors.page)) {
                PosterBand(memory.main.regionKey, posterLayers(records.foundIn[memory.main.regionKey] ?: 0))
                MemoryPage(memory, Modifier.statusBarsPadding().padding(top = EMBLEM + WildlifeSpacing.Screen)) {
                    actions.onOuting(memory.outing.id)
                }
            }
        }
    }
    PageDots(
        memories.size, pager.currentPage,
        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen),
    )
}

@Composable
private fun MemoryPage(memory: Memory, modifier: Modifier, onClick: () -> Unit) {
    val outer = modifier
        .fillMaxWidth()
        .clickable(onClickLabel = stringResource(R.string.outing_open), role = Role.Button, onClick = onClick)
        .padding(horizontal = WildlifeSpacing.Screen)
    val words: @Composable (Modifier) -> Unit = { own ->
        Column(own, verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
            Text(memory.title(), Modifier.semantics { heading() }, style = AlbumTheme.type.memoryTitle)
            memory.line()?.let { Text(it, style = AlbumTheme.type.lead, color = AlbumTheme.colors.inkSoft) }
        }
    }
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        Row(outer, Arrangement.spacedBy(WildlifeSpacing.Section)) {
            Collage(memory, Modifier.weight(1f))
            // Under the poster, where the text can be read.
            words(Modifier.weight(1f).padding(top = 156.dp))
        }
    } else {
        Column(outer) {
            Collage(memory, Modifier.fillMaxWidth())
            words(Modifier.padding(top = WildlifeSpacing.Screen))
        }
    }
}

/** A large photo with two small ones over its corner. */
@Composable
private fun Collage(memory: Memory, modifier: Modifier) {
    val phone = LocalConfiguration.current
    // The small photos would cover a long name.
    val small = if (LocalDensity.current.fontScale >= LARGE_TEXT) emptyList() else memory.others
    val low = phone.orientation == Configuration.ORIENTATION_LANDSCAPE || phone.smallestScreenWidthDp < 400
    Box(modifier) {
        Column(
            Modifier
                .padding(bottom = if (small.isEmpty()) WildlifeSpacing.Micro else 32.dp)
                .fillMaxWidth()
                .shadow(AlbumDimens.CardElevation, AlbumShapes.CardTwo)
                .background(AlbumTheme.colors.card, AlbumShapes.CardTwo)
                .padding(7.dp),
        ) {
            UserPhoto(
                memory.main.photoUrl, memory.main.group,
                Modifier.fillMaxWidth().height(if (low) 216.dp else 286.dp).clip(AlbumShapes.CardTwoPhoto),
                large = true,
            )
            PhotoName(
                memory.main,
                Modifier.padding(start = 3.dp, top = WildlifeSpacing.Small, end = (SMALL_PHOTO + 6.dp) * small.size)
                    .heightIn(min = 32.dp),
            )
        }
        Row(
            Modifier.align(Alignment.BottomEnd).padding(end = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
        ) {
            small.forEach {
                UserPhoto(
                    it.photoUrl, it.group,
                    Modifier
                        .size(SMALL_PHOTO)
                        .shadow(AlbumDimens.CardElevation, AlbumShapes.Card)
                        .background(AlbumTheme.colors.card, AlbumShapes.Card)
                        .padding(5.dp)
                        .clip(AlbumShapes.CardPhoto),
                )
            }
        }
    }
}

@Composable
private fun PhotoName(sighting: Sighting, modifier: Modifier) {
    val colors = AlbumTheme.colors
    Text(
        buildAnnotatedString {
            sighting.card?.number?.let { withStyle(SpanStyle(color = colors.cardNumber)) { append("$it ") } }
            val style = if (sighting.nameIsScientific && sighting.name != null) FontStyle.Italic else FontStyle.Normal
            withStyle(SpanStyle(fontStyle = style)) { append(sighting.title()) }
        },
        modifier,
        style = AlbumTheme.type.cardNameTwo,
        color = colors.onCard,
    )
}

/** What the user may need to know before the rest: old data or no connection. */
@Composable
private fun News(state: RecordsUiState, activity: RecordsActivity, actions: RecordsActions) {
    val age = state.dataAge(activity.nowMs) ?: 0
    val room = Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen)
    Column {
        if (state.records?.sightings.isNullOrEmpty()) return@Column
        if (age >= OLD_DATA_DAYS && activity.syncing) {
            WildlifeStrip(AlbumIcons.Clock, stringResource(R.string.updating), room)
        } else if (age >= OLD_DATA_DAYS) {
            WildlifeStrip(
                AlbumIcons.Clock, pluralStringResource(R.plurals.data_age, age, age), room,
                stringResource(R.string.data_why), actions.onData,
            )
        } else if (activity.offline) {
            WildlifeStrip(AlbumIcons.Offline, stringResource(R.string.album_offline), room)
        }
    }
}

/** Sharing leaves the app, so all it knows is that nothing new has come back yet. */
@Composable
private fun OnItsWay(activity: RecordsActivity, actions: RecordsActions, modifier: Modifier) = Row(
    modifier
        .fillMaxWidth()
        .background(AlbumTheme.colors.surface, AlbumShapes.Panel)
        .padding(start = WildlifeSpacing.Card),
    Arrangement.spacedBy(WildlifeSpacing.Card),
) {
    activity.sharedPhoto?.let {
        UserPhoto(it, "", Modifier.padding(top = WildlifeSpacing.Card).size(SHARED_PHOTO).clip(AlbumShapes.PagePhoto))
    }
    Column(Modifier.weight(1f).padding(top = WildlifeSpacing.Card)) {
        Text(
            stringResource(R.string.shared_title), Modifier.semantics { heading() },
            style = AlbumTheme.type.cardNameTwo,
        )
        Text(
            stringResource(if (activity.syncing) R.string.shared_checking else R.string.shared_text),
            Modifier.padding(top = WildlifeSpacing.Micro),
            style = AlbumTheme.type.body,
            color = AlbumTheme.colors.inkSoft,
        )
        // The space inside the link lines it up with the text.
        TextLink(
            stringResource(R.string.open_inaturalist), actions.onINaturalist,
            Modifier.offset(x = -WildlifeSpacing.Small),
        )
    }
    IconCircle(AlbumIcons.Close, stringResource(R.string.shared_hide), actions.onHideShared)
}

@Composable
private fun Counts(records: Records, actions: RecordsActions) {
    val counts = listOf(
        Count(AlbumIcons.Photos, records.photoCount, R.plurals.photos_label, actions.onPhotos),
        Count(AlbumIcons.Map, records.places.size, R.plurals.places_label, actions.onPlaces),
        Count(AlbumIcons.Timeline, records.outings.size, R.plurals.outings_label, actions.onTimeline),
    )
    val room = Modifier
        .padding(horizontal = WildlifeSpacing.Screen)
        .padding(top = WildlifeSpacing.Screen)
        .fillMaxWidth()
    if (LocalDensity.current.fontScale >= VERY_LARGE_TEXT) {
        Column(room, Arrangement.spacedBy(AlbumDimens.GridColumnGap)) { counts.forEach { CountButton(it, Modifier.fillMaxWidth()) } }
    } else {
        Row(room.height(IntrinsicSize.Min), Arrangement.spacedBy(AlbumDimens.GridColumnGap)) {
            counts.forEach { CountButton(it, Modifier.weight(1f).fillMaxHeight()) }
        }
    }
}

private class Count(val icon: ImageVector, val number: Int, val label: Int, val onClick: () -> Unit)

@Composable
private fun CountButton(count: Count, modifier: Modifier) = Row(
    modifier
        .clip(AlbumShapes.Panel)
        .background(AlbumTheme.colors.surface)
        .clickable(role = Role.Button, onClick = count.onClick)
        .heightIn(min = AlbumDimens.ButtonHeight)
        .padding(horizontal = WildlifeSpacing.Card, vertical = WildlifeSpacing.Small),
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
    verticalAlignment = Alignment.CenterVertically,
) {
    if (LocalConfiguration.current.screenWidthDp >= 400) Icon(count.icon, null, Modifier.size(22.dp))
    Column {
        Text(NumberFormat.getIntegerInstance(appLocale()).format(count.number), style = AlbumTheme.type.cardNameTwo)
        Text(pluralStringResource(count.label, count.number), style = AlbumTheme.type.small)
    }
}

@Composable
internal fun GoalHeader(goal: Goal, actions: RecordsActions) {
    SectionHeader(
        stringResource(R.string.goal_title), action = stringResource(R.string.goal_change), onAction = actions.onGoals,
    )
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { actions.onGoal(goal) }
            .heightIn(min = AlbumDimens.Target)
            .padding(horizontal = WildlifeSpacing.Screen),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            pluralStringResource(
                R.plurals.goal_line, goal.missing.size, goal.missing.size, goal.entries.size,
                goal.series?.text() ?: stringResource(R.string.essentials),
            ),
            Modifier.weight(1f, fill = false), style = AlbumTheme.type.body,
        )
        Icon(AlbumIcons.Next, null, Modifier.size(20.dp))
    }
}

/** The usual page, all still to come: `docs/style.md` §10.12. */
@Composable
private fun Begin(state: RecordsUiState, activity: RecordsActivity, actions: RecordsActions) = Box {
    PosterBand(AlbumRegions.MEDITERRANEAN, 0)
    Column(
        Modifier
            .statusBarsPadding()
            .padding(top = EMBLEM + WildlifeSpacing.Screen)
            .padding(horizontal = WildlifeSpacing.Screen),
        verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
    ) {
        val empty = Modifier
            .background(AlbumTheme.colors.page, AlbumShapes.CardTwo)
            .dashedEdge(AlbumTheme.colors.ink, AlbumShapes.CardTwo)
        Box(Modifier.padding(bottom = WildlifeSpacing.Small)) {
            Spacer(Modifier.padding(bottom = 32.dp).fillMaxWidth().aspectRatio(1.9f).then(empty))
            Row(
                Modifier.align(Alignment.BottomEnd).padding(end = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
            ) { repeat(2) { Spacer(Modifier.size(SMALL_PHOTO).then(empty)) } }
        }
        // The space inside a link lines it up with the text.
        val link = Modifier.offset(x = -WildlifeSpacing.Small)
        val login = state.login
        when {
            login == null -> {
                BeginText(stringResource(R.string.begin_title), stringResource(R.string.begin_text))
                WildlifeButton(stringResource(R.string.begin_link), actions.onLink)
                TextLink(stringResource(R.string.begin_create), actions.onCreateAccount, link)
            }
            state.downloaded -> {
                BeginText(stringResource(R.string.begin_empty_title), stringResource(R.string.begin_empty, login))
                WildlifeButton(stringResource(R.string.begin_first_photos), actions.onCapture)
                TextLink(stringResource(R.string.begin_other_account), actions.onAccount, link)
            }
            activity.syncFailed && !activity.syncing -> {
                BeginText(stringResource(R.string.begin_stopped_title), stringResource(R.string.begin_stopped))
                WildlifeButton(stringResource(R.string.retry), actions.onSync)
            }
            else -> Downloading(login, activity.download)
        }
    }
}

@Composable
private fun Downloading(login: String, download: Download?) {
    val title = stringResource(R.string.begin_downloading_title)
    if (download == null || download.total == 0) {
        BeginText(title, stringResource(R.string.begin_downloading, login))
        return
    }
    val (done, total) = download
    BeginText(title, pluralStringResource(R.plurals.begin_downloaded, total, number(done), number(total), login))
    ProgressBar((done.toFloat() / total).coerceAtMost(1f))
    Text(stringResource(R.string.begin_keep_looking), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
}

@Composable
private fun BeginText(title: String, text: String) {
    Text(title, Modifier.semantics { heading() }, style = AlbumTheme.type.memoryTitle)
    Text(text, Modifier.padding(bottom = WildlifeSpacing.Small), style = AlbumTheme.type.lead)
}

@Composable
private fun Meanwhile(actions: RecordsActions) {
    SectionHeader(stringResource(R.string.meanwhile))
    for ((title, text, onClick) in listOf(
        Triple(R.string.meanwhile_albums, R.string.meanwhile_albums_text, actions.onCollection),
        Triple(R.string.meanwhile_nearby, R.string.meanwhile_nearby_text, actions.onNearby),
    )) {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Card),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(title), style = AlbumTheme.type.cardNameTwo)
                Text(stringResource(text), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
            }
            Icon(AlbumIcons.Next, null, Modifier.size(19.dp))
        }
        HorizontalDivider(Modifier.padding(horizontal = WildlifeSpacing.Screen), color = AlbumTheme.colors.line)
    }
}

private const val OLD_DATA_DAYS = 7
private val SMALL_PHOTO = 88.dp
private val SHARED_PHOTO = 64.dp
