package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.runtime.Immutable

enum class FoundFilter { ALL, FOUND, TO_FIND }

enum class AlbumOrder { SERIES, NEWEST, MOST_SEEN, NAME }

/** What the page shows, from top to bottom. One row of cards is one item of the list. */
@Immutable
sealed interface AlbumRow {
    val key: String

    data class SeriesHeading(val progress: SeriesProgress) : AlbumRow {
        override val key get() = "series-${progress.series.key}"
    }

    data class OutsideHeading(val count: Int) : AlbumRow {
        override val key get() = "outside"
    }

    /** @param rest how many more the last space of the row stands for, or 0 when there is none. */
    data class Cards(val section: String, val entries: List<AlbumEntry>, val rest: Int = 0) : AlbumRow {
        override val key get() = "$section-${entries.firstOrNull()?.taxonId ?: "rest"}"
    }
}

/**
 * In series, each one shows all that was found, then only the spaces that complete the row, and one
 * that stands for the rest until the user opens it. Series with something found come first.
 *
 * @param group null for all the animals.
 * @param opened the keys of the series that show everything.
 */
internal fun albumRows(
    album: Album,
    group: String?,
    filter: FoundFilter,
    order: AlbumOrder,
    opened: Set<String>,
    columns: Int,
): List<AlbumRow> {
    fun List<AlbumEntry>.shown() = filter {
        (group == null || it.card.group == group) &&
            when (filter) {
                FoundFilter.ALL -> true
                FoundFilter.FOUND -> it.found
                FoundFilter.TO_FIND -> !it.found
            }
    }

    val byFinding = order == AlbumOrder.NEWEST || order == AlbumOrder.MOST_SEEN
    // What is still to find has no date and no sightings to sort by.
    if (order != AlbumOrder.SERIES && !(byFinding && filter == FoundFilter.TO_FIND)) {
        val entries = album.entries.shown()
        return when (order) {
            AlbumOrder.NEWEST -> entries.filter(AlbumEntry::found)
                .sortedWith(compareByDescending(nullsFirst()) { it.foundOn })
            AlbumOrder.MOST_SEEN -> entries.filter(AlbumEntry::found).sortedByDescending(AlbumEntry::sightings)
            else -> entries.sortedBy { it.searchName.folded }
        }.inRows("all", columns)
    }

    val series = album.series
        .filter { group == null || it.series.group == group }
        .let { all -> if (filter == FoundFilter.TO_FIND) all else all.sortedBy { it.found == 0 } }
        .flatMap { progress ->
            val (found, missing) = progress.entries.shown().partition(AlbumEntry::found)
            if (found.isEmpty() && missing.isEmpty()) return@flatMap emptyList()
            val shown = if (progress.series.key in opened) missing.size else {
                spacesShown(found.size, missing.size, columns, rows = if (filter == FoundFilter.TO_FIND) 2 else 1)
            }
            listOf(AlbumRow.SeriesHeading(progress)) +
                (found + missing.take(shown)).inRows(progress.series.key, columns, missing.size - shown)
        }
    val outside = album.outside.shown()
    if (outside.isEmpty()) return series
    return series + AlbumRow.OutsideHeading(outside.size) + outside.inRows("outside", columns)
}

/** Enough spaces to complete the row, or [rows] new ones. The last of them stands for the rest. */
private fun spacesShown(found: Int, missing: Int, columns: Int, rows: Int): Int {
    val used = found % columns
    val room = if (used == 0) columns * rows else columns - used
    return if (missing <= room) missing else room - 1
}

private fun List<AlbumEntry>.inRows(section: String, columns: Int, rest: Int = 0): List<AlbumRow> {
    val cells: List<AlbumEntry?> = if (rest > 0) this + null else this
    return cells.chunked(columns) { AlbumRow.Cards(section, it.filterNotNull(), if (null in it) rest else 0) }
}
