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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import com.wildlife.feasibility.ui.album.LARGE_TEXT
import com.wildlife.feasibility.ui.album.rememberSpeciesColumns
import com.wildlife.feasibility.ui.album.speciesGrid
import com.wildlife.feasibility.ui.screens.collection.appLocale
import com.wildlife.feasibility.ui.screens.collection.monthsText
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.records.GroupHeader
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsPage
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle
import kotlin.math.ceil
import kotlin.math.roundToInt

/** `docs/style.md` §10.9. */
@Composable
fun StatisticsScreen(state: RecordsUiState, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.statistics_title), state, actions, regionKey = null) { records ->
        val statistics = remember(records, state.today) { statistics(records, state.today) }
        val columns = rememberSpeciesColumns(3)
        val regulars = statistics.regulars.map { (sighting, count) ->
            sighting.card!!.copy(line = pluralStringResource(R.plurals.sightings, count, count))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            if (statistics.growth.isNotEmpty()) {
                item("growth") {
                    GroupHeader(stringResource(R.string.statistics_growth), number(records.speciesCount))
                    Growth(statistics.growth)
                }
                item("months") {
                    GroupHeader(stringResource(R.string.statistics_months), "")
                    GroupsByMonth(statistics.groups)
                }
            }
            if (regulars.isNotEmpty()) {
                item("regulars") { GroupHeader(stringResource(R.string.statistics_regulars), "") }
                speciesGrid("regulars", regulars, columns) { card ->
                    val sighting = statistics.regulars.first { it.first.card!!.taxonId == card.taxonId }.first
                    actions.onSpecies(card.taxonId, card.name, sighting.regionKey)
                }
            }
            if (state.progress != null && state.progress.rewards.isNotEmpty()) {
                item("xp") { XpSources(xpSources(state.progress.rewards)) }
            }
        }
    }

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
