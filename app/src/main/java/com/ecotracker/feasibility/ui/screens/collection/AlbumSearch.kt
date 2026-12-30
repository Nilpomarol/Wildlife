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

    /** The best place where [query], already folded, is found: all together, or else word by word in any order. */
    fun find(query: String): SearchMatch? = findTogether(query) ?: query.words().takeIf { it.size > 1 }
        ?.map { word -> findTogether(word)?.takeIf { it.closeness < INSIDE } ?: return null }
        ?.let { found -> SearchMatch(found.flatMap(SearchMatch::letters).distinct(), WORDS) }

    /** Every word of [query] begins one of these, with one wrong letter at most in the long ones. */
    fun guess(query: String): SearchMatch? {
        val letters = query.words().map { word ->
            words.firstOrNull { if (word.length < SHORTEST_GUESS) it.value.startsWith(word) else it.value.startsNearly(word) } ?: return null
        }
        if (letters.isEmpty()) return null
        return SearchMatch(letters.map { origin[it.range.first]..origin[it.range.last] }.distinct(), GUESS)
    }

    private val words by lazy { WORD.findAll(folded).toList() }

    private fun findTogether(query: String): SearchMatch? {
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
                best = SearchMatch(listOf(origin[at]..origin[at + query.length - 1]), closeness)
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

/** @param closeness lower is closer, from [WHOLE_WORD] to [GUESS]. */
internal data class SearchMatch(val letters: List<IntRange>, val closeness: Int)

private val WORD = Regex("[\\p{L}\\p{N}]+")

private fun String.words() = split(' ').filter(String::isNotEmpty)

/** Whether this begins like [query] with one letter that is wrong, missing, repeated or in the place of the next. */
private fun String.startsNearly(query: String): Boolean {
    val at = query.indices.firstOrNull { getOrNull(it) != query[it] } ?: return true
    val rest = query.substring(at + 1)
    return startsWith(rest, at) || startsWith(rest, at + 1) || startsWith(query.substring(at), at + 1) ||
        (rest.isNotEmpty() && getOrNull(at) == rest[0] && getOrNull(at + 1) == query[at] && startsWith(rest.substring(1), at + 2))
}

/** One result. [letters] are the ones that match, in the name or else in [otherName]. */
@Immutable
data class SearchHit(
    val entry: AlbumEntry,
    val regionKey: String,
    /** The name that was found, when it is not the one on the card. */
    val otherName: String?,
    val letters: List<IntRange>,
    /** Lower is closer. Of two that match equally, the name on the card comes before other names. */
    val distance: Int,
    /** The regions that have it in their catalogue, only in a search of all of them. */
    val inCatalogues: List<String> = emptyList(),
)

@Immutable
data class SearchResults(
    val series: List<SeriesProgress>,
    val found: List<SearchHit>,
    val toFind: List<SearchHit>,
    val otherRegions: List<SearchHit>,
    /** There are more of [otherRegions], or something that only a search of every region finds. */
    val moreElsewhere: Boolean = false,
    /** The regions with that name, only in a search of all of them. */
    val regions: List<Album> = emptyList(),
    /** Nothing has that name: these are the ones that look like it. */
    val guessed: Boolean = false,
) {
    val noneHere: Boolean get() = series.isEmpty() && found.isEmpty() && toFind.isEmpty() && regions.isEmpty()
    val nothing: Boolean get() = noneHere && otherRegions.isEmpty()
}

/**
 * What the page shows for a text: `docs/style.md` §10.11.
 *
 * @param here null to look in every region.
 * @param regionNames what each region is called.
 */
internal fun search(query: String, here: Album?, albums: List<Album>, regionNames: Map<String, String>): SearchResults {
    val exact = if (here != null) searchAlbums(query, here, albums)
    else searchEverywhere(query, albums).copy(regions = albums.filter { startsWord(regionNames[it.regionKey].orEmpty(), query) })
    if (!exact.nothing) return exact
    if (here == null) return searchEverywhere(query, albums, guess = true).copy(guessed = true)
    val everywhere = search(query, null, albums, regionNames)
    return if (!everywhere.nothing && !everywhere.guessed) exact.copy(moreElsewhere = true)
    else searchAlbums(query, here, albums, guess = true).copy(guessed = true)
}

/** Looks in the whole open album, whatever its page shows, and then in the others. */
internal fun searchAlbums(query: String, open: Album, albums: List<Album>, guess: Boolean = false): SearchResults {
    val text = SearchText(query.trim()).folded
    val (found, toFind) = open.find(text, guess).partition { it.entry.found }
    val here = (found + toFind).mapTo(HashSet()) { it.entry.taxonId }
    val otherRegions = (albums - open)
        .flatMap { album -> album.find(text, guess) }
        .filter { (guess || it.distance < INSIDE) && it.entry.taxonId !in here }
        .sortedBy(SearchHit::distance)
        .distinctBy { it.entry.taxonId }
    val shown = if (here.isEmpty()) 6 else 3
    return SearchResults(
        series = open.series.filter { progress ->
            listOf(progress.series.name.catalan, progress.series.name.english)
                .any { startsWord(it, query) }
        }.take(2),
        found = found,
        toFind = toFind,
        otherRegions = otherRegions.take(shown),
        moreElsewhere = otherRegions.size > shown,
    )
}

/** Looks in every album. Each species comes once, with the regions that have it in their catalogue. */
internal fun searchEverywhere(query: String, albums: List<Album>, guess: Boolean = false): SearchResults {
    val text = SearchText(query.trim()).folded
    val (found, toFind) = albums.flatMap { it.find(text, guess) }.groupBy { it.entry.taxonId }.values
        .map { hits ->
            hits.minWith(compareBy({ !it.entry.found }, { it.entry.card.number == null }, SearchHit::distance))
                .copy(inCatalogues = hits.filter { it.entry.card.number != null }.map(SearchHit::regionKey))
        }
        .sortedWith(compareBy({ it.distance }, { it.entry.searchName.folded }))
        .partition { it.entry.found }
    return SearchResults(emptyList(), found, toFind, emptyList())
}

/** The species of [taxa] that are still in some album, in the same order, and of the open one if it has them. */
internal fun recentHits(taxa: List<Long>, open: Album, albums: List<Album>): List<SearchHit> {
    val all = listOf(open) + (albums - open)
    return taxa.mapNotNull { taxonId ->
        all.firstNotNullOfOrNull { album ->
            (album.entries + album.outside).firstOrNull { it.taxonId == taxonId }?.let { SearchHit(it, album.regionKey, null, emptyList(), WHOLE_WORD) }
        }
    }
}

/** Whether a name, such as the one of a region, has a word that begins like this. */
internal fun startsWord(name: String, query: String) =
    (SearchText(name).find(SearchText(query.trim()).folded)?.closeness ?: INSIDE) < INSIDE

private const val WHOLE_WORD = 0
private const val START = 2
private const val WORD_START = 4
/** All the words, but not together. */
private const val WORDS = 6
private const val INSIDE = 8
private const val GUESS = 10

/** With fewer letters, a wrong one would find nearly everything. */
private const val SHORTEST_GUESS = 4

/** Added when it is not the name on the card that matches. */
private const val OTHER_NAME = 1

private fun Album.find(query: String, guess: Boolean): List<SearchHit> {
    fun SearchText.match() = if (guess) guess(query) else find(query)
    return (entries + outside).mapNotNull { entry ->
        entry.searchName.match()
            ?.let { SearchHit(entry, regionKey, null, it.letters, it.closeness) }
            ?: entry.searchOtherNames
                .mapNotNull { name -> name.match()?.let { name.text to it } }
                .minByOrNull { (_, match) -> match.closeness }
                ?.let { (name, match) -> SearchHit(entry, regionKey, name, match.letters, OTHER_NAME + match.closeness) }
    }.sortedWith(compareBy({ it.distance }, { it.entry.searchName.folded }))
}
