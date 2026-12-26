package com.wildlife.feasibility.game

import com.wildlife.feasibility.NearbyCachePolicy.distanceKm
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.hasExactPlace
import com.wildlife.feasibility.data.placeKey
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/** Where the user usually is. It is calculated on the phone, and never stored or sent. */
data class Home(val latitude: Double, val longitude: Double)

/**
 * Everything recorded in one visit to a place, or on consecutive days away from home. It is
 * calculated each time and never stored: `docs/ui_architecture.md` §6.1.
 *
 * @param sightings the oldest first, and never empty. Captive and unidentified animals are here too.
 */
class Outing(val sightings: List<Observation>, val away: Boolean) {
    val firstDay: LocalDate = sightings.minOf { it.day!! }
    val lastDay: LocalDate = sightings.maxOf { it.day!! }

    /** Away from home for two days or more. */
    val isTrip: Boolean get() = away && lastDay > firstDay
}

/**
 * The area with sightings in the most different months, or null while no area has [HOME_MONTHS].
 * The same month of two years counts twice. Ties go to the area with more sightings.
 */
fun findHome(observations: List<Observation>): Home? {
    // About 1 km. Comparing every sighting with every other would be slow for large collections.
    val spots = observations.filter { it.day != null && it.hasExactPlace }.groupBy { it.placeKey() }.values
        .map { here ->
            Spot(here.first().latitude!!, here.first().longitude!!, here.size, here.mapTo(HashSet()) { YearMonth.from(it.day) })
        }
    return spots
        .map { center -> center to spots.filter { it.isWithinKm(HOME_RADIUS_KM, center.latitude, center.longitude) } }
        .map { (center, area) -> Triple(center, area.flatMapTo(HashSet(), Spot::months).size, area.sumOf(Spot::sightings)) }
        .filter { (_, months) -> months >= HOME_MONTHS }
        .maxWithOrNull(compareBy({ it.second }, { it.third }))
        ?.let { (center) -> Home(center.latitude, center.longitude) }
}

private class Spot(val latitude: Double, val longitude: Double, val sightings: Int, val months: Set<YearMonth>) {
    fun isWithinKm(km: Double, toLatitude: Double, toLongitude: Double): Boolean =
        // One degree of latitude is 111 km. This quick check avoids most of the slow ones.
        Math.abs(latitude - toLatitude) * 111 <= km + 1 &&
            distanceKm(latitude, longitude, toLatitude, toLongitude) <= km
}

/** The user's outings, the newest first. Sightings without a date are in none. */
fun findOutings(observations: List<Observation>, home: Home?): List<Outing> {
    val (placed, hidden) = observations.filter { it.day != null }
        .sortedWith(OLDEST_FIRST)
        .partition { it.hasExactPlace }
    val (near, away) = if (home != null) placed.partition { it.kmTo(home) <= NEAR_HOME_KM } else {
        trips(placed, emptyMap()).partition { !it.isJourney() }.let { (days, journeys) -> days.flatten() to journeys.flatten() }
    }
    val nearByDay = near.groupBy { it.day!! }
    val outings = nearByDay.values.flatMap(::visits).map { Outing(it, away = false) } +
        trips(away, nearByDay).map { Outing(it, away = true) }
    return withHidden(outings, hidden, home).sortedByDescending { it.sightings.last().day }
}

/** Sightings of one day, with each within [VISIT_KM] of another of the same visit. */
private fun visits(day: List<Observation>): List<List<Observation>> {
    val left = day.toMutableList()
    return buildList {
        while (left.isNotEmpty()) {
            val visit = mutableListOf(left.removeAt(0))
            var next = 0
            while (next < visit.size) {
                val from = visit[next++]
                val close = left.filter { it.kmTo(from) <= VISIT_KM }
                visit += close
                left -= close.toSet()
            }
            add(day.filter(visit.toSet()::contains))
        }
    }
}

private fun trips(away: List<Observation>, nearByDay: Map<LocalDate, List<Observation>>): List<List<Observation>> =
    away.fold(mutableListOf<MutableList<Observation>>()) { trips, sighting ->
        val previous = trips.lastOrNull()?.last()
        if (previous != null && continues(previous, sighting, nearByDay)) trips.last() += sighting
        else trips += mutableListOf(sighting)
        trips
    }

/** Without a home, a trip is recognised because its days have places far from each other. */
private fun List<Observation>.isJourney(): Boolean {
    if (first().day == last().day) return false
    val spots = distinctBy { it.placeKey() }
    return spots.any { from -> spots.any { it.kmTo(from) > NEAR_HOME_KM } }
}

private fun continues(from: Observation, to: Observation, nearByDay: Map<LocalDate, List<Observation>>): Boolean {
    val days = ChronoUnit.DAYS.between(from.day, to.day)
    if (days > TRIP_GAP_DAYS) return false
    return (0..days).none { offset ->
        nearByDay[from.day!!.plusDays(offset)].orEmpty().any { from.isBefore(it) && it.isBefore(to) }
    }
}

/** False on the same day when a time is missing, because nobody knows which came first. */
private fun Observation.isBefore(other: Observation): Boolean {
    if (day != other.day) return day!! < other.day!!
    return observedAtMs != null && other.observedAtMs != null && observedAtMs < other.observedAtMs
}

/**
 * Adds the sightings whose place is approximate or private to the outing of their day: the closest
 * to the approximate place, or else the one with most sightings. They never join or split others.
 */
private fun withHidden(outings: List<Outing>, hidden: List<Observation>, home: Home?): List<Outing> {
    val (joining, alone) = hidden.map { sighting ->
        val sameDay = outings.filter { sighting.day!! in it.firstDay..it.lastDay }
        sighting to if (sighting.latitude == null || sighting.longitude == null) sameDay.maxByOrNull { it.sightings.size }
        else sameDay.minByOrNull { outing -> outing.sightings.minOf { it.kmTo(sighting) } }
    }.partition { it.second != null }
    val added = joining.groupBy({ it.second }, { it.first })
    return outings.map { outing ->
        added[outing]?.let { Outing((outing.sightings + it).sortedWith(OLDEST_FIRST), outing.away) } ?: outing
    } + alone.map { it.first }.groupBy { it.day }.values.map { day ->
        Outing(day, away = home != null && day.any { it.latitude != null && it.longitude != null && it.kmTo(home) > NEAR_HOME_KM })
    }
}

/**
 * One or two names for an outing: its towns, or else its districts, regions or countries, whichever
 * is the first with only one or two. A trip across more countries has them all. Empty when the phone
 * knows none.
 */
fun outingPlaces(outing: Outing, names: Map<String, PlaceName>, hiddenFromMap: Set<String> = emptySet()): List<String> {
    val known = outing.sightings.mapNotNull { names[it.placeKey(hiddenFromMap)] }.filter { it.label != null }
    val levels = listOf(PlaceName::locality, PlaceName::district, PlaceName::region, PlaceName::country)
    return levels.firstNotNullOfOrNull { level ->
        val values = known.mapNotNull(level)
        // The phone writes one place in more than one way, such as "Kotor" and "KOTOR".
        val distinct = values.groupBy(String::lowercase).values.sortedByDescending { it.size }.map { it.first() }
        // A spot in the open country has no town. That does not matter if most have one.
        distinct.takeIf { values.size * 2 > known.size && (it.size <= 2 || level == PlaceName::country) }
    }.orEmpty()
}

internal val Observation.day: LocalDate? get() = observedOn?.let(LocalDate::parse)

private fun Observation.kmTo(home: Home) = distanceKm(latitude!!, longitude!!, home.latitude, home.longitude)

private fun Observation.kmTo(other: Observation) =
    distanceKm(latitude!!, longitude!!, other.latitude!!, other.longitude!!)

/** Without a time, at the end of its day. */
internal val OLDEST_FIRST =
    compareBy<Observation>({ it.day }, { it.observedAtMs ?: Long.MAX_VALUE }, { it.id })

private const val HOME_RADIUS_KM = 25.0
private const val HOME_MONTHS = 3
private const val NEAR_HOME_KM = 50.0
private const val VISIT_KM = 10.0
private const val TRIP_GAP_DAYS = 2L
