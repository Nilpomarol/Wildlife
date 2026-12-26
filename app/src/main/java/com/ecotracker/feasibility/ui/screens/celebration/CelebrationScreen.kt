package com.wildlife.feasibility.ui.screens.celebration

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.LargeCard
import com.wildlife.feasibility.ui.album.RankEmblem
import com.wildlife.feasibility.ui.album.RegionPoster
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.SpeciesCardRow
import com.wildlife.feasibility.ui.album.SpeciesCardSize
import com.wildlife.feasibility.ui.album.SpeciesSilhouette
import com.wildlife.feasibility.ui.album.SpeciesThumbnail
import com.wildlife.feasibility.ui.album.TextLink
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.VERY_LARGE_TEXT
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.speciesColumns
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.longText
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.profile.number
import com.wildlife.feasibility.ui.screens.profile.onCard
import com.wildlife.feasibility.ui.screens.records.Sighting
import com.wildlife.feasibility.ui.screens.records.Thumbnail
import com.wildlife.feasibility.ui.screens.records.dates
import com.wildlife.feasibility.ui.screens.records.styled
import com.wildlife.feasibility.ui.screens.records.title
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.CelebrationTheme
import com.wildlife.feasibility.ui.theme.RegionTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import kotlinx.coroutines.launch

/** Every one of them also closes the celebration. */
data class CelebrationActions(
    val onDone: () -> Unit = {},
    val onRecords: () -> Unit = {},
    val onCollection: () -> Unit = {},
    val onAlbum: (regionKey: String, seriesKey: String?) -> Unit = { _, _ -> },
    val onSpecies: (taxonId: Long, name: String, regionKey: String?) -> Unit = { _, _, _ -> },
    val onSighting: (uuid: String) -> Unit = {},
)

/** What is new, over the current screen: `docs/style.md` §10.10. */
@Composable
fun Celebrate(celebration: CelebrationUi, actions: CelebrationActions) = AlbumTheme {
    when (celebration) {
        is CelebrationUi.Page -> key(celebration::class) { MovingPage(celebration, actions) }
        is CelebrationUi.Sheet -> WildlifeSheet(celebration.title(), actions.onDone, opensFully = true) {
            SheetContent(celebration, actions)
        }
    }
}

/** With reduced motion Android runs the whole motion in no time. */
@Composable
private fun MovingPage(page: CelebrationUi.Page, actions: CelebrationActions) {
    val end = if (page is CelebrationUi.NewSpecies) AlbumMotion.LAYER_RISES.endMs else AlbumMotion.PAGE_APPEARS.endMs
    // Turning the phone does not begin it again.
    var begun by rememberSaveable { mutableStateOf(false) }
    val elapsed = remember { Animatable(if (begun) end.toFloat() else 0f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (!begun) {
            begun = true
            elapsed.animateTo(end.toFloat(), tween(end, easing = LinearEasing))
        }
    }
    BackHandler(onBack = actions.onDone)
    CelebrationPage(page, { elapsed.value }, { scope.launch { elapsed.snapTo(end.toFloat()) } }, actions)
}

/**
 * @param elapsedMs since it began to appear.
 * @param onSkip shows it as it is at the end.
 */
@Composable
internal fun CelebrationPage(
    page: CelebrationUi.Page, elapsedMs: () -> Float, onSkip: () -> Unit, actions: CelebrationActions,
) = AlbumTheme {
    CelebrationTheme {
        when (page) {
            is CelebrationUi.Past -> Past(page, elapsedMs, actions)
            is CelebrationUi.NewSpecies -> NewSpecies(page, elapsedMs, onSkip, actions)
            is CelebrationUi.Several -> Several(page, elapsedMs, actions)
        }
    }
}

/**
 * The orange page, with its button always in view. In landscape the picture is on the left.
 *
 * @param pictureFirst false when the picture goes under the heading.
 */
@Composable
private fun Frame(
    title: String,
    elapsedMs: () -> Float,
    button: String,
    onButton: () -> Unit,
    pictureFirst: Boolean,
    picture: @Composable () -> Unit,
    heading: @Composable ColumnScope.() -> Unit,
    onSkip: () -> Unit = {},
    end: Modifier = Modifier,
    below: @Composable ColumnScope.() -> Unit,
) {
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val text: @Composable (Modifier, Boolean) -> Unit = { modifier, withPicture ->
        Column(modifier) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = WildlifeSpacing.Section),
                // A single species is short: what it changed rests on the button.
                if (pictureFirst) Arrangement.SpaceBetween else Arrangement.Top,
            ) {
                Column {
                    if (withPicture && pictureFirst) {
                        picture()
                        Spacer(Modifier.height(WildlifeSpacing.Section))
                    }
                    heading()
                    if (withPicture && !pictureFirst) picture()
                }
                Column(end.padding(vertical = WildlifeSpacing.Screen).fillMaxWidth(), content = below)
            }
            WildlifeButton(button, onButton, end.padding(top = WildlifeSpacing.Small, bottom = WildlifeSpacing.Screen))
        }
    }
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = AlbumMotion.PAGE_APPEARS.at(elapsedMs()) }
            .background(AlbumTheme.colors.page)
            .pointerInput(Unit) { detectTapGestures { onSkip() } }
            .semantics { paneTitle = title }
            .safeDrawingPadding()
            .padding(horizontal = WildlifeSpacing.Section),
    ) {
        if (!landscape) text(Modifier.fillMaxSize(), true) else {
            Row(Modifier.fillMaxSize(), Arrangement.spacedBy(WildlifeSpacing.Section), Alignment.CenterVertically) {
                Box(
                    (if (pictureFirst) Modifier else Modifier.weight(1f))
                        .verticalScroll(rememberScrollState()).padding(vertical = WildlifeSpacing.Small),
                ) { picture() }
                text(Modifier.weight(1f), false)
            }
        }
    }
}

@Composable
private fun NewSpecies(
    page: CelebrationUi.NewSpecies, elapsedMs: () -> Float, onSkip: () -> Unit, actions: CelebrationActions,
) {
    val sighting = page.sighting
    val regionKey = sighting.regionKey
    Frame(
        title = stringResource(R.string.xp_one_new_species),
        elapsedMs = elapsedMs,
        button = stringResource(if (regionKey != null) R.string.celebration_add else R.string.celebration_open_collection),
        onButton = {
            when {
                // It cannot be seen yet, so the tap was to skip the motion.
                AlbumMotion.CHANGE_APPEARS.at(elapsedMs()) < 1f -> onSkip()
                regionKey != null -> actions.onAlbum(regionKey, page.seriesKey)
                else -> actions.onCollection()
            }
        },
        pictureFirst = true,
        picture = { sighting.card?.let { NewCard(it, sighting.photoUrl, elapsedMs) } },
        heading = {
            Column(Modifier.graphicsLayer { alpha = AlbumMotion.NAME_APPEARS.at(elapsedMs()) }) {
                val place = sighting.placeName ?: sighting.regionText?.text()
                Text(listOfNotNull(stringResource(R.string.sighting_first), place).joinToString(), style = AlbumTheme.type.lead)
                Title(sighting.title(), titleStyle(sighting.title()).styled(sighting))
                XpRows(page.xp)
            }
        },
        onSkip = onSkip,
        end = Modifier.graphicsLayer { alpha = AlbumMotion.CHANGE_APPEARS.at(elapsedMs()) },
    ) { Change(page.change, page.speciesFound) { FastOutSlowInEasing.transform(AlbumMotion.LAYER_RISES.at(elapsedMs())) } }
}

/** The card lands, and then the photo fills the silhouette from the bottom up. */
@Composable
private fun NewCard(card: SpeciesCardModel, photoUrl: String?, elapsedMs: () -> Float) {
    val phone = LocalConfiguration.current
    val height = phone.screenHeightDp
    // So that the name and what it brings fit under it, or next to it.
    val landscape = phone.orientation == Configuration.ORIENTATION_LANDSCAPE
    val width = if (landscape) (height - 150).coerceIn(150, 270)
    else (height * 28 / 100).coerceIn(170, 324)
    Box(if (landscape) Modifier else Modifier.fillMaxWidth(), Alignment.Center) {
        LargeCard(
            card, scientificName = null,
            Modifier
                .width(width.dp)
                .graphicsLayer {
                    val landed = LinearOutSlowInEasing.transform(AlbumMotion.CARD_LANDS.at(elapsedMs()))
                    alpha = landed
                    translationY = (landed - 1) * FALL.toPx()
                    scaleX = 1 + (1 - landed) * 0.04f
                    scaleY = scaleX
                }
                .shadow(AlbumDimens.CardElevation, AlbumShapes.Page)
                // The heading of the page says the same.
                .clearAndSetSemantics {},
        ) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(1f).clip(AlbumShapes.PagePhoto).background(AlbumTheme.colors.cardRule),
                contentAlignment = Alignment.Center,
            ) {
                SpeciesSilhouette(card.silhouette, card.group, Modifier.fillMaxSize(0.82f))
                UserPhoto(
                    photoUrl, card.group,
                    Modifier.fillMaxSize().drawWithContent {
                        val filled = FastOutSlowInEasing.transform(AlbumMotion.PHOTO_FILLS.at(elapsedMs()))
                        clipRect(top = size.height * (1 - filled)) { this@drawWithContent.drawContent() }
                    },
                    large = true, silhouette = card.silhouette,
                )
            }
        }
    }
}

@Composable
private fun Several(page: CelebrationUi.Several, elapsedMs: () -> Float, actions: CelebrationActions) = Frame(
    title = stringResource(R.string.celebration_news),
    elapsedMs = elapsedMs,
    button = stringResource(R.string.celebration_open_collection),
    onButton = page.change?.let { { actions.onAlbum(it.regionKey, null) } } ?: actions.onCollection,
    pictureFirst = false,
    picture = {
        Column {
            val columns = speciesColumns(3, LocalDensity.current.fontScale, landscape = false)
            val regions = page.cards.associate { it.card!!.taxonId to it.regionKey }
            page.cards.mapNotNull(Sighting::card).chunked(columns.count).forEach { row ->
                SpeciesCardRow(row, columns, { actions.onSpecies(it.taxonId, it.name, regions[it.taxonId]) })
            }
            page.others.forEach { (text, count) -> Text(pluralStringResource(text, count, count), style = AlbumTheme.type.body) }
        }
    },
    heading = {
        val outing = page.outing?.let { "${it.title()}, ${it.dates()}" }
        Text(outing ?: stringResource(R.string.celebration_news), style = AlbumTheme.type.lead)
        Title(
            pluralStringResource(R.plurals.celebration_new_species, page.newSpecies, page.newSpecies),
            modifier = Modifier.padding(bottom = WildlifeSpacing.Screen),
        )
    },
) {
    XpRows(page.xp, page.totalXp)
    Spacer(Modifier.height(WildlifeSpacing.Section))
    Change(page.change, page.speciesFound)
}

@Composable
private fun Past(page: CelebrationUi.Past, elapsedMs: () -> Float, actions: CelebrationActions) = Frame(
    title = stringResource(R.string.celebration_past),
    elapsedMs = elapsedMs,
    button = stringResource(R.string.celebration_past_open),
    onButton = actions.onRecords,
    pictureFirst = false,
    picture = {
        Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
            page.photos.chunked(PHOTOS_ACROSS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
                    row.forEach { SpeciesThumbnail(it, Modifier.weight(1f)) }
                    repeat(PHOTOS_ACROSS - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    },
    heading = {
        val sightings = pluralStringResource(R.plurals.sightings, page.sightings, page.sightings)
        Text(stringResource(R.string.celebration_past), style = AlbumTheme.type.lead)
        Title(if (page.species == 0) sightings else pluralStringResource(R.plurals.species_count, page.species, page.species))
        Text(
            when {
                page.since == null -> sightings
                page.countries > 1 ->
                    stringResource(R.string.celebration_past_countries, sightings, page.countries, page.since.toString())
                else -> stringResource(R.string.celebration_past_since, sightings, page.since.toString())
            },
            Modifier.padding(bottom = WildlifeSpacing.Screen), style = AlbumTheme.type.lead,
        )
    },
) {
    Regions(page.regions)
    Row(
        Modifier.padding(top = WildlifeSpacing.Section).semantics(mergeDescendants = true) {},
        Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
    ) {
        RankEmblem(page.rank, Modifier.size(72.dp).onCard().clearAndSetSemantics {})
        Column {
            Text(stringResource(page.rank.title), style = AlbumTheme.type.cardNameLarge)
            Text(stringResource(R.string.xp, number(page.xp)), style = AlbumTheme.type.lead)
        }
    }
}

/** The landscape of each region, side by side, or one under another with large text. */
@Composable
private fun Regions(regions: List<Pair<String, Int>>) {
    val region: @Composable (String, Int, Modifier) -> Unit = { key, found, modifier ->
        Column(modifier.semantics(mergeDescendants = true) {}, Arrangement.spacedBy(WildlifeSpacing.Micro)) {
            Landscape(key, found)
            Text(number(found), style = AlbumTheme.type.cardNameTwo)
            Text(regionName(key), style = AlbumTheme.type.small)
        }
    }
    if (LocalDensity.current.fontScale >= LARGE_TEXT) {
        Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
            regions.forEach { (key, found) -> region(key, found, Modifier.fillMaxWidth()) }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
            regions.chunked(REGIONS_ACROSS).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
                    row.forEach { (key, found) -> region(key, found, Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun Landscape(regionKey: String, found: Int) = RegionTheme(regionKey) {
    Box(Modifier.fillMaxWidth().height(76.dp).clip(AlbumShapes.Panel).background(AlbumTheme.colors.page)) {
        RegionPoster(regionKey, posterLayers(found), decorative = true)
    }
}

/** A strip of the landscape at the height of its newest layer. */
@Composable
private fun NewestLayer(regionKey: String, found: Int, newest: () -> Float) = RegionTheme(regionKey) {
    val layers = posterLayers(found)
    Box(Modifier.fillMaxWidth().height(88.dp).clip(AlbumShapes.Panel).background(AlbumTheme.colors.page)) {
        RegionPoster(
            regionKey, layers,
            Modifier
                .wrapContentHeight(BiasAlignment.Vertical(LAYER_HEIGHTS[layers - 1]), unbounded = true)
                .aspectRatio(412f / 300f),
            decorative = true, newest = newest,
        )
    }
}

/** What changed in the collection: a finished page, a new part of the landscape, or only the count. */
@Composable
private fun Change(change: AlbumChange?, speciesFound: Int, newest: () -> Float = { 1f }) {
    if (change == null) {
        Text(pluralStringResource(R.plurals.celebration_species_found, speciesFound, speciesFound), style = AlbumTheme.type.body)
        return
    }
    val region = regionName(change.regionKey)
    val species = pluralStringResource(R.plurals.celebration_region, change.found, region, change.found)
    val page = change.completed
    val (fact, meaning) = when {
        page != null -> stringResource(
            if (page.icons) R.string.celebration_icons else R.string.celebration_essentials, region, page.cards.size,
        ) to stringResource(R.string.celebration_page_complete)
        change.newLayer -> species to stringResource(
            R.string.celebration_layer, stringArrayResource(R.array.poster_layers)[posterLayers(change.found) - 1],
        )
        else -> species to ""
    }
    Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
        if (page != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro)) {
                page.cards.forEach { SpeciesThumbnail(it, Modifier.weight(1f), SpeciesCardSize.Five) }
            }
        } else if (change.newLayer) NewestLayer(change.regionKey, change.found, newest)
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(fact) }
                if (meaning.isNotEmpty()) append(" $meaning")
            },
            style = AlbumTheme.type.body,
        )
    }
}

/** The largest text of the app. With large text or a long name it is already large enough some steps below. */
@Composable
private fun titleStyle(text: String): TextStyle = when {
    LocalDensity.current.fontScale >= LARGE_TEXT -> AlbumTheme.type.pageTitle
    text.length > LONG_NAME -> AlbumTheme.type.pageTitleLarge
    else -> AlbumTheme.type.celebration
}

@Composable
private fun Title(text: String, style: TextStyle = titleStyle(text), modifier: Modifier = Modifier) =
    Text(text, modifier.padding(top = WildlifeSpacing.Micro).semantics { heading() }, style = style)

/** Why there is XP, one reason in each line. */
@Composable
private fun XpRows(reasons: List<Pair<Int, Int>>, total: Int? = null) = Column(Modifier.padding(top = WildlifeSpacing.Card)) {
    reasons.forEach { (reason, xp) -> XpRow(stringResource(reason), xp) }
    if (total != null) XpRow(stringResource(R.string.xp_total), total, AlbumTheme.type.label)
}

@Composable
private fun XpRow(text: String, xp: Int, style: TextStyle = AlbumTheme.type.body) {
    HorizontalDivider(color = AlbumTheme.colors.line)
    Row(
        Modifier.semantics(mergeDescendants = true) {}.padding(vertical = 6.dp),
        Arrangement.spacedBy(WildlifeSpacing.Card),
    ) {
        Text(text, Modifier.weight(1f).alignByBaseline(), style = style)
        Text(stringResource(R.string.xp_gain, number(xp)), Modifier.alignByBaseline(), style = AlbumTheme.type.cardNameTwo)
    }
}

@Composable
internal fun CelebrationUi.Sheet.title(): String = when (this) {
    is CelebrationUi.Update -> news.title()
    is CelebrationUi.Updates -> pluralStringResource(R.plurals.celebration_news_count, news.size, news.size)
}

@Composable
private fun SightingNews.title() =
    stringResource(if (isNew) R.string.celebration_sighting else R.string.celebration_confirmed)

@Composable
internal fun ColumnScope.SheetContent(sheet: CelebrationUi.Sheet, actions: CelebrationActions) {
    when (sheet) {
        is CelebrationUi.Update -> Update(sheet)
        is CelebrationUi.Updates -> Updates(sheet)
    }
    WildlifeButton(stringResource(R.string.done), actions.onDone, Modifier.padding(top = WildlifeSpacing.Screen))
    if (sheet is CelebrationUi.Update) {
        TextLink(
            stringResource(R.string.celebration_open_sighting), { actions.onSighting(sheet.news.sighting.uuid) },
            Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun Update(update: CelebrationUi.Update) {
    val sighting = update.news.sighting
    val observation = sighting.observation
    val facts: @Composable () -> Unit = {
        Column {
            Text(sighting.title(), style = AlbumTheme.type.cardNameLarge.styled(sighting))
            Text(
                listOfNotNull(sighting.placeName ?: sighting.regionText?.text(), sighting.day?.longText(appLocale())).joinToString(),
                Modifier.padding(top = WildlifeSpacing.Micro), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
            )
        }
    }
    if (LocalDensity.current.fontScale >= VERY_LARGE_TEXT) {
        Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
            Thumbnail(sighting, 120.dp)
            facts()
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Screen), verticalAlignment = Alignment.CenterVertically) {
            Thumbnail(sighting, 120.dp)
            facts()
        }
    }
    Text(
        when {
            !update.news.isNew -> stringResource(R.string.celebration_confirmed_text)
            observation.captive -> stringResource(R.string.sighting_captive_text)
            observation.speciesId == null -> stringResource(R.string.celebration_unidentified_text)
            update.xp.isEmpty() -> stringResource(R.string.celebration_no_xp_text)
            else -> pluralStringResource(R.plurals.celebration_times, update.times, update.times)
        },
        Modifier.padding(top = WildlifeSpacing.Screen), style = AlbumTheme.type.body,
    )
    if (update.xp.isNotEmpty()) XpRows(update.xp)
}

@Composable
private fun Updates(updates: CelebrationUi.Updates) {
    updates.news.take(UPDATES_SHOWN).forEach { news ->
        val xp: @Composable (Modifier) -> Unit = {
            if (news.xp > 0) Text(stringResource(R.string.xp_gain, number(news.xp)), it, style = AlbumTheme.type.cardNameTwo)
        }
        val under = LocalDensity.current.fontScale >= LARGE_TEXT
        Row(
            Modifier.fillMaxWidth().semantics(mergeDescendants = true) {}.padding(vertical = 6.dp),
            Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
        ) {
            Thumbnail(news.sighting, 56.dp)
            Column(Modifier.weight(1f)) {
                Text(news.sighting.title(), style = AlbumTheme.type.cardName.styled(news.sighting))
                Text(
                    if (news.sighting.observation.captive) stringResource(R.string.sighting_captive) else news.title(),
                    style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft,
                )
                if (under) xp(Modifier)
            }
            if (!under) xp(Modifier)
        }
    }
    val more = updates.news.size - UPDATES_SHOWN
    if (more > 0) {
        Text(
            pluralStringResource(R.plurals.celebration_more_news, more, more),
            Modifier.padding(vertical = WildlifeSpacing.Small), style = AlbumTheme.type.body,
        )
    }
    XpRows(emptyList(), updates.totalXp)
}

private val FALL = 24.dp

/** Where each layer is in the landscape, from -1 at the top to 1 at the bottom. */
private val LAYER_HEIGHTS = listOf(-0.55f, -0.05f, 0.6f, 1f, 0.3f, 0.85f)
private const val LONG_NAME = 22
private const val PHOTOS_ACROSS = 4
private const val REGIONS_ACROSS = 3
private const val UPDATES_SHOWN = 8
