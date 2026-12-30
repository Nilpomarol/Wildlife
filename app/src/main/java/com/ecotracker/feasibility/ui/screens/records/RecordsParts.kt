package com.wildlife.feasibility.ui.screens.records

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.hasExactPlace
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.AreaMap
import com.wildlife.feasibility.ui.album.MapMarks
import com.wildlife.feasibility.ui.album.CardTitle
import com.wildlife.feasibility.ui.album.Fact
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.MostlyWhole
import com.wildlife.feasibility.ui.album.NumberStrip
import com.wildlife.feasibility.ui.album.OutlinedLabel
import com.wildlife.feasibility.ui.album.PageCard
import com.wildlife.feasibility.ui.album.PageTitle
import com.wildlife.feasibility.ui.album.ProgressBar
import com.wildlife.feasibility.ui.album.SightingCard
import com.wildlife.feasibility.ui.album.Silhouette
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.SpeciesCardSize
import com.wildlife.feasibility.ui.album.StripNumber
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.partText
import com.wildlife.feasibility.ui.screens.collection.shortText
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.LocalDate

/** Where Records, its pages and the profile can lead. */
data class RecordsActions(
    val onSpecies: (taxonId: Long, name: String, regionKey: String?) -> Unit = { _, _, _ -> },
    val onSighting: (uuid: String) -> Unit = {},
    val onOuting: (id: String) -> Unit = {},
    /** The map of everything. */
    val onPlaces: () -> Unit = {},
    val onPlace: (id: String) -> Unit = {},
    val onNotOnMap: () -> Unit = {},
    val onNotInAlbum: () -> Unit = {},
    val onWaiting: () -> Unit = {},
    val onAnimals: () -> Unit = {},
    val onRegions: () -> Unit = {},
    val onNearby: () -> Unit = {},
    val onGoal: (Goal) -> Unit = {},
    /** The page to choose another one. */
    val onGoals: () -> Unit = {},
    val onChooseGoal: (Goal) -> Unit = {},
    val onProfile: () -> Unit = {},
    /** The name on the profile. Empty for the one of iNaturalist. */
    val onName: (String) -> Unit = {},
    val onAwards: () -> Unit = {},
    val onStatistics: () -> Unit = {},
    val onSeenOnce: () -> Unit = {},
    val onSettings: () -> Unit = {},
    /** The page that explains how recent the data is. */
    val onData: () -> Unit = {},
    val onRegion: (regionKey: String) -> Unit = {},
    val onCapture: () -> Unit = {},
    val onLink: () -> Unit = {},
    val onCreateAccount: () -> Unit = {},
    /** Finds the region of the phone. */
    val onLocate: () -> Unit = {},
    val onSync: () -> Unit = {},
    val onINaturalist: () -> Unit = {},
    val onHideShared: () -> Unit = {},
    val onHiddenFromMap: (uuid: String, hidden: Boolean) -> Unit = { _, _ -> },
    val onOpenObservation: (uuid: String) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** An outing as a cover. */
@Composable
internal fun OutingCover(
    outing: RecordOuting, onClick: () -> Unit, modifier: Modifier,
    title: String = outing.title(), line: String = outing.coverDate(),
) =
    SightingCard(
        outing.best.photoUrl, outing.best.group,
        title = title,
        lines = listOf(line),
        onClickLabel = stringResource(R.string.outing_open),
        onClick = onClick,
        modifier = modifier,
    )

/**
 * A species of the user, as in their albums, with the day it was first seen. Outside the home it also says
 * how many times, if there were more.
 *
 * @param year false under a heading that already says it.
 */
@Composable
internal fun SeenSpeciesCard(
    seen: SeenSpecies, actions: RecordsActions, modifier: Modifier, size: SpeciesCardSize = SpeciesCardSize.Two, oneLine: Boolean = false, year: Boolean = true,
) {
    val times = seen.sightings.size.takeIf { it > 1 && size != SpeciesCardSize.Two }
    SpeciesCard(
        // Together with other regions, the number in one album says nothing.
        seen.card.copy(
            number = null, line = seen.firstDay.cardText(year), lineEnd = times?.let { pluralStringResource(R.plurals.times_seen, it, it) },
        ),
        { actions.onSpecies(seen.card.taxonId, seen.card.name, null) }, modifier, size, oneLine,
    )
}

@Composable
private fun LocalDate?.cardText(year: Boolean): String = when {
    this == null -> stringResource(R.string.species_no_date)
    year -> shortText(appLocale())
    else -> partText("dMMM", appLocale())
}

/**
 * One sighting with its day and its place. A captive animal says so on its photo.
 *
 * @param year false under a heading that already says it.
 */
@Composable
internal fun SeenSightingCard(sighting: Sighting, actions: RecordsActions, modifier: Modifier, year: Boolean = true) = SightingCard(
    sighting.photoUrl, sighting.group,
    title = sighting.title(),
    lines = listOf(listOfNotNull(sighting.day.cardText(year), sighting.placeName ?: sighting.regionText?.text()).joinToString()),
    onClickLabel = stringResource(R.string.species_open_sighting),
    onClick = { actions.onSighting(sighting.uuid) },
    modifier = modifier,
    titleStyle = AlbumTheme.type.cardName.styled(sighting),
    silhouette = sighting.card?.silhouette,
    label = stringResource(R.string.sighting_captive).takeIf { sighting.observation.captive },
    compact = true,
)

/** Keeps the clock legible while a page scrolls under it. */
@Composable
internal fun StatusBarCover() = Spacer(
    Modifier
        .fillMaxWidth()
        .windowInsetsTopHeight(WindowInsets.statusBars)
        .background(AlbumTheme.colors.page.copy(alpha = 0.86f)),
)

/** The look and the bar shared by the pages without a picture on top. */
@Composable
internal fun RecordsPage(
    title: String,
    state: RecordsUiState,
    actions: RecordsActions,
    content: @Composable (Records) -> Unit,
) = PlainPage(title, actions.onBack) {
    if (state.records != null) content(state.records)
    else if (state.loading) WildlifeLoading(stringResource(R.string.records_loading))
}

/** The same page when it does not need the sightings. */
@Composable
internal fun PlainPage(
    title: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) = AlbumTheme {
    AlbumBackground {
        Column(Modifier.statusBarsPadding()) {
            PageTitle(title, before = { IconCircle(AlbumIcons.Back, stringResource(R.string.back), onBack) })
            content()
        }
    }
}

/** The photo on top of a page. In landscape it leaves room for the name. */
@Composable
internal fun PagePhoto(url: String?, group: String, silhouette: Silhouette? = null) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    UserPhoto(
        url, group,
        Modifier.fillMaxWidth().then(if (landscape) Modifier.height(240.dp) else Modifier.aspectRatio(AlbumDimens.PHOTO_RATIO)),
        large = true, silhouette = silhouette,
    )
}

/** A small photo at the start of a row. */
@Composable
internal fun Thumbnail(sighting: Sighting, size: Dp) = UserPhoto(
    sighting.photoUrl, sighting.group,
    Modifier.size(size).clip(AlbumShapes.Card),
)

/** The top of an outing or a place: its best photo, its name, when it was and its numbers. The photo opens its sighting, and the name [place], when it is of only one. */
@Composable
internal fun CoverCard(
    best: Sighting, title: String, date: String?, numbers: List<StripNumber>, actions: RecordsActions, place: RecordPlace? = null,
) = PageCard(
    best.observation.photoRatio.takeIf { best.photoUrl != null },
    photo = {
        UserPhoto(
            best.photoUrl, best.group,
            Modifier.fillMaxSize().clickable(onClickLabel = stringResource(R.string.species_open_sighting), role = Role.Button) {
                actions.onSighting(best.uuid)
            },
            large = true, description = best.title(), contentScale = MostlyWhole, silhouette = best.card?.silhouette,
        )
    },
) {
    CardTitle(title, stringResource(R.string.place_open), place?.let { { actions.onPlace(it.id) } })
    Box(Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Small)) {
        date?.let { Fact(AlbumIcons.Calendar, it) }
    }
    NumberStrip(numbers.filter { it.number > 0 })
}

/** Where some sightings were. Nothing when none is on the map. */
@Composable
internal fun SightingsMap(sightings: List<Sighting>, records: Records) {
    val areas = remember(sightings, records) { records.areas(sightings) }
    if (areas.isEmpty()) return
    AreaMap(
        MapMarks(own = areas), pluralStringResource(R.plurals.outing_map_description, areas.size, areas.size),
        stringResource(if (sightings.all { it.observation.hasExactPlace }) R.string.region_map_note else R.string.species_map_approximate),
    )
}

/** One sighting in a list. A captive animal says so in an outlined label. */
@Composable
internal fun SightingRow(
    sighting: Sighting, line: String, onSighting: (String) -> Unit, action: (@Composable () -> Unit)? = null,
) = Row(
    Modifier.fillMaxWidth().padding(end = if (action == null) 0.dp else WildlifeSpacing.Small),
    verticalAlignment = Alignment.CenterVertically,
) {
    SightingRow(
        sighting.photoUrl, sighting.group, sighting.title(), line, { onSighting(sighting.uuid) }, Modifier.weight(1f),
        AlbumTheme.type.cardNameTwo.styled(sighting), sighting.observation.captive,
    )
    action?.invoke()
}

@Composable
internal fun SightingRow(
    photoUrl: String?, group: String, title: String, line: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    titleStyle: TextStyle = AlbumTheme.type.cardNameTwo, captive: Boolean = false,
) = Row(
    modifier
        .fillMaxWidth()
        .clickable(onClickLabel = stringResource(R.string.species_open_sighting), role = Role.Button, onClick = onClick)
        .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
    verticalAlignment = Alignment.CenterVertically,
) {
    UserPhoto(photoUrl, group, Modifier.size(64.dp).clip(AlbumShapes.Card))
    Column {
        Text(title, style = titleStyle)
        if (captive) {
            OutlinedLabel(
                stringResource(R.string.sighting_captive), AlbumTheme.colors.inkSoft,
                Modifier.padding(vertical = WildlifeSpacing.Micro),
            )
        }
        if (line.isNotEmpty()) Text(line, style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
    }
}

/** Scientific names are in italics. */
internal fun TextStyle.styled(sighting: Sighting): TextStyle =
    if (sighting.nameIsScientific && sighting.name != null) copy(fontStyle = FontStyle.Italic) else this

/** Very long or very high photos are cut, so that a row does not depend on one of them. */
internal val Sighting.ratio: Float get() = (observation.photoRatio ?: 1.33f).coerceIn(0.7f, 1.9f)

/**
 * How far the goal is, and which one it is.
 *
 * @param count true when nothing next to it says the numbers.
 */
@Composable
internal fun GoalBar(goal: Goal, modifier: Modifier = Modifier, count: Boolean = false) = Column(
    modifier.padding(horizontal = WildlifeSpacing.Screen), Arrangement.spacedBy(WildlifeSpacing.Small),
) {
    val done = goal.entries.size - goal.missing.size
    ProgressBar(done.toFloat() / goal.entries.size)
    Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
        Text(
            listOf(goal.series?.text() ?: stringResource(R.string.essentials), regionName(goal.regionKey)).joinToString(),
            Modifier.weight(1f), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
        )
        if (count) Text(stringResource(R.string.count_of, done, goal.entries.size), style = AlbumTheme.type.label)
    }
}
