package com.wildlife.feasibility.ui.screens.celebration

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.AWARD_STARS
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.ChangingAward
import com.wildlife.feasibility.ui.album.Diamonds
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.LargeCard
import com.wildlife.feasibility.ui.album.Pill
import com.wildlife.feasibility.ui.album.ProgressBar
import com.wildlife.feasibility.ui.album.RankEmblem
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.album.RegionCard
import com.wildlife.feasibility.ui.album.spoken
import com.wildlife.feasibility.ui.album.title
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SpeciesCard
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import com.wildlife.feasibility.ui.album.SpeciesCardRow
import com.wildlife.feasibility.ui.album.SpeciesCardSize
import com.wildlife.feasibility.ui.album.SpeciesSilhouette
import com.wildlife.feasibility.ui.album.UserPhoto
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.diamonds
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.album.speciesColumns
import com.wildlife.feasibility.ui.album.title
import com.wildlife.feasibility.ui.screens.collection.Album
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.longText
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.profile.Experience
import com.wildlife.feasibility.ui.screens.profile.detail
import com.wildlife.feasibility.ui.screens.profile.number
import com.wildlife.feasibility.ui.screens.profile.title
import com.wildlife.feasibility.ui.screens.records.Goal
import com.wildlife.feasibility.ui.screens.records.dates
import com.wildlife.feasibility.ui.screens.records.title
import com.wildlife.feasibility.ui.theme.AlbumColors
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumFixedColors
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.AwardColors
import com.wildlife.feasibility.ui.theme.CelebrationTheme
import com.wildlife.feasibility.ui.theme.ListCompleteColors
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import com.wildlife.feasibility.ui.theme.MotionStep
import com.wildlife.feasibility.ui.theme.NewRankColors
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.awardColors
import com.wildlife.feasibility.ui.theme.celebrationColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Every one of them also closes the celebration. */
data class CelebrationActions(
    val onDone: () -> Unit = {},
    val onRegion: (regionKey: String) -> Unit = {},
    val onSpecies: (SpeciesCardModel) -> Unit = {},
    val onSighting: (uuid: String) -> Unit = {},
)

/** What is new, one [steps] after another, over the current screen: `docs/style.md` §10.10. */
@Composable
fun Celebrate(steps: List<CelebrationUi>, actions: CelebrationActions) = AlbumTheme {
    var at by rememberSaveable { mutableIntStateOf(0) }
    // What the user wants to see, once nothing is left to celebrate.
    var wanted by rememberSaveable { mutableStateOf<String?>(null) }
    val next: () -> Unit = {
        val sighting = wanted
        if (at < steps.lastIndex) at++ else if (sighting != null) actions.onSighting(sighting) else actions.onDone()
    }
    when (val step = steps[at.coerceAtMost(steps.lastIndex)]) {
        is CelebrationUi.Page -> key(at) { MovingPage(step, fades = steps.getOrNull(at - 1) !is CelebrationUi.Page, next, actions) }
        is CelebrationUi.Sheet -> WildlifeSheet(step.title(), next, opensFully = true) {
            SheetContent(step, next) {
                wanted = it
                next()
            }
        }
    }
}

/** With reduced motion Android runs the whole motion in no time. */
@Composable
private fun MovingPage(page: CelebrationUi.Page, fades: Boolean, onNext: () -> Unit, actions: CelebrationActions) {
    val score = remember(page) { page.score() }
    val end = score.endMs
    // Turning the phone does not begin it again.
    var begun by rememberSaveable { mutableStateOf(false) }
    val elapsed = remember { Animatable(if (begun) end.toFloat() else 0f) }
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    LaunchedEffect(Unit) {
        if (begun) return@LaunchedEffect
        begun = true
        launch {
            for ((moment, feel) in score.beats) {
                val now = snapshotFlow { elapsed.value }.first { it >= moment }
                if (now < moment + LATE_MS) view.performHapticFeedback(feel)
            }
        }
        elapsed.animateTo(end.toFloat(), tween(end, easing = LinearEasing))
    }
    BackHandler(onBack = onNext)
    CelebrationPage(page, { elapsed.value }, { scope.launch { elapsed.snapTo(end.toFloat()) } }, onNext, actions, fades)
}

/**
 * @param elapsedMs since it began to appear.
 * @param onSkip shows it as it is at the end.
 * @param fades false after another page.
 */
@Composable
internal fun CelebrationPage(
    page: CelebrationUi.Page, elapsedMs: () -> Float, onSkip: () -> Unit, onNext: () -> Unit, actions: CelebrationActions,
    fades: Boolean = true,
) = AlbumTheme {
    val score = remember(page) { page.score() }
    CelebrationTheme(page.colors()) {
        val motion = Motion(score, elapsedMs, onSkip, onNext, fades)
        when (page) {
            is CelebrationUi.Past -> Past(page, motion, actions)
            is CelebrationUi.NewSpecies -> NewSpecies(page, motion)
            is CelebrationUi.Several -> Several(page, motion)
            is CelebrationUi.ListComplete -> ListComplete(page, motion)
            is CelebrationUi.NewAward -> NewAward(page, motion)
            is CelebrationUi.NewRank -> NewRank(page, motion)
        }
    }
}

private class Motion(
    val score: CelebrationScore, val elapsedMs: () -> Float, val onSkip: () -> Unit, val onNext: () -> Unit, val fades: Boolean,
)

internal fun CelebrationUi.Page.score(): CelebrationScore = when (this) {
    is CelebrationUi.NewSpecies -> CelebrationScore(
        cards = 1, photoMs = AlbumMotion.PHOTO_MS, stamp = sighting.card?.isMarked == true, reasons = xp.size, panels = 1 + listOfNotNull(goal, level).size,
    )
    is CelebrationUi.Several -> CelebrationScore(
        cards = minOf(cards.size, CARDS_AT_ONCE), stamp = cards.any { it.icon || it.essential }, reasons = xp.size, panels = 1 + listOfNotNull(goal, level).size,
    )
    is CelebrationUi.ListComplete -> CelebrationScore(cards = cards.size, panels = if (goal != null) 1 else 0)
    is CelebrationUi.NewAward -> CelebrationScore(
        cards = 1,
        photoMs = when {
            award.regionKey != null -> AlbumMotion.REGION_MS
            from == 0 || award.next == null -> AlbumMotion.RING_MS
            else -> 0
        },
        stamp = true,
        panels = if (award.next == null) 0 else 1,
    )
    is CelebrationUi.NewRank -> CelebrationScore(cards = 1, photoMs = AlbumMotion.RING_MS, stamp = true, panels = 1)
    is CelebrationUi.Past -> CelebrationScore(panels = 3)
}

@Composable
private fun CelebrationUi.Page.colors(): AlbumColors = when (this) {
    is CelebrationUi.NewSpecies -> celebrationColors(region?.regionKey ?: sighting.regionKey ?: LocalAppRegion.current)
    is CelebrationUi.Several -> celebrationColors(region?.regionKey ?: LocalAppRegion.current)
    is CelebrationUi.Past -> celebrationColors(LocalAppRegion.current)
    is CelebrationUi.ListComplete -> ListCompleteColors
    is CelebrationUi.NewAward -> if (award.regionKey != null) celebrationColors(award.regionKey) else awardColors(award.award.color)
    is CelebrationUi.NewRank -> NewRankColors
}

/**
 * Everything in the middle, with the button always in view. In landscape the picture is on the left. A phone
 * with little room follows what appears.
 *
 * @param rays when light opens behind the picture. Only for what is rare.
 * @param pieces of paper in the first burst.
 */
@Composable
private fun Frame(
    title: String,
    motion: Motion,
    picture: @Composable () -> Unit,
    lead: String? = null,
    rays: MotionStep? = null,
    pieces: Int = MANY_PIECES,
    colors: List<Color> = AlbumTheme.colors.chart + AlbumTheme.colors.number + AlbumTheme.colors.ink,
    below: @Composable ColumnScope.() -> Unit,
) {
    val score = motion.score
    val elapsedMs = motion.elapsedMs
    val theme = AlbumTheme.colors
    val scroll = rememberScrollState()
    var middle by remember { mutableStateOf(Offset.Unspecified) }
    LaunchedEffect(score) {
        val now = snapshotFlow { elapsedMs() }.first { it >= score.total.startMs }
        if (now < score.endMs) scroll.animateScrollTo(scroll.maxValue, tween(AlbumMotion.PANEL_MS))
    }
    val heading: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen).pops(score.title, elapsedMs),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (lead != null) Text(lead, style = AlbumTheme.type.lead, textAlign = TextAlign.Center)
            Text(title, Modifier.semantics { heading() }, style = largest(), textAlign = TextAlign.Center)
        }
    }
    val shown: @Composable () -> Unit = {
        Box(Modifier.onGloballyPositioned { middle = it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f) }) { picture() }
    }
    val button: @Composable () -> Unit = {
        WildlifeButton(
            stringResource(R.string.celebration_continue),
            // It cannot be seen yet, so the tap was to skip the motion.
            { if (score.button.at(elapsedMs()) < 1f) motion.onSkip() else motion.onNext() },
            Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Card).pops(score.button, elapsedMs),
        )
    }
    val room = Arrangement.spacedBy(WildlifeSpacing.Screen, Alignment.CenterVertically)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer { alpha = if (motion.fades) (elapsedMs() / AlbumMotion.PAGE_MS).coerceIn(0f, 1f) else 1f }
            .background(theme.page)
            .drawBehind {
                val from = if (middle == Offset.Unspecified) center else middle
                drawCircle(Brush.radialGradient(listOf(theme.slot, theme.page), from, size.minDimension * 0.8f), size.minDimension * 0.8f, from)
                if (rays != null) rays(from, rays.at(elapsedMs()), theme.number)
            }
            .pointerInput(Unit) { detectTapGestures { motion.onSkip() } }
            .semantics { paneTitle = title },
    ) {
        if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            Row(Modifier.fillMaxSize().safeDrawingPadding(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = WildlifeSpacing.Screen), room, Alignment.CenterHorizontally) { shown() }
                Column(Modifier.weight(1f)) {
                    Column(Modifier.weight(1f).verticalScroll(scroll).padding(vertical = WildlifeSpacing.Screen), room, Alignment.CenterHorizontally) {
                        heading()
                        below()
                    }
                    button()
                }
            }
        } else {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Column(
                    Modifier.weight(1f).verticalScroll(scroll).padding(vertical = WildlifeSpacing.Screen), room, Alignment.CenterHorizontally,
                ) {
                    heading()
                    shown()
                    below()
                }
                button()
            }
        }
        Canvas(Modifier.matchParentSize()) {
            val from = if (middle == Offset.Unspecified) center else middle
            confetti(from, score.burst.at(elapsedMs()), pieces, colors)
            score.stampBurst?.let { confetti(from, it.at(elapsedMs()), MANY_PIECES, colors) }
        }
    }
}

private val Side = Modifier.padding(horizontal = WildlifeSpacing.Screen)

@Composable
private fun NewSpecies(page: CelebrationUi.NewSpecies, motion: Motion) {
    val card = page.sighting.card
    Frame(
        stringResource(R.string.celebration_new_title), motion, { NewCard(page, motion) },
        lead = page.sighting.day?.longText(appLocale()),
        rays = motion.score.stampBurst.takeIf { card?.icon == true || card?.essential == true },
        pieces = FEW_PIECES,
    ) {
        Experience(page.xp, motion)
        Panels(page.region, page.speciesFound, page.goal, page.level, motion)
    }
}

/** Whether the stamp is on its place, so that the card takes its frame. */
@Composable
private fun Motion.marked() = remember(score, elapsedMs) { derivedStateOf { score.stamp == null || score.stamp.at(elapsedMs()) == 1f } }

/** It gets a stamp for being one of the few. */
private val SpeciesCardModel.isMarked: Boolean get() = icon || essential || diamonds > 0

/** The card lands, the photo fills the silhouette from the bottom up, and then comes the stamp. */
@Composable
private fun NewCard(page: CelebrationUi.NewSpecies, motion: Motion) {
    val sighting = page.sighting
    val card = sighting.card ?: return
    val score = motion.score
    val elapsedMs = motion.elapsedMs
    val marked by motion.marked()
    val phone = LocalConfiguration.current
    // So that what it brings fits under it, or next to it.
    val width = if (phone.orientation == Configuration.ORIENTATION_LANDSCAPE) (phone.screenHeightDp - 150).coerceIn(190, 330)
    else (phone.screenHeightDp * 37 / 100).coerceIn(220, minOf(400, phone.screenWidthDp - 64))
    Box(
        Modifier.width(width.dp).lands(score.cards.first(), elapsedMs)
            .then(score.shake?.let { Modifier.shakes(it, elapsedMs) } ?: Modifier),
    ) {
        LargeCard(
            if (marked) card else card.copy(icon = false, essential = false), scientificName = null,
            Modifier.shadow(AlbumDimens.CardElevation, AlbumShapes.Large),
            line = sighting.placeName ?: sighting.regionText?.text(),
        ) {
            Box(
                Modifier.fillMaxWidth().aspectRatio(AlbumDimens.PHOTO_RATIO).clip(AlbumShapes.Photo).background(AlbumTheme.colors.cardRule),
                contentAlignment = Alignment.Center,
            ) {
                SpeciesSilhouette(card.silhouette, card.group, Modifier.fillMaxSize(0.82f), AlbumTheme.colors.silhouette)
                UserPhoto(
                    sighting.photoUrl, card.group,
                    Modifier.fillMaxSize().drawWithContent {
                        val filled = eased(score.photo!!.at(elapsedMs()))
                        clipRect(top = size.height * (1 - filled)) { this@drawWithContent.drawContent() }
                    },
                    large = true, silhouette = card.silhouette,
                )
            }
        }
        if (score.stamp != null) Stamp(card, Modifier.align(Alignment.TopEnd).offset(12.dp, (-14).dp).stamps(score.stamp, elapsedMs))
    }
}

/**
 * What the species is, in the colour of its frame. The card says it to screen readers.
 *
 * @param small for one card of many.
 */
@Composable
private fun Stamp(card: SpeciesCardModel, modifier: Modifier, small: Boolean = false) {
    val colors = AlbumTheme.colors
    val (text, fill, ink) = when {
        card.icon -> Triple(R.string.species_icon, colors.iconFrame, colors.onCard)
        card.essential -> Triple(R.string.species_essential, colors.essentialFrame, AlbumFixedColors.OnStrong)
        else -> Triple(card.rarity?.title ?: return, colors.card, colors.onCard)
    }
    Row(
        modifier.clearAndSetSemantics {}.shadow(AlbumDimens.CardElevation, AlbumShapes.Card).background(fill, AlbumShapes.Card)
            .border(AlbumDimens.Outline, ink, AlbumShapes.Card).padding(
                horizontal = if (small) WildlifeSpacing.Small else WildlifeSpacing.Card,
                vertical = if (small) WildlifeSpacing.Micro else WildlifeSpacing.Small,
            ),
        Arrangement.spacedBy(if (small) WildlifeSpacing.Micro else WildlifeSpacing.Small), Alignment.CenterVertically,
    ) {
        if (card.icon || card.essential) Icon(AlbumIcons.Star, null, Modifier.size(AlbumDimens.SmallIcon), tint = ink)
        Text(stringResource(text) + "!", style = if (small) AlbumTheme.type.label else AlbumTheme.type.section, color = ink, maxLines = 1)
        if (card.diamonds > 0) Diamonds(card.diamonds, size = 18.dp)
    }
}

@Composable
private fun Several(page: CelebrationUi.Several, motion: Motion) = Frame(
    pluralStringResource(R.plurals.celebration_new_species, page.cards.size, page.cards.size), motion,
    picture = {
        Carousel(page.cards, SpeciesCardModel::taxonId, AlbumDimens.CarouselWide) { card, modifier ->
            val place = page.cards.indexOf(card)
            val stamp = motion.score.stamp?.takeIf { card.icon || card.essential }
            val marked by motion.marked()
            Box(modifier.lands(motion.score.cards.getOrElse(place) { motion.score.cards.last() }, motion.elapsedMs, place)) {
                SpeciesCard(
                    if (marked) card else card.copy(icon = false, essential = false), null, Modifier.fillMaxWidth(), SpeciesCardSize.Two, oneLine = true,
                )
                if (stamp != null) Stamp(card, Modifier.align(Alignment.TopEnd).offset(4.dp, (-10).dp).stamps(stamp, motion.elapsedMs), small = true)
            }
        }
    },
    lead = page.outing?.let { "${it.title()}, ${it.dates()}" },
) {
    Experience(page.xp, motion)
    if (page.others.isNotEmpty()) {
        Pills(Side.rises { motion.score.panels.first().at(motion.elapsedMs()) }) {
            page.others.forEach { (text, count) -> Pill(otherIcon(text), pluralStringResource(text, count, count)) }
        }
    }
    Panels(page.region, page.speciesFound, page.goal, page.level, motion)
}

/** All of them on a gold page, dealt one after another. */
@Composable
private fun ListComplete(page: CelebrationUi.ListComplete, motion: Motion) = Frame(
    stringResource(R.string.celebration_list), motion,
    picture = {
        val columns = speciesColumns(3, LocalDensity.current.fontScale, landscape = false)
        Column(Side) {
            page.cards.chunked(columns.count).forEachIndexed { row, cards ->
                SpeciesCardRow(cards, columns, null, each = { i ->
                    val place = row * columns.count + i
                    Modifier.lands(motion.score.cards[place], motion.elapsedMs, place)
                })
            }
        }
    },
    lead = stringResource(if (page.icons) R.string.icons else R.string.essentials) + " · " + regionName(page.regionKey),
    rays = motion.score.burst,
) {
    Experience(listOf(R.string.xp_icons to page.xp), motion)
    page.goal?.let { GoalPanel(it, Side, motion.panel(0)) }
}

/** The badge lands as it was, changes, and then its star falls on it. The last star brings the gold. */
@Composable
private fun NewAward(page: CelebrationUi.NewAward, motion: Motion) {
    val (award, from) = page
    val score = motion.score
    val elapsedMs = motion.elapsedMs
    val complete = award.next == null
    val gold = listOf(AwardColors.Gold, AwardColors.Edge)
    Frame(
        stringResource(
            if (complete) R.string.celebration_award_complete else if (from == 0) R.string.celebration_award_new else R.string.celebration_star_new,
        ),
        motion,
        picture = {
            ChangingAward(
                award.award, from, award.stars, award.regionKey,
                change = { score.photo?.let { eased(it.at(elapsedMs())) } ?: 1f },
                newStars = { falling(score.stamp!!.at(elapsedMs())) },
                Modifier.padding(vertical = WildlifeSpacing.Card).size(if (LocalConfiguration.current.screenHeightDp < 700) 170.dp else 230.dp)
                    .lands(score.cards.first(), elapsedMs).shakes(score.shake!!, elapsedMs).clearAndSetSemantics {},
            )
        },
        rays = score.stampBurst.takeIf { complete }, pieces = 0,
        colors = if (complete) gold else gold + AwardColors.Shape + award.award.color,
    ) {
        Column(Side.pops(score.total, elapsedMs), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(award.title(), style = largest(), color = AlbumTheme.colors.number, textAlign = TextAlign.Center)
            Text(
                award.award.levels.getOrNull(award.stars - 1)?.let { pluralStringResource(award.award.unit, it, it) }
                    ?: stringResource(R.string.award_stars, award.stars, AWARD_STARS),
                style = AlbumTheme.type.lead, textAlign = TextAlign.Center,
            )
            award.detail()?.let { Text(it, style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft, textAlign = TextAlign.Center) }
        }
        award.next?.let { next ->
            Panel(Side, motion.panel(0)) {
                Column(Modifier.weight(1f), Arrangement.spacedBy(WildlifeSpacing.Small)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
                        Text(
                            stringResource(R.string.award_next) + (next.name?.let { " · " + stringResource(it) } ?: ""),
                            Modifier.weight(1f), style = AlbumTheme.type.label,
                        )
                        Text(stringResource(R.string.count_of, next.done, next.total), style = AlbumTheme.type.label, color = AlbumTheme.colors.number)
                    }
                    ProgressBar(next.part * eased(motion.panel(0)()))
                }
            }
        }
    }
}

/** The ring of the old emblem fills up, and the new one comes out of it. */
@Composable
private fun NewRank(page: CelebrationUi.NewRank, motion: Motion) {
    val score = motion.score
    val elapsedMs = motion.elapsedMs
    Frame(
        stringResource(R.string.celebration_rank), motion,
        picture = {
            val changed by remember(score, elapsedMs) { derivedStateOf { score.stamp!!.at(elapsedMs()) == 1f } }
            Box(Modifier.pops(score.cards.first(), elapsedMs).transforms(score, elapsedMs)) {
                RankEmblem(
                    if (changed) page.to else page.from,
                    Modifier.size(if (LocalConfiguration.current.screenHeightDp < 700) 170.dp else 230.dp).clearAndSetSemantics {},
                    progress = if (changed) null else 0.5f + 0.5f * score.photo!!.at(elapsedMs()),
                )
            }
        },
        rays = score.stampBurst, pieces = 0,
    ) {
        Column(Side.pops(score.total, elapsedMs), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(page.to.rank.title), style = largest(), color = AlbumTheme.colors.number, textAlign = TextAlign.Center)
            val before = stringResource(R.string.celebration_rank_before, page.from.spoken())
            Text(
                stringResource(R.string.celebration_rank_before, page.from.title()),
                Modifier.semantics { contentDescription = before }, style = AlbumTheme.type.lead,
            )
        }
        Panel(Side, motion.panel(0)) {
            Box(Modifier.weight(1f)) { Experience(page.progress, page.progress.stepFraction * eased(motion.panel(0)())) }
        }
    }
}

@Composable
private fun Past(page: CelebrationUi.Past, motion: Motion, actions: CelebrationActions) {
    val sightings = pluralStringResource(R.plurals.sightings, page.sightings, page.sightings)
    val species = if (page.species == 0) sightings else pluralStringResource(R.plurals.species_count, page.species, page.species)
    Frame(
        species, motion,
        picture = {
            if (page.photos.isNotEmpty()) Column(Modifier.rises(motion.panel(0))) {
                SectionHeader(stringResource(R.string.celebration_past_species), first = true)
                Carousel(page.photos, SpeciesCardModel::taxonId, AlbumDimens.CarouselCard) { card, modifier ->
                    SpeciesCard(card, { actions.onSpecies(card) }, modifier, oneLine = true)
                }
            }
        },
        lead = stringResource(R.string.celebration_past),
    ) {
        if (page.regions.isNotEmpty()) Column(Modifier.rises(motion.panel(1))) {
            SectionHeader(stringResource(R.string.home_regions), first = true)
            Carousel(page.regions, Album::regionKey, AlbumDimens.CarouselWide) { album, modifier ->
                RegionCard(
                    album.regionKey, album.found, stringResource(R.string.count_of, album.found, album.total),
                    { actions.onRegion(album.regionKey) }, modifier, small = true,
                )
            }
        }
        val rank = RankLevel.of(page.progress.step)
        val spoken = rank.spoken()
        Panel(Side, motion.panel(2)) {
            RankEmblem(rank, Modifier.size(72.dp).clearAndSetSemantics {})
            Column(Modifier.weight(1f), Arrangement.spacedBy(WildlifeSpacing.Micro)) {
                Text(stringResource(R.string.rank_now), style = AlbumTheme.type.small)
                Text(rank.title(), Modifier.semantics { contentDescription = spoken }, style = AlbumTheme.type.cardNameLarge)
                Experience(page.progress, page.progress.stepFraction * eased(motion.panel(2)()))
            }
        }
        Text(
            when {
                page.since == null -> sightings
                page.countries > 1 ->
                    stringResource(R.string.celebration_past_countries, sightings, page.countries, page.since.toString())
                else -> stringResource(R.string.celebration_past_since, sightings, page.since.toString())
            },
            Side.rises(motion.panel(2)), style = AlbumTheme.type.body, textAlign = TextAlign.Center,
        )
    }
}

/** How much of one panel is done. */
private fun Motion.panel(place: Int): () -> Float = { score.panels[place].at(elapsedMs()) }

/** The largest text of the app. Large text is already large enough some steps below. */
@Composable
private fun largest(): TextStyle =
    if (LocalDensity.current.fontScale >= LARGE_TEXT) AlbumTheme.type.pageTitle else AlbumTheme.type.celebration

/** The total grows with each reason that appears under it. */
@Composable
private fun Experience(xp: List<Pair<Int, Int>>, motion: Motion) = Column(
    Side, Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterHorizontally,
) {
    val steps = motion.score.reasons
    val all = xp.sumOf { it.second }
    val now by remember(xp, motion.score, motion.elapsedMs) {
        derivedStateOf {
            if (steps.isEmpty()) (all * motion.score.total.at(motion.elapsedMs())).toInt()
            else xp.indices.sumOf { (xp[it].second * steps[it].at(motion.elapsedMs())).toInt() }
        }
    }
    val spoken = stringResource(R.string.xp_gain, number(all))
    Text(
        stringResource(R.string.xp_gain, number(now)),
        Modifier.pops(motion.score.total, motion.elapsedMs).clearAndSetSemantics { contentDescription = spoken },
        style = largest(), color = AlbumTheme.colors.number,
    )
    if (steps.isNotEmpty()) Pills {
        xp.forEachIndexed { i, (reason, own) ->
            Pill(xpIcon(reason), stringResource(reason), Modifier.pops(steps[i], motion.elapsedMs), end = "+${number(own)}")
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Pills(modifier: Modifier = Modifier, pills: @Composable () -> Unit) = FlowRow(
    modifier, Arrangement.spacedBy(WildlifeSpacing.Small, Alignment.CenterHorizontally), Arrangement.spacedBy(WildlifeSpacing.Small),
) { pills() }

/** What changed: how far the region is, and whether the goal or a new level was reached. */
@Composable
private fun Panels(region: RegionChange?, speciesFound: Int, goal: Goal?, level: RankLevel?, motion: Motion) {
    if (region != null) RegionPanel(region, motion.panel(0)) else {
        Panel(Side, motion.panel(0)) {
            Icon(AlbumIcons.Paw, null, tint = AlbumTheme.colors.number)
            Text(pluralStringResource(R.plurals.celebration_species_found, speciesFound, speciesFound), style = AlbumTheme.type.body)
        }
    }
    goal?.let { GoalPanel(it, Side, motion.panel(1)) }
    level?.let { LevelPanel(it, Side, motion.panel(if (goal == null) 1 else 2)) }
}

/** The bar fills up, and then the new ones are added to the count. */
@Composable
private fun RegionPanel(region: RegionChange, done: () -> Float) = Panel(Side, done) {
    val counted by remember(done) { derivedStateOf { done() == 1f } }
    val spoken = stringResource(R.string.count_of, region.found, region.total)
    Column(Modifier.weight(1f), Arrangement.spacedBy(WildlifeSpacing.Small)) {
        Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small), verticalAlignment = Alignment.CenterVertically) {
            Text(regionName(region.regionKey), Modifier.weight(1f), style = AlbumTheme.type.cardNameTwo)
            Text(
                "+${region.found - region.before}", Modifier.graphicsLayer { alpha = if (counted) 1f else 0f }.clearAndSetSemantics {},
                style = AlbumTheme.type.cardNameTwo, color = AlbumTheme.colors.number,
            )
            Text(
                stringResource(R.string.count_of, if (counted) region.found else region.before, region.total),
                Modifier.clearAndSetSemantics { contentDescription = spoken }, style = AlbumTheme.type.label,
            )
        }
        ProgressBar(region.found.toFloat() / region.total * eased(done()))
    }
}

/** The user's goal, once every species in it is found. */
@Composable
internal fun GoalPanel(goal: Goal, modifier: Modifier = Modifier, done: () -> Float = { 1f }) = Panel(modifier, done) {
    Icon(AlbumIcons.Star, null, Modifier.size(52.dp).padding(WildlifeSpacing.Small), tint = AlbumTheme.colors.number)
    Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.celebration_goal), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
        Text(goal.series?.text() ?: stringResource(R.string.essentials), style = AlbumTheme.type.cardNameTwo)
        Text(regionName(goal.regionKey), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
    }
}

/** A new level of the same rank. A new rank has its own page. */
@Composable
internal fun LevelPanel(level: RankLevel, modifier: Modifier = Modifier, done: () -> Float = { 1f }) = Panel(modifier, done) {
    val spoken = level.spoken()
    RankEmblem(level, Modifier.size(52.dp).clearAndSetSemantics {})
    Column(Modifier.weight(1f)) {
        Text(stringResource(R.string.celebration_level), style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)
        Text(level.title(), Modifier.semantics { contentDescription = spoken }, style = AlbumTheme.type.cardNameTwo)
    }
}

@Composable
private fun Panel(modifier: Modifier, done: () -> Float, content: @Composable RowScope.() -> Unit) = Row(
    modifier.widthIn(max = 560.dp).fillMaxWidth().rises(done).background(AlbumTheme.colors.surface, AlbumShapes.Card)
        .semantics(mergeDescendants = true) {}.padding(WildlifeSpacing.Card),
    Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically, content,
)

internal fun xpIcon(@StringRes reason: Int): ImageVector = when (reason) {
    R.string.xp_one_new_species, R.string.xp_new_species -> AlbumIcons.Paw
    R.string.xp_one_regional, R.string.xp_regional -> AlbumIcons.Globe
    R.string.xp_one_less_seen, R.string.xp_less_seen -> AlbumIcons.Eye
    R.string.xp_one_confirmed, R.string.xp_confirmed -> AlbumIcons.Seal
    R.string.xp_one_icon, R.string.xp_icons -> AlbumIcons.Star
    else -> AlbumIcons.Camera
}

private fun otherIcon(text: Int): ImageVector = when (text) {
    R.plurals.celebration_more_confirmed -> AlbumIcons.Seal
    R.plurals.celebration_more_unidentified -> AlbumIcons.Question
    else -> AlbumIcons.Camera
}

/** A beat this late was skipped. */
private const val LATE_MS = 150
/** The first cards of a carousel arrive one after another, and the rest with the last of them. */
private const val CARDS_AT_ONCE = 4
private const val FEW_PIECES = 20
private const val MANY_PIECES = 48
