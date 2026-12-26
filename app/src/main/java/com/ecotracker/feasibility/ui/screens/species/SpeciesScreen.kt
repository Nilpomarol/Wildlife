package com.wildlife.feasibility.ui.screens.species

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wildlife.feasibility.CataloguePhotoPolicy
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.SpeciesImage
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.FlipCard
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.LandMap
import com.wildlife.feasibility.ui.album.MapWindow
import com.wildlife.feasibility.ui.album.MonthStrip
import com.wildlife.feasibility.ui.album.RegionPoster
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SightingCard
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.SpeciesSilhouette
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeLoading
import com.wildlife.feasibility.ui.album.WildlifeMessage
import com.wildlife.feasibility.ui.album.WildlifeStrip
import com.wildlife.feasibility.ui.album.dashedEdge
import com.wildlife.feasibility.ui.album.speciesDescription
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.BackOverPicture
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.longText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.shortText
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumRegions
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.LocalDate
import kotlinx.coroutines.launch

/** Where the species page can lead. */
data class SpeciesActions(
    val onSeries: (regionKey: String, seriesKey: String) -> Unit = { _, _ -> },
    val onSighting: (uuid: String) -> Unit = {},
    val onUrl: (String) -> Unit = {},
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
                state.page != null -> Page(state.page, state.updateFailed, actions, showReference)
                state.failed -> WildlifeMessage(
                    stringResource(R.string.species_failed_title), stringResource(R.string.album_failed),
                    underBack, stringResource(R.string.retry), actions.onRetry,
                )
                else -> WildlifeLoading(stringResource(R.string.species_loading), underBack)
            }
            BackOverPicture(actions.onBack)
        }
    }

@Composable
private fun Page(page: SpeciesPage, updateFailed: Boolean, actions: SpeciesActions, showReference: Boolean) {
    var reference by rememberSaveable { mutableStateOf(showReference) }
    var referenceFailed by remember(page.referencePhoto?.url) { mutableStateOf(false) }
    val showsReference = reference && page.referencePhoto != null && !referenceFailed
    val side = Modifier.padding(horizontal = WildlifeSpacing.Screen)
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val referenceButton = @Composable {
        Column(side.padding(top = WildlifeSpacing.Section)) {
            WildlifeButton(
                stringResource(
                    when {
                        !showsReference -> R.string.species_show_reference
                        page.found -> R.string.species_show_own
                        else -> R.string.species_show_shape
                    },
                ),
                onClick = {
                    reference = !showsReference
                    referenceFailed = false
                    // The photo is on the card, which may be far above.
                    scope.launch { list.animateScrollToItem(0) }
                },
                secondary = page.found,
            )
        }
    }
    LazyColumn(Modifier.fillMaxSize(), list, pageEnd()) {
        item("card") { CardOnPoster(page, showsReference) { referenceFailed = true } }
        // The credit goes with the photo.
        if (showsReference) {
            item("reference-credit") {
                Credit(
                    stringResource(R.string.species_reference_credit, page.referenceCredit.orEmpty()),
                    page.referencePhoto?.sourceUrl, actions.onUrl,
                )
            }
        } else if (reference && referenceFailed) {
            item("reference-failed") {
                WildlifeStrip(
                    AlbumIcons.Offline, stringResource(R.string.species_reference_failed),
                    side.padding(top = WildlifeSpacing.Screen), stringResource(R.string.retry),
                ) { referenceFailed = false }
            }
        }
        item("lead") { Lead(page, showsReference) }
        if (!page.found && page.referencePhoto != null) item("reference") { referenceButton() }
        if (page.sightings.isNotEmpty()) item("sightings") { Sightings(page, actions.onSighting) }
        if (page.sightings.count { it.day != null } > 2) {
            item("months") {
                MonthStrip(
                    page.months, stringResource(R.string.species_months), appLocale(),
                    side.padding(top = WildlifeSpacing.Section),
                )
            }
        }
        if (page.areas.isNotEmpty()) item("map") { SightingsMap(page) }
        item("facts") { Facts(page, actions) }
        if (page.summary != null) item("about") { About(page.summary, page.wikipediaUrl, actions.onUrl) }
        if (page.found && page.referencePhoto != null) item("reference") { referenceButton() }
        if (updateFailed) {
            item("update") {
                WildlifeStrip(
                    AlbumIcons.Offline, stringResource(R.string.species_update_failed),
                    side.padding(top = WildlifeSpacing.Screen), stringResource(R.string.retry), actions.onRetry,
                )
            }
        }
        if (!page.found && !showsReference && page.silhouette != null) {
            item("silhouette-credit") { SilhouetteCredit(page.silhouette, actions.onUrl) }
        }
    }
}

/** The landscape of the album behind the card. A species of no album has only the page colour. */
@Composable
private fun CardOnPoster(page: SpeciesPage, reference: Boolean, onReferenceFailed: () -> Unit) {
    val phone = LocalConfiguration.current
    val compact = phone.smallestScreenWidthDp < 400
    val landscape = phone.orientation == Configuration.ORIENTATION_LANDSCAPE
    val poster = page.regionKey?.let { if (landscape) 200.dp else if (compact) 240.dp else 300.dp }
    val top = if (poster == null || landscape) 72.dp else if (compact) 86.dp else 104.dp
    val width = when {
        // As high as the screen, so that the name is in view.
        landscape -> 240.dp
        LocalDensity.current.fontScale >= LARGE_TEXT -> 340.dp
        compact -> 278.dp
        else -> 324.dp
    }
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        if (page.regionKey != null && poster != null) {
            Box(Modifier.fillMaxWidth().height(poster)) {
                RegionPoster(page.regionKey, posterLayers(page.foundInRegion), decorative = true)
            }
        }
        val card = Modifier
            .then(if (poster == null) Modifier.statusBarsPadding() else Modifier)
            .padding(start = WildlifeSpacing.Screen, top = top, end = WildlifeSpacing.Screen)
            .widthIn(max = width)
            .fillMaxWidth()
        if (page.found) {
            var turned by rememberSaveable { mutableStateOf(false) }
            FlipCard(
                turned, { turned = !turned }, stringResource(R.string.species_turn), card,
                front = { Front(page, reference, onReferenceFailed) },
                back = { Back(page) },
            )
        } else {
            Front(page, reference, onReferenceFailed, card)
        }
    }
}

/** The colours of the large card, which depend on what it holds. */
@Composable
private fun Modifier.pageCard(card: SpeciesCardModel): Modifier {
    val colors = AlbumTheme.colors
    return if (card.found) {
        background(if (card.icon) colors.iconCard else colors.card, AlbumShapes.Page)
    } else {
        background(colors.slot, AlbumShapes.Page)
            .dashedEdge(colors.dashLarge, AlbumShapes.Page, AlbumDimens.DashLarge)
    }
}

@Composable
private fun Front(
    page: SpeciesPage,
    reference: Boolean,
    onReferenceFailed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AlbumTheme.colors
    val card = page.card
    val gold = card.found && card.icon
    Column(modifier.pageCard(card).padding(AlbumDimens.PageCardBorder)) {
        Picture(page, reference, onReferenceFailed)
        val description = speciesDescription(card)
        Row(
            Modifier.padding(start = 5.dp, top = 11.dp, end = 5.dp, bottom = WildlifeSpacing.Micro),
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (card.number != null) {
                Text(
                    card.number.toString(),
                    style = AlbumTheme.type.cardNumberLarge,
                    color = when {
                        gold -> colors.iconCardNumber
                        card.found -> colors.cardNumber
                        else -> colors.number
                    },
                )
            }
            Column {
                Text(
                    card.name,
                    Modifier.semantics {
                        heading()
                        contentDescription = description
                    },
                    style = AlbumTheme.type.cardNameLarge.copy(
                        fontStyle = if (card.nameIsScientific) FontStyle.Italic else FontStyle.Normal,
                    ),
                    color = when {
                        gold -> colors.onIconCard
                        card.found -> colors.onCard
                        else -> colors.ink
                    },
                )
                if (page.scientificName != null) {
                    Text(
                        page.scientificName,
                        style = AlbumTheme.type.body.copy(fontStyle = FontStyle.Italic),
                        color = when {
                            gold -> colors.onIconCardSoft
                            card.found -> colors.onCardSoft
                            else -> colors.inkSoft
                        },
                    )
                }
            }
        }
    }
}

/** The user's photo, the silhouette, or the reference photo when it is asked for. */
@Composable
private fun Picture(page: SpeciesPage, reference: Boolean, onReferenceFailed: () -> Unit) {
    val colors = AlbumTheme.colors
    val card = page.card
    var ownFailed by remember(card.photoUrl) { mutableStateOf(false) }
    val own = card.photoUrl.takeIf { card.found && !ownFailed }
    val photo = if (reference) page.referencePhoto?.url else own
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(0.885f)
            .clip(AlbumShapes.PagePhoto)
            .background(
                when {
                    photo != null -> colors.slot
                    card.found -> colors.cardRule
                    else -> Color.Transparent
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            AsyncImage(
                photo,
                contentDescription = if (reference) stringResource(R.string.species_reference_description) else null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { if (reference) onReferenceFailed() else ownFailed = true },
            )
        } else {
            SpeciesSilhouette(
                card.silhouette.takeUnless { card.found }, card.group, Modifier.fillMaxSize(0.82f),
                if (card.found) colors.onCard else colors.silhouette,
            )
        }
    }
}

@Composable
private fun Back(page: SpeciesPage) {
    val colors = AlbumTheme.colors
    val gold = page.card.icon
    val rows = listOfNotNull(
        page.first?.day?.let { stringResource(R.string.species_first_found) to it.longText(appLocale()) },
        page.first?.placeName?.let { stringResource(R.string.species_place) to it },
        stringResource(R.string.species_times_seen) to page.sightings.size.toString(),
        page.placeCount?.let { stringResource(R.string.species_place_count) to it.toString() },
        page.family?.let { stringResource(R.string.species_family) to it },
    )
    Column(
        Modifier.fillMaxHeight().pageCard(page.card).padding(horizontal = 20.dp, vertical = WildlifeSpacing.Screen),
        verticalArrangement = Arrangement.SpaceEvenly,
    ) {
        rows.forEachIndexed { i, (label, value) ->
            if (i > 0) HorizontalDivider(color = if (gold) colors.onIconCardSoft else colors.cardRule)
            Column(Modifier.padding(vertical = WildlifeSpacing.Small)) {
                Text(label, style = AlbumTheme.type.small, color = if (gold) colors.onIconCardSoft else colors.onCardSoft)
                Text(value, style = AlbumTheme.type.section, color = if (gold) colors.onIconCard else colors.onCard)
            }
        }
    }
}

@Composable
private fun Lead(page: SpeciesPage, showsReference: Boolean) = Column(
    Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen),
    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
    horizontalAlignment = Alignment.CenterHorizontally,
) {
    val elsewhere = page.elsewhere.takeIf { it > 0 }
        ?.let { pluralStringResource(R.plurals.species_elsewhere, it, it) }
    val lead = if (page.found) firstFound(page) else {
        stringResource(if (elsewhere == null) R.string.species_not_found else R.string.species_not_found_here)
    }
    listOfNotNull(lead, elsewhere).joinToString(" ").takeIf(String::isNotEmpty)?.let {
        Text(it, style = AlbumTheme.type.lead, textAlign = TextAlign.Center)
    }
    if (!page.found) {
        val soft = @Composable { text: String ->
            Text(text, style = AlbumTheme.type.body, color = AlbumTheme.colors.inkSoft, textAlign = TextAlign.Center)
        }
        page.nearby?.let { soft(pluralStringResource(R.plurals.species_nearby, it.count, it.count, it.radiusKm)) }
        if (!showsReference) shapeText(page)?.let { soft(it) }
    }
}

@Composable
private fun firstFound(page: SpeciesPage): String? {
    val day = page.first?.day?.longText(appLocale()) ?: return null
    val place = page.first.placeName
    val here = page.elsewhere > 0
    return if (place == null) {
        stringResource(if (here) R.string.species_first_line_here else R.string.species_first_line, day)
    } else {
        stringResource(if (here) R.string.species_first_line_here_place else R.string.species_first_line_place, day, place)
    }
}

/** What an approximate silhouette really shows. */
@Composable
private fun shapeText(page: SpeciesPage): String? = when (page.silhouette?.shownRank) {
    "species" -> null
    "genus" -> stringResource(R.string.species_shape_genus)
    "family" -> stringResource(R.string.species_shape_family)
    "order" -> stringResource(R.string.species_shape_order)
    else -> stringResource(R.string.species_shape_group).takeIf { page.card.group.isNotEmpty() }
}

@Composable
private fun Sightings(page: SpeciesPage, onSighting: (String) -> Unit) {
    val count = page.sightings.size
    val locale = appLocale()
    SectionHeader(pluralStringResource(R.plurals.sightings, count, count))
    LazyRow(
        contentPadding = PaddingValues(horizontal = WildlifeSpacing.Screen),
        horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridTwoColumnGap),
    ) {
        items(page.sightings, key = SpeciesSighting::uuid) { sighting ->
            val day = sighting.day?.shortText(locale) ?: stringResource(R.string.species_no_date)
            val noPhoto = stringResource(R.string.species_no_photo).takeIf { sighting.photoUrl == null }
            SightingCard(
                sighting.photoUrl, page.card.group,
                title = sighting.placeName ?: day,
                lines = listOfNotNull(day.takeIf { sighting.placeName != null }, noPhoto),
                onClickLabel = stringResource(R.string.species_open_sighting),
                onClick = { onSighting(sighting.uuid) },
                // Room for the shadow.
                modifier = Modifier.padding(bottom = WildlifeSpacing.Micro).width(164.dp),
            )
        }
    }
}

private const val MAP_HEIGHT = 200f

@Composable
private fun SightingsMap(page: SpeciesPage) {
    val width = LocalConfiguration.current.screenWidthDp - 2 * WildlifeSpacing.Screen.value
    SectionHeader(stringResource(R.string.species_map))
    LandMap(
        MapWindow.around(page.areas, width / MAP_HEIGHT),
        pluralStringResource(R.plurals.species_map_description, page.areas.size, page.areas.size),
        Modifier
            .padding(horizontal = WildlifeSpacing.Screen)
            .fillMaxWidth()
            .height(MAP_HEIGHT.dp)
            .clip(AlbumShapes.Panel),
        points = page.areas,
    )
    Text(
        stringResource(if (page.someApproximate) R.string.species_map_approximate else R.string.region_map_note),
        Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
        style = AlbumTheme.type.small,
        color = AlbumTheme.colors.inkSoft,
    )
}

/** A short list. What is not known is left out. */
@Composable
private fun Facts(page: SpeciesPage, actions: SpeciesActions) {
    val series = page.series
    Column(Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Section)) {
        if (page.card.icon) Fact(AlbumIcons.Star, stringResource(R.string.species_icon))
        else if (page.essential) Fact(AlbumIcons.Star, stringResource(R.string.species_essential))
        if (series != null && page.regionKey != null) {
            Fact(
                AlbumIcons.Index,
                stringResource(R.string.species_series, series.name.text(), series.found, series.total),
                stringResource(R.string.species_open_series),
            ) { actions.onSeries(page.regionKey, series.key) }
        }
        page.noNumber?.let { Fact(AlbumIcons.Album, noNumberText(it, page.regionKey)) }
        page.family?.let { Fact(AlbumIcons.Timeline, stringResource(R.string.species_family_line, it)) }
        page.conservation?.let { Fact(AlbumIcons.Compass, conservationText(it)) }
        HorizontalDivider(color = AlbumTheme.colors.line)
    }
}

@Composable
private fun Fact(icon: ImageVector, text: String, onClickLabel: String? = null, onClick: (() -> Unit)? = null) {
    val colors = AlbumTheme.colors
    HorizontalDivider(color = colors.line)
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (onClick == null) Modifier
                else Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick),
            )
            .heightIn(min = AlbumDimens.Target)
            .padding(vertical = WildlifeSpacing.Card),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = colors.inkSoft)
        Text(
            text,
            style = AlbumTheme.type.body.copy(textDecoration = TextDecoration.Underline.takeIf { onClick != null }),
        )
    }
}

@Composable
private fun noNumberText(reason: NoNumber, regionKey: String?): String = stringResource(
    when (reason) {
        NoNumber.OUTSIDE_CATALOGUE -> if (regionKey != null) R.string.species_outside else R.string.species_no_album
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

@Composable
private fun About(summary: String, url: String?, onUrl: (String) -> Unit) {
    SectionHeader(stringResource(R.string.species_about))
    // Screen readers need to know that it is in another language.
    Text(
        summary,
        Modifier.padding(horizontal = WildlifeSpacing.Screen),
        style = AlbumTheme.type.body.copy(localeList = LocaleList("en")),
    )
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
    foundInRegion = 60,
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
