package com.wildlife.feasibility.ui.screens.species

import android.content.res.Configuration
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wildlife.feasibility.CataloguePhotoPolicy
import com.wildlife.feasibility.INaturalistApp.WEB_URL
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ShortCredit
import com.wildlife.feasibility.data.SpeciesImage
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.AreaMap
import com.wildlife.feasibility.ui.album.MapMarks
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.EarnedStamp
import com.wildlife.feasibility.ui.album.FactRow
import com.wildlife.feasibility.ui.album.FlipCard
import com.wildlife.feasibility.ui.album.LargeCard
import com.wildlife.feasibility.ui.album.LargeCardLoading
import com.wildlife.feasibility.ui.album.MAP_HEIGHT
import com.wildlife.feasibility.ui.album.MonthStrip
import com.wildlife.feasibility.ui.album.OutlinedLabel
import com.wildlife.feasibility.ui.album.PhotoViewer
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SegmentedTabs
import com.wildlife.feasibility.ui.album.SightingCard
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.SpeciesSilhouette
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.stampLook
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.BackOverPicture
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.partText
import com.wildlife.feasibility.ui.screens.collection.shortText
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.records.SightingRow
import com.wildlife.feasibility.ui.screens.records.StatusBarCover
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.INaturalistGreen
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.LocalDate

/** Where the species page can lead. */
data class SpeciesActions(
    val onSeries: (regionKey: String, seriesKey: String) -> Unit = { _, _ -> },
    val onSighting: (uuid: String) -> Unit = {},
    val onUrl: (String) -> Unit = {},
    val onPastYear: (Boolean) -> Unit = {},
    val onRetry: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/**
 * One species: `docs/style.md` §10.4.
 *
 * @param showReference true to begin with the reference photo, for someone who comes from Nearby.
 */
@Composable
fun SpeciesScreen(state: SpeciesUiState, actions: SpeciesActions, showReference: Boolean = false) =
    AlbumTheme(state.regionKey) {
        AlbumBackground {
            val underBack = Modifier.statusBarsPadding().padding(top = AlbumDimens.Target + WildlifeSpacing.Small)
            when {
                state.page != null -> Page(state.page, state, actions, showReference)
                state.failed -> WildlifeMessage(
                    stringResource(R.string.species_failed_title), stringResource(R.string.album_failed),
                    underBack, stringResource(R.string.retry), actions.onRetry,
                )
                else -> Loading()
            }
            if (state.page != null) StatusBarCover()
            BackOverPicture(actions.onBack)
        }
    }

@Composable
private fun Page(page: SpeciesPage, state: SpeciesUiState, actions: SpeciesActions, showReference: Boolean) {
    var turned by rememberSaveable { mutableStateOf(showReference) }
    val side = Modifier.padding(horizontal = WildlifeSpacing.Screen)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
        item("card") { Card(page, turned && page.referencePhoto != null, actions.onUrl) }
        if (page.referencePhoto != null) {
            item("reference") {
                SegmentedTabs(
                    listOf(
                        stringResource(if (page.card.photoUrl != null) R.string.species_own_photo else R.string.species_silhouette),
                        stringResource(R.string.species_reference_photo),
                    ),
                    if (turned) 1 else 0, { turned = it == 1 }, side.padding(top = WildlifeSpacing.Small),
                )
            }
        }
        if (!page.found && page.nearby != null) item("nearby") { SeenNearby(page.nearby) }
        item("facts") { Facts(page, actions) }
        if (page.sightings.isNotEmpty()) {
            item("sightings") {
                val count = page.sightings.size
                OwnSightings(pluralStringResource(R.plurals.sightings, count, count), page.sightings, page.card.group, actions.onSighting)
            }
        }
        if (page.elsewhere.isNotEmpty()) {
            item("elsewhere") {
                OwnSightings(stringResource(R.string.species_elsewhere), page.elsewhere, page.card.group, actions.onSighting)
            }
        }
        if (page.sightings.count { it.day != null } > 2) {
            item("months") {
                SectionHeader(stringResource(R.string.species_months))
                MonthStrip(page.months, stringResource(R.string.species_months), appLocale(), side)
            }
        }
        if (page.areas.isNotEmpty() || state.common != null) item("map") { SpeciesMap(page, state.common, actions.onPastYear) }
        if (page.summary != null) item("about") { About(page.summary, page.wikipediaUrl, actions.onUrl) }
        item("inaturalist") {
            WildlifeButton(
                stringResource(R.string.open_on_inaturalist), { actions.onUrl("$WEB_URL/taxa/${page.card.taxonId}") },
                side.padding(top = WildlifeSpacing.Section), secondary = true,
            ) { Icon(AlbumIcons.INaturalist, null, tint = INaturalistGreen) }
        }
        if (state.updateFailed) {
            item("update") {
                WildlifeStrip(
                    AlbumIcons.Offline, stringResource(R.string.species_update_failed),
                    side.padding(top = WildlifeSpacing.Screen), stringResource(R.string.retry), actions.onRetry,
                )
            }
        }
        if (!page.found && page.silhouette != null) {
            item("silhouette-credit") { SilhouetteCredit(page.silhouette, actions.onUrl) }
        }
    }
}

/** Where the large card is, also while it loads. */
@Composable
private fun Modifier.cardPlace() = statusBarsPadding()
    .padding(start = WildlifeSpacing.Screen, top = AlbumDimens.Target + WildlifeSpacing.Screen, end = WildlifeSpacing.Screen)
    // In landscape, as high as the screen, so that the name is in view.
    .widthIn(max = if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) 340.dp else 460.dp)
    .fillMaxWidth()

/** The shapes of the page: the card and the map. The card stays where it is when the species arrives. */
@Composable
private fun Loading() = Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
    LargeCardLoading(stringResource(R.string.species_loading), Modifier.cardPlace())
    Spacer(
        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section).fillMaxWidth().height(MAP_HEIGHT.dp)
            .background(AlbumTheme.colors.slot, AlbumShapes.Card),
    )
}

/** The reference photo is on the back. Both sides have the same lines, so nothing under them moves. */
@Composable
private fun Card(page: SpeciesPage, turned: Boolean, onUrl: (String) -> Unit) {
    val card = page.card
    var ownFailed by remember(card.photoUrl) { mutableStateOf(false) }
    var referenceFailed by remember(page.referencePhoto?.url) { mutableStateOf(false) }
    // It may have failed before anybody asked for it.
    LaunchedEffect(turned) { referenceFailed = false }
    var whole by rememberSaveable { mutableStateOf(false) }
    val own = card.photoUrl.takeIf { card.found && !ownFailed }
    val shown = if (turned) page.referencePhoto?.url.takeIf { !referenceFailed } else own
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        FlipCard(
            turned, card.found,
            Modifier.cardPlace(),
            stringResource(R.string.species_open_photo), if (shown == null) null else ({ whole = true }),
            over = { EarnedStamp(card) },
            front = {
                Side(page, if (page.found) firstFound(page) else shapeText(page)) {
                    if (own != null) Photo(own, null) { ownFailed = true }
                    else SpeciesSilhouette(
                        card.silhouette.takeUnless { card.found }, card.group, Modifier.fillMaxSize(0.82f),
                        if (card.found) AlbumTheme.colors.onCard else AlbumTheme.colors.silhouette,
                    )
                }
            },
            // It is always there, so the photo is ready before the card turns.
            back = {
                Side(page, null, page.shortCredit) {
                    if (referenceFailed) {
                        Column(Modifier.padding(WildlifeSpacing.Screen), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                stringResource(R.string.species_reference_failed), style = AlbumTheme.type.body,
                                color = if (card.found) AlbumTheme.colors.onCard else AlbumTheme.colors.ink, textAlign = TextAlign.Center,
                            )
                            TextLink(stringResource(R.string.retry), { referenceFailed = false })
                        }
                    } else {
                        Photo(
                            page.referencePhoto?.url, stringResource(R.string.species_reference_photo),
                            // The head of the animal is nearly always in the upper part.
                            if (page.referencePhoto?.upright == true) Alignment.TopCenter else Alignment.Center,
                        ) { referenceFailed = true }
                    }
                }
            },
        )
    }
    if (whole && shown != null) {
        PhotoViewer(listOf(shown), card.name, { whole = false }) {
            if (turned) {
                Credit(
                    stringResource(R.string.species_photo_credit, page.referenceCredit.orEmpty()),
                    page.referencePhoto?.sourceUrl, onUrl,
                )
            }
        }
    }
}

@Composable
private fun Side(page: SpeciesPage, line: String?, credit: ShortCredit? = null, picture: @Composable () -> Unit) =
    LargeCard(
        page.card, page.scientificName, family = page.family, line = line.orEmpty().takeIf { credit == null },
        lineStyle = AlbumTheme.type.credit, credit = credit, rarity = page.card.rarity, marks = { Marks(page) },
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(AlbumDimens.PHOTO_RATIO)
                .clip(AlbumShapes.Photo)
                .background(if (page.found) AlbumTheme.colors.cardRule else Color.Transparent),
            contentAlignment = Alignment.Center,
        ) {
            picture()
        }
    }

/** An Icon or an Essential still to find, with the edge of its frame, and a threatened species. A found one has its stamp. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Marks(page: SpeciesPage) = FlowRow(
    Modifier,
    Arrangement.spacedBy(WildlifeSpacing.Micro), Arrangement.spacedBy(WildlifeSpacing.Micro),
) {
    val colors = AlbumTheme.colors
    val card = page.card
    // Screen readers hear it with the name of the card.
    card.stampLook().takeIf { !card.found }?.let {
        OutlinedLabel(stringResource(it.text), colors.ink, Modifier.clearAndSetSemantics {}, colors.surface, it.fill)
    }
    page.conservation?.let { OutlinedLabel(conservationText(it), colors.ink, fill = colors.surface) }
}

@Composable
private fun Photo(
    url: String?, description: String?, alignment: Alignment = Alignment.Center, onFailed: () -> Unit,
) = AsyncImage(
    url, description, Modifier.fillMaxSize().background(AlbumTheme.colors.slot), alignment = alignment,
    contentScale = ContentScale.Crop, onError = { onFailed() },
)

@Composable
private fun firstFound(page: SpeciesPage): String? = page.first?.day?.let { day ->
    listOfNotNull(stringResource(R.string.species_first, day.shortText(appLocale())), page.first.placeName).joinToString()
}

@Composable
private fun SeenNearby(nearby: ReportedNearby) = Text(
    listOf(
        pluralStringResource(R.plurals.nearby_observations, nearby.count, nearby.count),
        stringResource(R.string.nearby_km, nearby.radiusKm), LocalDate.now().partText("LLLL", appLocale()),
    ).joinToString(" · "),
    Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Card),
    style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft, textAlign = TextAlign.Center,
)

/** What an approximate silhouette really shows. */
@Composable
private fun shapeText(page: SpeciesPage): String? = when (page.silhouette?.shownRank) {
    "species" -> null
    "genus" -> stringResource(R.string.species_shape_genus)
    "family" -> stringResource(R.string.species_shape_family)
    "order" -> stringResource(R.string.species_shape_order)
    else -> stringResource(R.string.species_shape_group).takeIf { page.card.group.isNotEmpty() }
}

/** The user's sightings of one species. One alone is a row, because a single small photo would leave the page empty next to it. */
@Composable
internal fun OwnSightings(title: String, sightings: List<SpeciesSighting>, group: String, onSighting: (String) -> Unit) {
    SectionHeader(title)
    val alone = sightings.singleOrNull()
    if (alone != null) {
        val (name, lines) = alone.texts()
        SightingRow(alone.photoUrl, group, name, lines.joinToString(" · "), { onSighting(alone.uuid) })
        return
    }
    Carousel(sightings, SpeciesSighting::uuid, AlbumDimens.CarouselWide) { sighting, modifier ->
        val (name, lines) = sighting.texts()
        SightingCard(
            sighting.photoUrl, group, title = name, lines = lines,
            onClickLabel = stringResource(R.string.species_open_sighting),
            onClick = { onSighting(sighting.uuid) },
            modifier = modifier,
        )
    }
}

/** The place, or else the day, and what goes under it. */
@Composable
private fun SpeciesSighting.texts(): Pair<String, List<String>> {
    val day = day?.shortText(appLocale()) ?: stringResource(R.string.species_no_date)
    val noPhoto = stringResource(R.string.species_no_photo).takeIf { photoUrl == null }
    return (placeName ?: day) to listOfNotNull(day.takeIf { placeName != null }, noPhoto)
}

/** Where the user has seen it, over where other people see it. */
@Composable
private fun SpeciesMap(page: SpeciesPage, common: CommonAreas?, onPastYear: (Boolean) -> Unit) {
    val own = page.areas
    val title = stringResource(if (common == null) R.string.species_map else R.string.species_map_common)
    SectionHeader(title)
    if (common != null) SegmentedTabs(
        listOf(stringResource(R.string.species_common_all), stringResource(R.string.species_common_year)),
        if (common.pastYear) 1 else 0, { onPastYear(it == 1) },
        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(bottom = WildlifeSpacing.Small),
    )
    val note = when {
        common == null -> if (page.someApproximate) R.string.species_map_approximate else R.string.region_map_note
        common.failed -> R.string.species_common_failed
        common.areas == null -> R.string.species_common_loading
        common.areas.isEmpty() -> if (common.pastYear) R.string.species_common_none_year else R.string.species_common_none
        else -> R.string.species_common_note
    }
    AreaMap(
        MapMarks(own.associateWith { null }, stars = true, common = common?.areas.orEmpty()),
        if (own.isEmpty()) title else pluralStringResource(R.plurals.species_map_description, own.size, own.size),
        stringResource(note),
        around = common?.inView(own) ?: own,
    )
}

/** Its series in the album, or why it is in none. */
@Composable
private fun Facts(page: SpeciesPage, actions: SpeciesActions) = Column {
    val series = page.series
    if (series != null && page.regionKey != null) {
        SectionHeader(
            series.name.text(), small = true, progress = series.found to series.total,
            actionLabel = stringResource(R.string.species_open_series),
        ) { actions.onSeries(page.regionKey, series.key) }
    }
    page.noNumber?.let {
        Column(Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen)) {
            FactRow(AlbumIcons.Album, noNumberText(it, page.regionKey))
            HorizontalDivider(color = AlbumTheme.colors.line)
        }
    }
}

@Composable
private fun noNumberText(reason: NoNumber, regionKey: String?): String = stringResource(
    when (reason) {
        NoNumber.OUTSIDE_CATALOGUE -> if (regionKey != null) R.string.species_outside else R.string.species_no_album
        NoNumber.INVERTEBRATE -> R.string.species_invertebrate
        NoNumber.REGION_WITHOUT_ALBUM -> R.string.species_region_without_album
        NoNumber.UNKNOWN_REGION -> R.string.species_unknown_region
        NoNumber.NOT_IDENTIFIED -> R.string.species_not_identified
    },
)

@Composable
private fun conservationText(code: String): String = stringResource(
    when (code) {
        "NT" -> R.string.species_near_threatened
        "VU" -> R.string.species_vulnerable
        "EN" -> R.string.species_endangered
        "CR" -> R.string.species_critical
        "EW" -> R.string.species_extinct_wild
        else -> R.string.species_extinct
    },
)

/** Enough to know what it is, without pushing the rest away. */
private const val ABOUT_LINES = 4

@Composable
private fun About(summary: String, url: String?, onUrl: (String) -> Unit) {
    var whole by rememberSaveable { mutableStateOf(false) }
    var cut by remember { mutableStateOf(false) }
    SectionHeader(stringResource(R.string.species_about))
    Column(Modifier.animateContentSize()) {
        // Screen readers need to know that it is in another language.
        Text(
            summary,
            Modifier.padding(horizontal = WildlifeSpacing.Screen),
            style = AlbumTheme.type.body.copy(localeList = LocaleList("en")),
            maxLines = if (whole) Int.MAX_VALUE else ABOUT_LINES, overflow = TextOverflow.Ellipsis,
            onTextLayout = { cut = it.hasVisualOverflow },
        )
        // The space inside the link lines it up with the text.
        if (cut) TextLink(
            stringResource(R.string.species_read_more), { whole = true }, Modifier.padding(start = WildlifeSpacing.Screen - WildlifeSpacing.Small),
        )
    }
    Credit(stringResource(R.string.species_about_source), url, onUrl)
}

@Composable
private fun SilhouetteCredit(shape: SpeciesImage, onUrl: (String) -> Unit) {
    // PhyloPic does not name every author.
    val credit = CataloguePhotoPolicy.creditedAttribution(shape.url, shape.author ?: "PhyloPic", shape.licence)
    if (credit != null) Credit(stringResource(R.string.species_silhouette_credit, credit), shape.sourceUrl, onUrl)
}

@Composable
private fun Credit(text: String, url: String?, onUrl: (String) -> Unit) = Box(
    Modifier
        .fillMaxWidth()
        .then(
            if (url == null) Modifier else Modifier.clickable(
                onClickLabel = stringResource(R.string.species_open_source), role = Role.Button,
            ) { onUrl(url) },
        )
        .heightIn(min = AlbumDimens.Target)
        .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
    contentAlignment = Alignment.CenterStart,
) {
    Text(
        text,
        style = AlbumTheme.type.credit.copy(textDecoration = TextDecoration.Underline.takeIf { url != null }),
        color = AlbumTheme.colors.inkSoft,
    )
}

private val previewPage = SpeciesPage(
    card = SpeciesCardModel(13094, "Pit-roig", "birds", 312, found = true),
    scientificName = "Erithacus rubecula",
    regionKey = AlbumRegions.MEDITERRANEAN,
    sightings = listOf(SpeciesSighting("one", LocalDate.of(2025, 5, 3), null, null, null)),
    family = "Muscicapidae",
)

@Preview(heightDp = 1200)
@Composable
private fun FoundPreview() = SpeciesScreen(SpeciesUiState(previewPage.regionKey, previewPage), SpeciesActions())

@Preview(heightDp = 900)
@Composable
private fun MissingPreview() {
    val page = previewPage.copy(card = previewPage.card.copy(found = false), sightings = emptyList())
    SpeciesScreen(SpeciesUiState(page.regionKey, page), SpeciesActions())
}
