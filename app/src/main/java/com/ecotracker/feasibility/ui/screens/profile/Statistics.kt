package com.wildlife.feasibility.ui.screens.profile

import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.ui.screens.collection.GROUPS
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.Sighting
import com.wildlife.feasibility.ui.screens.records.bestFirst
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.sqrt

/** What the statistics page draws. Captive animals and those without a species are not counted. */
@Immutable
internal class Statistics(
    /** The species found by the end of each month, from the January of the first year until now. */
    val growth: List<Pair<YearMonth, Int>>,
    /** For each group of [GROUPS], the different species seen in each month, all years together. */
    val groups: List<Pair<Int, List<Int>>>,
    /** The species seen most and how many times. */
    val regulars: List<Pair<Sighting, Int>>,
)

internal fun statistics(records: Records, today: LocalDate): Statistics {
    val species = records.sightings.filter { it.card != null }.groupBy { it.card!!.taxonId }
    val dated = records.sightings.filter { it.card != null && it.day != null }
    val firsts = species.values.mapNotNull { own -> own.mapNotNull(Sighting::day).minOrNull() }.map(YearMonth::from).sorted()
    val growth = if (firsts.isEmpty()) emptyList() else {
        val new = firsts.groupingBy { it }.eachCount()
        var found = 0
        generateSequence(YearMonth.of(firsts.first().year, 1)) { it.plusMonths(1) }
            .takeWhile { it <= maxOf(firsts.last(), YearMonth.from(today)) }
            .map { month ->
                found += new[month] ?: 0
                month to found
            }.toList()
    }
    return Statistics(
        growth,
        groups = GROUPS.map { (group, name) ->
            val own = dated.filter { it.group == group }
            name to List(12) { month ->
                own.filter { it.day!!.monthValue == month + 1 }.distinctBy { it.card!!.taxonId }.size
            }
        },
        regulars = species.values.filter { it.size >= REGULAR_SIGHTINGS }
            .map { own -> own.bestFirst().first() to own.size }
            .sortedWith(compareByDescending<Pair<Sighting, Int>> { it.second }.thenByDescending { it.first.weight })
            .take(REGULARS),
    )
}

/** From 0, nothing, to 4, close to the [most]. The root keeps small numbers apart. */
internal fun heatStep(count: Int, most: Int): Int =
    if (count == 0) 0 else 1 + (3.99 * sqrt(count.toDouble() / most)).toInt()

/** The distance between the lines behind the chart: round, and never more than four lines. */
internal fun gridStep(most: Int): Int =
    generateSequence(10) { it * 10 }.flatMap { listOf(it / 2, it, it * 5 / 2) }.first { most / it <= 4 }

private const val REGULAR_SIGHTINGS = 3
private const val REGULARS = 3
