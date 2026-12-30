package com.wildlife.feasibility.ui.screens.records

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.hasExactPlace
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.AreaMap
import com.wildlife.feasibility.ui.album.MapMarks
import com.wildlife.feasibility.ui.album.CardTitle
import com.wildlife.feasibility.ui.album.Fact
import com.wildlife.feasibility.ui.album.IconPanel
import com.wildlife.feasibility.ui.album.MostlyWhole
import com.wildlife.feasibility.ui.album.OutlinedLabel
import com.wildlife.feasibility.ui.album.PageCard
import com.wildlife.feasibility.ui.album.PageDots
import com.wildlife.feasibility.ui.album.PhotoViewer
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesSilhouette
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.BackOverPicture
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.longText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.species.OwnSightings
import com.wildlife.feasibility.ui.screens.species.SpeciesSighting
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.INaturalistGreen
import com.wildlife.feasibility.ui.theme.StateColors
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** One sighting: `docs/style.md` §10.3. */
@Composable
fun SightingScreen(uuid: String, state: RecordsUiState, actions: RecordsActions) {
    val sighting = state.records?.sighting(uuid)
    AlbumTheme(sighting?.regionKey) {
        AlbumBackground {
            if (sighting != null) Page(sighting, state.records, actions)
            else if (!state.loading) Gone(stringResource(R.string.sighting_gone_title))
            StatusBarCover()
            BackOverPicture(actions.onBack)
        }
    }
}

/** A page whose sighting changed on iNaturalist while it was open. */
@Composable
internal fun Gone(title: String) = WildlifeMessage(
    title, stringResource(R.string.gone_text), Modifier.statusBarsPadding().padding(top = AlbumDimens.Target),
)

@Composable
private fun Page(sighting: Sighting, records: Records, actions: RecordsActions) {
    val others = remember(sighting, records) { (records.sameSpecies(sighting) - sighting).asReversed().map(Sighting::ofSpecies) }
    val side = Modifier.padding(horizontal = WildlifeSpacing.Screen)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("card") { ObservationCard(sighting, actions) }
        sighting.observation.note?.let { item("note") { Text(it, side.padding(top = WildlifeSpacing.Screen), style = AlbumTheme.type.lead) } }
        item("location") { Location(sighting, records, actions) }
        if (others.isNotEmpty()) {
            item("others") {
                OwnSightings(
                    pluralStringResource(R.plurals.sighting_others, others.size), others, sighting.group, actions.onSighting,
                )
            }
        }
        records.outing(sighting.uuid)?.let { outing ->
            item("outing") {
                IconPanel(
                    AlbumIcons.Route, outing.title(), stringResource(R.string.sighting_outing) + " · " + outing.dates(),
                    side.padding(top = WildlifeSpacing.Section), stringResource(R.string.outing_open), { actions.onOuting(outing.id) },
                )
            }
        }
        item("inaturalist") {
            WildlifeButton(
                stringResource(R.string.open_on_inaturalist), { actions.onOpenObservation(sighting.uuid) },
                side.padding(top = WildlifeSpacing.Section), secondary = true,
            ) { Icon(AlbumIcons.INaturalist, null, tint = INaturalistGreen) }
        }
    }
}

private fun Sighting.ofSpecies() = SpeciesSighting(uuid, day, photoUrl, null, placeName)

/** The photos, the names, the day and the state, all in one card. A tap shows a photo whole. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ObservationCard(sighting: Sighting, actions: RecordsActions) {
    val urls = sighting.observation.photoUrls
    var whole by rememberSaveable { mutableStateOf(false) }
    val pager = rememberPagerState { urls.size }
    PageCard(
        sighting.observation.photoRatio,
        photo = {
            if (urls.isEmpty()) {
                Box(Modifier.fillMaxSize().background(AlbumTheme.colors.slot), Alignment.Center) {
                    SpeciesSilhouette(sighting.card?.silhouette, sighting.group, Modifier.fillMaxSize(0.7f), AlbumTheme.colors.silhouette)
                }
            } else {
                HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                    UserPhoto(
                        urls[page], sighting.group,
                        Modifier.fillMaxSize().clickable(
                            onClickLabel = stringResource(R.string.species_open_photo), role = Role.Button,
                        ) { whole = true },
                        large = true,
                        description = if (urls.size == 1) sighting.title() else stringResource(R.string.sighting_photo, page + 1, urls.size),
                        contentScale = MostlyWhole,
                    )
                }
            }
            val label = if (sighting.observation.captive) R.string.sighting_captive else R.string.sighting_first.takeIf { sighting.first }
            label?.let { PhotoLabel(stringResource(it), Modifier.align(Alignment.TopStart)) }
            Position(pager, Modifier.align(Alignment.BottomCenter))
        },
    ) {
        Name(sighting, actions)
        FlowRow(
            Modifier.padding(start = WildlifeSpacing.Screen, end = WildlifeSpacing.Screen, bottom = WildlifeSpacing.Small),
            Arrangement.spacedBy(WildlifeSpacing.Card), Arrangement.spacedBy(WildlifeSpacing.Micro),
        ) {
            Fact(AlbumIcons.Calendar, sighting.day?.longText(appLocale()) ?: stringResource(R.string.species_no_date))
            sighting.observation.observedTime?.let { Fact(AlbumIcons.Clock, it) }
        }
        Grade(sighting)
    }
    if (whole) PhotoViewer(urls, sighting.title(), { whole = false }, pager.currentPage)
}

/** Which of the photos shows. */
@Composable
private fun Position(pager: PagerState, modifier: Modifier) = when (val count = pager.pageCount) {
    0 -> PhotoLabel(stringResource(R.string.species_no_photo), modifier)
    1 -> Unit
    in 2..MOST_DOTS -> PageDots(
        count, { pager.currentPage + pager.currentPageOffsetFraction },
        modifier.padding(WildlifeSpacing.Small)
            .background(AlbumTheme.colors.page.copy(alpha = 0.7f), AlbumShapes.Large).padding(WildlifeSpacing.Small),
    )
    // The photos themselves say it to screen readers.
    else -> PhotoLabel("${pager.currentPage + 1} / $count", modifier.clearAndSetSemantics {})
}

@Composable
private fun PhotoLabel(text: String, modifier: Modifier) =
    OutlinedLabel(text, AlbumTheme.colors.ink, modifier.padding(WildlifeSpacing.Small), AlbumTheme.colors.surface, large = true)

@Composable
private fun Name(sighting: Sighting, actions: RecordsActions) = CardTitle(
    sighting.title(), stringResource(R.string.sighting_open_species),
    sighting.card?.let { { actions.onSpecies(it.taxonId, it.name, sighting.regionKey) } },
    AlbumTheme.type.pageTitle.styled(sighting),
) {
    sighting.observation.scientificName?.takeIf { sighting.name != null && !sighting.nameIsScientific }?.let {
        Text(it, style = AlbumTheme.type.body.copy(fontStyle = FontStyle.Italic), color = AlbumTheme.colors.inkSoft)
    }
}

/** The state iNaturalist gives it: its icon, its name and its colours. */
@Composable
internal fun Sighting.grade(): Triple<ImageVector, Int, StateColors> = when {
    confirmed -> Triple(AlbumIcons.Seal, R.string.sighting_research_grade, AlbumTheme.colors.confirmed)
    observation.qualityGrade == "needs_id" -> Triple(AlbumIcons.Question, R.string.sighting_needs_id, AlbumTheme.colors.waiting)
    else -> Triple(AlbumIcons.Notebook, R.string.sighting_casual_grade, AlbumTheme.colors.casual)
}

/** That state, and what its name alone does not say. */
@Composable
private fun Grade(sighting: Sighting) {
    val observation = sighting.observation
    val (icon, name, look) = sighting.grade()
    val more = when {
        observation.captive -> R.string.sighting_captive_text
        observation.speciesId == null -> R.string.species_not_identified
        name == R.string.sighting_casual_grade -> R.string.sighting_casual
        else -> null
    }
    Column(
        Modifier.fillMaxWidth().background(look.fill).padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small)
            .semantics(mergeDescendants = true) {},
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = look.ink)
            Text(stringResource(name), style = AlbumTheme.type.label, color = look.ink)
        }
        more?.let { Text(stringResource(it), style = AlbumTheme.type.small, color = look.ink) }
    }
}

/** What is known of the place: `docs/style.md` §10.17. */
@Composable
private fun Location(sighting: Sighting, records: Records, actions: RecordsActions) {
    val areas = records.areas(listOf(sighting))
    val hidden = sighting.uuid in records.hiddenFromMap
    if (!hidden && areas.isNotEmpty()) {
        val wide = !sighting.observation.hasExactPlace
        val place = records.place(sighting.uuid)
        SectionHeader(
            place?.title() ?: stringResource(R.string.species_map), actionLabel = stringResource(R.string.place_open),
            onAction = place?.let { { actions.onPlace(sighting.uuid) } },
        )
        AreaMap(
            if (wide) MapMarks(zones = areas.keys.toList()) else MapMarks(own = areas), stringResource(R.string.sighting_map_description),
            stringResource(if (wide) R.string.sighting_map_wide else R.string.sighting_map_note),
        )
        return
    }
    IconPanel(
        AlbumIcons.NoMap,
        stringResource(if (hidden) R.string.sighting_hidden_title else R.string.sighting_private_title),
        stringResource(
            when {
                hidden -> R.string.sighting_hidden
                sighting.regionText == null -> R.string.sighting_private_no_region
                else -> R.string.sighting_private
            },
        ),
        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section),
        action = if (hidden) stringResource(R.string.sighting_show) else null,
        onAction = { actions.onHiddenFromMap(sighting.uuid, false) },
    )
}

/** With more photos than these, a number says which one it is. */
private const val MOST_DOTS = 6
