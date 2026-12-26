package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.ProgressLine
import com.wildlife.feasibility.ui.album.regionName
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.screens.collection.text
import com.wildlife.feasibility.ui.screens.nearby.NearbyResults
import com.wildlife.feasibility.ui.screens.records.Goal
import com.wildlife.feasibility.ui.screens.records.GroupHeader
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.RecordsActions
import com.wildlife.feasibility.ui.screens.records.RecordsPage
import com.wildlife.feasibility.ui.screens.records.RecordsUiState
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import java.time.LocalDate
import java.time.YearMonth

/** @param nearby how many of its missing species the last search of this month found. */
@Immutable
data class GoalChoice(val goal: Goal, val nearby: Int, val chosen: Boolean)

/**
 * What can be the goal, region by region: its Essentials, and the series with the most species close
 * to the user, or else the fullest ones. The current goal is always there.
 */
internal fun goalChoices(records: Records, nearby: NearbyResults?, today: LocalDate): List<List<GoalChoice>> {
    val thisMonth = nearby?.takeIf { it.month == today.monthValue && YearMonth.from(it.searchedOn) == YearMonth.from(today) }
    val reported = thisMonth?.toFind.orEmpty().mapTo(HashSet()) { it.entry.taxonId }
    return records.goals.groupBy(Goal::regionKey).values.map { own ->
        val (essentials, series) = own.map { goal ->
            GoalChoice(
                goal,
                nearby = if (goal.regionKey == thisMonth?.regionKey) goal.missing.count { it.taxonId in reported } else 0,
                chosen = goal.regionKey == records.goal?.regionKey && goal.seriesKey == records.goal.seriesKey,
            )
        }.partition { it.goal.seriesKey == null }
        val sorted = series.sortedByDescending(GoalChoice::nearby)
        essentials + sorted.take(SERIES_TO_CHOOSE) + sorted.drop(SERIES_TO_CHOOSE).filter(GoalChoice::chosen)
    }
}

/** One goal at a time: `docs/ui_architecture.md` §6.6. */
@Composable
fun GoalsScreen(state: RecordsUiState, nearby: NearbyResults?, actions: RecordsActions) =
    RecordsPage(stringResource(R.string.goals_title), state, actions, state.records?.goal?.regionKey) { records ->
        val regions = remember(records, nearby, state.today) { goalChoices(records, nearby, state.today) }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = pageEnd()) {
            item("text") {
                Text(
                    stringResource(R.string.goals_text), Modifier.padding(horizontal = WildlifeSpacing.Screen),
                    style = AlbumTheme.type.body,
                )
            }
            for (choices in regions) {
                val regionKey = choices.first().goal.regionKey
                if (regions.size > 1) item(regionKey) { GroupHeader(regionName(regionKey), "") }
                items(choices, key = { "$regionKey-${it.goal.seriesKey}" }) { choice -> Choice(choice, actions) }
            }
        }
    }

@Composable
private fun Choice(choice: GoalChoice, actions: RecordsActions) {
    val goal = choice.goal
    ProgressLine(
        goal.series?.text() ?: stringResource(R.string.essentials),
        goal.entries.size - goal.missing.size, goal.entries.size,
        Modifier.selectable(choice.chosen, role = Role.RadioButton) { actions.onChooseGoal(goal) },
        checked = choice.chosen,
        note = if (choice.nearby == 0) null else pluralStringResource(R.plurals.goal_nearby, choice.nearby, choice.nearby),
    )
}

private const val SERIES_TO_CHOOSE = 7
