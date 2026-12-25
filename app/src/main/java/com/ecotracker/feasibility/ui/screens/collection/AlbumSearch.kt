package com.wildlife.feasibility.ui.screens.collection

import androidx.compose.runtime.Immutable
import java.text.Normalizer

/** A text prepared for finding part of it whatever its accents, capitals or `l·l`. */
internal class SearchText(val text: String) {
    /** For each folded letter, its position in [text]. */
    private val origin = ArrayList<Int>(text.length)

    val folded: String = buildString {
        text.forEachIndexed { position, char ->
            for (letter in char.folded()) {
                append(letter)
                origin += position
            }
        }
    }

    /** The best place where [query], already folded, is found. */
    fun find(query: String): SearchMatch? {
        if (query.isEmpty()) return null
        var best: SearchMatch? = null
        var at = folded.indexOf(query)
        while (at >= 0) {
            val startsWord = at == 0 || !folded[at - 1].isLetterOrDigit()
            val endsWord = folded.getOrNull(at + query.length)?.isLetterOrDigit() != true
            val closeness = when {
                startsWord && endsWord -> WHOLE_WORD
                at == 0 -> START
                startsWord -> WORD_START
                // One or two letters inside a word would find nearly everything.
                query.length > 2 -> INSIDE
                else -> null
            }
            if (closeness != null && closeness < (best?.closeness ?: Int.MAX_VALUE)) {
                best = SearchMatch(origin[at]..origin[at + query.length - 1], closeness)
            }
            at = folded.indexOf(query, at + 1)
        }
        return best
    }

    private fun Char.folded(): String = when (this) {
        in 'a'..'z' -> toString()
        '·' -> ""
        '’' -> "'"
        else -> Normalizer.normalize(toString(), Normalizer.Form.NFD)
            .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
            .lowercase()
    }
}

/** @param closeness lower is closer, from [WHOLE_WORD] to [INSIDE]. */
internal data class SearchMatch(val letters: IntRange, val closeness: Int)

/** One result. [letters] are the ones that match, in the name or else in [otherName]. */
@Immutable
data class SearchHit(
    val entry: AlbumEntry,
    val regionKey: String,
    /** The name that was found, when it is not the one on the card. */
    val otherName: String?,
    val letters: IntRange,
    /** Lower is closer. Of two that match equally, the name on the card comes before other names. */
    val distance: Int,
)

@Immutable
data class SearchResults(
    val series: List<SeriesProgress>,
    val found: List<SearchHit>,
    val toFind: List<SearchHit>,
    val otherRegions: List<SearchHit>,
) {
    val noneHere: Boolean get() = series.isEmpty() && found.isEmpty() && toFind.isEmpty()
}

/** Looks in the whole open album, whatever its page shows, and then in the others. */
internal fun searchAlbums(query: String, open: Album, albums: List<Album>): SearchResults {
    val text = SearchText(query.trim()).folded
    val (found, toFind) = open.find(text).partition { it.entry.found }
    val here = (found + toFind).mapTo(HashSet()) { it.entry.taxonId }
    val otherRegions = (albums - open)
        .flatMap { album -> album.find(text) }
        .filter { it.distance < INSIDE && it.entry.taxonId !in here }
        .sortedBy(SearchHit::distance)
        .distinctBy { it.entry.taxonId }
    return SearchResults(
        series = open.series.filter { progress ->
            listOf(progress.series.name.catalan, progress.series.name.english)
                .any { (SearchText(it).find(text)?.closeness ?: INSIDE) < INSIDE }
        }.take(2),
        found = found,
        toFind = toFind,
        otherRegions = otherRegions.take(if (here.isEmpty()) 6 else 3),
    )
}

private const val WHOLE_WORD = 0
private const val START = 2
private const val WORD_START = 4
private const val INSIDE = 6

/** Added when it is not the name on the card that matches. */
private const val OTHER_NAME = 1

private fun Album.find(query: String): List<SearchHit> = (entries + outside).mapNotNull { entry ->
    entry.searchName.find(query)
        ?.let { SearchHit(entry, regionKey, null, it.letters, it.closeness) }
        ?: entry.searchOtherNames
            .mapNotNull { name -> name.find(query)?.let { name.text to it } }
            .minByOrNull { (_, match) -> match.closeness }
            ?.let { (name, match) -> SearchHit(entry, regionKey, name, match.letters, OTHER_NAME + match.closeness) }
}.sortedWith(compareBy({ it.distance }, { it.entry.searchName.folded }))
