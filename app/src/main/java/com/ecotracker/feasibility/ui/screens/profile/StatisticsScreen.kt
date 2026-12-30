package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.GameRules
import com.wildlife.feasibility.ui.album.Carousel
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.SectionHeader
import com.wildlife.feasibility.ui.album.SightingCard
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.album.speciesGrid
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.monthsText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.shortText
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsPage
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.screens.records.SeenSpeciesCard
import com.wildlife.feasibility.ui.screens.records.title
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.roundToInt

/** `docs/style.md` §10.9. */
@Composable
fun StatisticsScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.statistics_title), state, actions) { records ->
        val statistics = remember(records, state.today) { statistics(records, state.today) }
        val columns = rememberSpeciesColumns(3)
        val regulars = statistics.regulars.map { (sighting, count) ->
            sighting.card!!.copy(line = null, times = count)
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            if (statistics.growth.isNotEmpty()) {
                item("growth") {
                    SectionHeader(stringResource(R.string.statistics_growth), detail = number(records.speciesCount))
                    Growth(statistics.growth)
                }
                if (statistics.years.size > 1) {
                    item("years") {
                        SectionHeader(stringResource(R.string.statistics_years))
                        NewByYear(statistics.years)
                    }
                }
                if (statistics.bestDays.isNotEmpty()) {
                    item("days") {
                        SectionHeader(stringResource(R.string.statistics_days))
                        Carousel(statistics.bestDays, { it.day.toString() }, AlbumDimens.CarouselWide) { day, modifier ->
                            SightingCard(
                                day.best.photoUrl, day.best.group, day.day.shortText(appLocale()), listOf(day.outing.title()),
                                stringResource(R.string.outing_open), { actions.onOuting(day.outing.id) }, modifier,
                                silhouette = day.best.card?.silhouette,
                                label = pluralStringResource(R.plurals.new_species, day.new, day.new), compact = true,
                            )
                        }
                    }
                }
                item("months") {
                    SectionHeader(stringResource(R.string.statistics_months))
                    GroupsByMonth(statistics.groups)
                }
            }
            if (regulars.isNotEmpty()) {
                item("regulars") { SectionHeader(stringResource(R.string.statistics_regulars)) }
                speciesGrid("regulars", regulars, columns) { card ->
                    val sighting = statistics.regulars.first { it.first.card!!.taxonId == card.taxonId }.first
                    actions.onSpecies(card.taxonId, card.name, sighting.regionKey)
                }
            }
            val once = records.seenOnce
            if (once.isNotEmpty()) {
                item("once") {
                    SectionHeader(
                        stringResource(R.string.statistics_once), action = number(once.size), onAction = actions.onSeenOnce,
                    )
                    Carousel(
                        once.take(FEW), { it.card.taxonId }, AlbumDimens.CarouselSmall,
                        onAll = actions.onSeenOnce.takeIf { once.size > FEW },
                    ) { species, modifier -> SeenSpeciesCard(species, actions, modifier, oneLine = true) }
                }
            }
            if (state.progress != null && state.progress.rewards.isNotEmpty()) {
                item("xp") { Experience(xpSources(state.progress.rewards).toMap()) }
            }
        }
    }

/** The species with a single sighting: good ones to look for again. */
@Composable
fun SeenOnceScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.statistics_once), state, actions) { records ->
        val locale = appLocale()
        val once = remember(records, locale) { records.seenOnce.map { it.card.copy(number = null, line = it.firstDay?.shortText(locale)) } }
        val columns = rememberSpeciesColumns(3)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            speciesGrid("once", once, columns) { actions.onSpecies(it.taxonId, it.name, null) }
        }
    }

/** One bar for each year with its number on top. The best one is solid. */
@Composable
private fun NewByYear(years: List<Pair<Int, Int>>) {
    val colors = AlbumTheme.colors
    val most = years.maxOf { it.second }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen),
        Arrangement.spacedBy(if (years.size > MANY_YEARS) 2.dp else WildlifeSpacing.Small), Alignment.Bottom,
    ) {
        years.forEach { (year, new) ->
            val spoken = "$year: " + pluralStringResource(R.plurals.new_species, new, new)
            Column(
                Modifier.weight(1f).clearAndSetSemantics { contentDescription = spoken },
                Arrangement.spacedBy(WildlifeSpacing.Micro), Alignment.CenterHorizontally,
            ) {
                Text(number(new), style = AlbumTheme.type.label, maxLines = 1, softWrap = false)
                Spacer(
                    Modifier.widthIn(max = 48.dp).fillMaxWidth().height((96.dp * new / most).coerceAtLeast(2.dp))
                        .background(if (new == most) colors.accent else colors.accent.copy(alpha = 0.45f), RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)),
                )
                Text(
                    if (years.size > MANY_YEARS) "%02d".format(year % 100) else year.toString(),
                    style = AlbumTheme.type.credit, color = colors.inkSoft, maxLines = 1, softWrap = false,
                )
            }
        }
    }
}

/** From here only two digits of each year fit. */
private const val MANY_YEARS = 7

/** Touching it or sliding over it tells the number of any month. */
@Composable
private fun Growth(points: List<Pair<YearMonth, Int>>) = Column(
    Modifier.padding(horizontal = WildlifeSpacing.Screen),
    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
) {
    val colors = AlbumTheme.colors
    val label = AlbumTheme.type.credit.copy(color = colors.inkSoft)
    val measurer = rememberTextMeasurer()
    val most = points.last().second
    val lines = gridStep(most).let { step -> (step until most step step).map { it to measurer.measure(number(it), label) } }
    val years = points.indices.filter { points[it].first.monthValue == 1 }
        .map { it to measurer.measure(points[it].first.year.toString(), label) }
    val textHeight = years.first().second.size.height
    val edge = (lines.maxOfOrNull { it.second.size.width } ?: 0) + with(LocalDensity.current) { 8.dp.roundToPx() }

    var touched by remember(points) { mutableIntStateOf(points.lastIndex) }
    fun touch(x: Float, width: Int) {
        touched = (x / (width - edge) * points.lastIndex).roundToInt().coerceIn(points.indices)
    }
    val title = stringResource(R.string.statistics_growth_spoken)
    val byYear = points.groupBy { it.first.year }.map { (year, own) -> "$year: ${own.last().second}" }.joinToString()
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(150.dp + with(LocalDensity.current) { textHeight.toDp() })
            .semantics { contentDescription = "$title. $byYear" }
            .pointerInput(points, edge) { detectTapGestures { touch(it.x, size.width) } }
            .pointerInput(points, edge) { detectHorizontalDragGestures { change, _ -> touch(change.position.x, size.width) } },
    ) {
        val right = size.width - edge
        val bottom = size.height - textHeight - 4.dp.toPx()
        val top = 6.dp.toPx()
        fun x(i: Int) = right * i / points.lastIndex.coerceAtLeast(1)
        fun y(count: Int) = bottom - (bottom - top) * count / most

        lines.forEach { (count, text) ->
            drawLine(colors.line, Offset(0f, y(count)), Offset(right, y(count)), 1.dp.toPx())
            drawText(text, topLeft = Offset(size.width - text.size.width, y(count) - text.size.height / 2))
        }
        val yearWidth = years.maxOf { it.second.size.width } * 1.4f
        val every = ceil(yearWidth * points.size / 12 / right).toInt().coerceAtLeast(1)
        years.filterIndexed { i, _ -> i % every == 0 }.forEach { (i, text) ->
            if (x(i) + text.size.width <= size.width) drawText(text, topLeft = Offset(x(i), size.height - text.size.height))
        }

        val line = Path().apply {
            points.forEachIndexed { i, (_, count) -> if (i == 0) moveTo(x(i), y(count)) else lineTo(x(i), y(count)) }
        }
        val area = Path().apply {
            addPath(line)
            lineTo(x(points.lastIndex), bottom)
            lineTo(0f, bottom)
            close()
        }
        drawPath(area, colors.accent, alpha = 0.14f)
        drawPath(line, colors.accent, style = Stroke(2.5.dp.toPx(), join = StrokeJoin.Round))
        if (touched != points.lastIndex) {
            drawLine(colors.inkSoft, Offset(x(touched), top), Offset(x(touched), bottom), 1.dp.toPx())
        }
        val dot = Offset(x(touched), y(points[touched].second))
        drawCircle(colors.page, 6.dp.toPx(), dot)
        drawCircle(colors.accent, 4.5.dp.toPx(), dot)
    }
    val (month, count) = points[touched]
    Text(
        monthsText(month.atDay(1), month.atDay(1), appLocale()).replaceFirstChar(Char::titlecase) + ": " +
            pluralStringResource(R.plurals.species_count, count, count),
        style = AlbumTheme.type.small, color = colors.inkSoft,
    )
}

/** Every square has its number, so the colour is never alone. Six months a row when twelve do not fit. */
@Composable
private fun GroupsByMonth(groups: List<Pair<Int, List<Int>>>) = Column(
    Modifier.padding(horizontal = WildlifeSpacing.Screen),
    verticalArrangement = Arrangement.spacedBy(2.dp),
) {
    val colors = AlbumTheme.colors
    val locale = appLocale()
    val scale = LocalDensity.current.fontScale.coerceAtLeast(1f)
    val most = groups.maxOf { it.second.max() }
    val narrow = scale >= LARGE_TEXT || most >= 100 && LocalConfiguration.current.screenWidthDp < 600
    val nameWidth = 78.dp * scale
    Month.entries.chunked(if (narrow) 6 else 12).forEachIndexed { i, months ->
        Row(
            Modifier.padding(top = if (i == 0) 0.dp else WildlifeSpacing.Card).clearAndSetSemantics {},
            Arrangement.spacedBy(2.dp),
        ) {
            Spacer(Modifier.width(nameWidth))
            months.forEach {
                Box(Modifier.weight(1f), Alignment.Center) {
                    Text(
                        it.getDisplayName(TextStyle.NARROW_STANDALONE, locale), maxLines = 1, softWrap = false,
                        style = AlbumTheme.type.credit, color = colors.inkSoft,
                    )
                }
            }
        }
        groups.forEach { (group, counts) ->
            val name = stringResource(group)
            val spoken = months.filter { counts[it.ordinal] > 0 }
                .joinToString { "${it.getDisplayName(TextStyle.FULL_STANDALONE, locale)} ${counts[it.ordinal]}" }
                .ifEmpty { "0" }
            Row(
                Modifier.clearAndSetSemantics { contentDescription = "$name: $spoken" },
                Arrangement.spacedBy(2.dp), Alignment.CenterVertically,
            ) {
                Text(name, Modifier.width(nameWidth), style = AlbumTheme.type.credit, color = colors.inkSoft)
                months.forEach { month ->
                    val count = counts[month.ordinal]
                    val step = heatStep(count, most)
                    Box(
                        Modifier
                            .weight(1f)
                            .height(28.dp * scale)
                            .background(
                                if (step == 0) colors.surface.copy(alpha = 0.55f) else colors.heat[step - 1],
                                RoundedCornerShape(5.dp),
                            ),
                        Alignment.Center,
                    ) {
                        if (count > 0) {
                            Text(
                                number(count), maxLines = 1, softWrap = false, style = AlbumTheme.type.credit,
                                color = if (step <= 2) colors.ink else colors.onButton,
                            )
                        }
                    }
                }
            }
        }
    }
    Text(
        stringResource(R.string.statistics_months_text), Modifier.padding(top = WildlifeSpacing.Small),
        style = AlbumTheme.type.small, color = colors.inkSoft,
    )
}

/** Every kind of XP keeps its place and its colour, whatever the numbers are. */
private val XP_SOURCES = listOf(
    R.string.xp_new_species, R.string.xp_regional, R.string.xp_confirmed, R.string.xp_sightings, R.string.xp_icons,
)

/** A ring with the total inside, and next to it the names and the numbers. With large text they go under it. */
@Composable
private fun Experience(sources: Map<Int, Int>) = Column {
    SectionHeader(stringResource(R.string.xp_title))
    val colors = AlbumTheme.colors
    val total = sources.values.sum()
    val parts = XP_SOURCES.zip(colors.chart).mapNotNull { (label, color) -> sources[label]?.let { Triple(label, color, it) } }
    val ring: @Composable () -> Unit = {
        Box(Modifier.size(136.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)), Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val width = 20.dp.toPx()
                val gap = if (parts.size > 1) 360f * 2.dp.toPx() / (PI.toFloat() * (size.width - width)) else 0f
                var start = -90f
                parts.forEach { (_, color, xp) ->
                    val angle = 360f * xp / total
                    drawArc(
                        color, start + gap / 2, (angle - gap).coerceAtLeast(1f), useCenter = false,
                        Offset(width / 2, width / 2), Size(size.width - width, size.height - width), style = Stroke(width),
                    )
                    start += angle
                }
            }
            Column(Modifier.semantics(mergeDescendants = true) {}, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(number(total), style = AlbumTheme.type.section)
                Text("XP", style = AlbumTheme.type.small, color = colors.inkSoft)
            }
        }
    }
    val list: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier, Arrangement.spacedBy(WildlifeSpacing.Small)) {
            parts.forEach { (label, color, xp) ->
                Row(
                    Modifier.semantics(mergeDescendants = true) {},
                    Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically,
                ) {
                    Spacer(Modifier.size(WildlifeSpacing.Card).background(color, CircleShape))
                    Text(stringResource(label), Modifier.weight(1f), style = AlbumTheme.type.small)
                    Text(number(xp), style = AlbumTheme.type.label)
                }
            }
        }
    }
    val room = Modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen)
    if (LocalDensity.current.fontScale >= LARGE_TEXT) {
        Column(room, Arrangement.spacedBy(WildlifeSpacing.Screen), Alignment.CenterHorizontally) {
            ring()
            list(Modifier.fillMaxWidth())
        }
    } else {
        Row(room, Arrangement.spacedBy(WildlifeSpacing.Screen), Alignment.CenterVertically) {
            ring()
            list(Modifier.weight(1f).widthIn(max = 360.dp))
        }
    }
    val rules = remember { GameRules() }
    Text(
        stringResource(
            R.string.xp_regional_text, number(rules.regionalDiscovery),
            number(rules.regionalDiscovery + rules.regionalRarity.values.max()),
        ),
        Modifier.padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Card),
        style = AlbumTheme.type.small, color = colors.inkSoft,
    )
}
