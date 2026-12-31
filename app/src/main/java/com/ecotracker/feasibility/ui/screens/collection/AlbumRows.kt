package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.runtime.Immutable
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.INVERTEBRATES

enum class FoundFilter { ALL, FOUND, TO_FIND }

enum class AlbumOrder { SERIES, NEWEST, MOST_SEEN, NAME }

/** What the page shows, from top to bottom. One row of cards is one item of the list. */
@Immutable
sealed interface AlbumRow {
    val key: String

    /** @param outside how many of the species under it are in no catalogue. */
    data class SeriesHeading(val progress: SeriesProgress, val outside: Int = 0) : AlbumRow {
        override val key get() = "series-${progress.series.key}"

        /** Of invertebrates, and with none in the catalogue of the region. */
        val isExtra: Boolean get() = progress.total == 0 && progress.series.group == INVERTEBRATES
    }

    /** Before the series that are not part of the catalogue: what is in them counts all the same. */
    data object ExtraSeriesNote : AlbumRow {
        override val key get() = "extra-note"
    }

    data object OutsideHeading : AlbumRow {
        override val key get() = "outside"
    }

    /** All that goes under [heading], as squares instead of cards. */
    data class Squares(val heading: AlbumRow, val entries: List<AlbumEntry>) : AlbumRow {
        override val key get() = "squares-${heading.key}"
    }

    /**
     * @param rest how many more the last space of the row stands for, or 0 when there is none.
     * @param closes true when the last space hides again what the user opened.
     */
    data class Cards(
        val section: String, val entries: List<AlbumEntry>, val rest: Int = 0, val closes: Boolean = false,
    ) : AlbumRow {
        override val key get() = "$section-${entries.firstOrNull()?.taxonId ?: "rest"}"
    }
}

/**
 * In series, each one shows all that was found, then only the spaces that complete the row, and one
 * that stands for the rest until the user opens it. Series with something found come first. What was
 * found outside the catalogue is in its series, after the others, or at the end when it has none.
 *
 * @param group null for all the animals.
 * @param rarities the levels to show, or none for all.
 * @param opened the keys of the series that show everything.
 * @param collapsed the keys of the series that show only their heading.
 * @param squares one row for each series with all its species. It ignores the order and what is opened or collapsed.
 */
internal fun albumRows(
    album: Album,
    group: String?,
    filter: FoundFilter,
    order: AlbumOrder,
    opened: Set<String>,
    columns: Int,
    collapsed: Set<String> = emptySet(),
    squares: Boolean = false,
    rarities: Set<EncounterRarity> = emptySet(),
): List<AlbumRow> {
    fun List<AlbumEntry>.shown() = filter {
        (group == null || it.card.group == group) && it.card.isOf(rarities) &&
            when (filter) {
                FoundFilter.ALL -> true
                FoundFilter.FOUND -> it.found
                FoundFilter.TO_FIND -> !it.found
            }
    }

    val byFinding = order == AlbumOrder.NEWEST || order == AlbumOrder.MOST_SEEN
    // What is still to find has no date and no sightings to sort by.
    if (!squares && order != AlbumOrder.SERIES && !(byFinding && filter == FoundFilter.TO_FIND)) {
        val entries = (album.entries + album.outside).shown()
        return when (order) {
            AlbumOrder.NEWEST -> entries.filter(AlbumEntry::found)
                .sortedWith(compareByDescending(nullsFirst()) { it.foundOn })
            AlbumOrder.MOST_SEEN -> entries.filter(AlbumEntry::found).sortedByDescending(AlbumEntry::sightings)
            else -> entries.sortedBy { it.searchName.folded }
        }.inRows("all", columns)
    }

    val (placed, loose) = album.outside.shown().partition { it.seriesKey != null }
    val outside = placed.groupBy { it.seriesKey }
    val series = (album.series + album.seriesOutside)
        .filter { group == null || it.series.group == group }
        .let { all -> if (filter == FoundFilter.TO_FIND) all else all.sortedBy { it.found == 0 && it.series.key !in outside } }
        .flatMap { progress ->
            val (own, missing) = progress.entries.shown().partition(AlbumEntry::found)
            val others = outside[progress.series.key].orEmpty()
            val found = own + others
            if (found.isEmpty() && missing.isEmpty()) return@flatMap emptyList()
            val heading = AlbumRow.SeriesHeading(progress, others.size)
            if (squares) return@flatMap listOf(AlbumRow.Squares(heading, found + missing))
            if (progress.series.key in collapsed) return@flatMap listOf(heading)
            val spaces = spacesShown(found.size, missing.size, columns, rows = if (filter == FoundFilter.TO_FIND) 2 else 1)
            val open = progress.series.key in opened
            val shown = if (open) missing.size else spaces
            listOf(heading) +
                (found + missing.take(shown)).inRows(progress.series.key, columns, missing.size - shown, closes = open && spaces < missing.size)
        }
        .let { rows ->
            val first = rows.indexOfFirst { ((it as? AlbumRow.Squares)?.heading ?: it).let { row -> row is AlbumRow.SeriesHeading && row.isExtra } }
            if (first < 0) rows else rows.take(first) + AlbumRow.ExtraSeriesNote + rows.drop(first)
        }
    if (loose.isEmpty()) return series
    if (squares) return series + AlbumRow.Squares(AlbumRow.OutsideHeading, loose)
    return series + AlbumRow.OutsideHeading + loose.inRows("outside", columns)
}

/** Enough spaces to complete the row, or [rows] new ones. The last of them stands for the rest. */
private fun spacesShown(found: Int, missing: Int, columns: Int, rows: Int): Int {
    val used = found % columns
    val room = if (used == 0) columns * rows else columns - used
    return if (missing <= room) missing else room - 1
}

private fun List<AlbumEntry>.inRows(section: String, columns: Int, rest: Int = 0, closes: Boolean = false): List<AlbumRow> {
    val cells: List<AlbumEntry?> = if (rest > 0 || closes) this + null else this
    return cells.chunked(columns) { AlbumRow.Cards(section, it.filterNotNull(), if (null in it) rest else 0, closes && null in it) }
}
