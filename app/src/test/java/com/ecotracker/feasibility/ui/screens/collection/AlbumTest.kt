package com.wildlife.feasibility.ui.screens.collection

import com.wildlife.feasibility.EncounterRarity
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.AlbumSeries
import com.wildlife.feasibility.CatalogueText
import com.wildlife.feasibility.data.Lineage
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.SpeciesCardModel
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AlbumTest {
    // What an album holds, with the real catalogue.

    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()

    private fun snapshot(vararg observations: Observation) =
        Snapshot(null, observations.toList(), content, calculateProgress(observations.toList(), content))

    private fun album(region: String, vararg observations: Observation) =
        albums(snapshot(*observations), catalogue).first { it.regionKey == region }

    @Test
    fun `a sighting counts only in the region where it was made`() {
        val seen = testObservation(1, ROBIN, SPAIN)
        assertEquals(1, album("mediterranean_europe", seen).found)
        assertEquals(0, album("east_africa", seen).found)
    }

    @Test
    fun `captive animals and sightings without a species are not cards`() {
        val album = album(
            "mediterranean_europe",
            testObservation(1, ROBIN, SPAIN).copy(captive = true),
            testObservation(2, UNLISTED, SPAIN).copy(captive = true),
            testObservation(3, null, SPAIN).copy(taxonId = 3, taxonRank = "class"),
        )
        assertEquals(0, album.found)
        assertTrue(album.outside.isEmpty())
    }

    @Test
    fun `species outside the catalogue have no number and change no total`() {
        val album = album(
            "mediterranean_europe",
            testObservation(1, UNLISTED, SPAIN).copy(commonName = null, scientificName = "Helix aspersa"),
        )
        assertEquals(0 to 798, album.found to album.total)
        val card = album.outside.single().card
        assertNull(card.number)
        assertTrue(card.found && card.nameIsScientific)
        assertEquals("Helix aspersa", card.name)
    }

    @Test
    fun `species of a region without an album are in no album`() =
        assertEquals(0, albums(snapshot(testObservation(1, ROBIN, AUSTRALIA)), catalogue).sumOf { it.found + it.outside.size })

    @Test
    fun `the card has the newest confirmed photo and the day it was found`() {
        val entry = album(
            "mediterranean_europe",
            testObservation(3, ROBIN, SPAIN).copy(qualityGrade = "needs_id", photoUrl = "new.jpg", observedOn = "2026-03-01"),
            testObservation(2, ROBIN, SPAIN).copy(photoUrl = "confirmed.jpg", observedOn = "2025-03-01"),
            testObservation(1, ROBIN, SPAIN).copy(photoUrl = "first.jpg", observedOn = "2024-03-01"),
        ).entries.single(AlbumEntry::found)
        assertEquals("confirmed.jpg", entry.card.photoUrl)
        assertEquals(LocalDate.of(2024, 3, 1), entry.foundOn)
        assertEquals(3, entry.sightings)
    }

    @Test
    fun `species outside the catalogue go to the series of their family, order or class`() {
        fun series(iconicTaxon: String, taxonClass: String, order: String?, family: String?, id: Long = UNLISTED): String? {
            val seen = snapshot(testObservation(1, id, SPAIN).copy(iconicTaxon = iconicTaxon, scientificName = "Unlisted one"))
            val lineages = mapOf(id to Lineage(id, taxonClass, order, family))
            return albums(seen.copy(lineages = lineages), catalogue).first { it.regionKey == "mediterranean_europe" }.outside.single().seriesKey
        }
        assertEquals("a seal is no carnivore here", "cete", series("Mammalia", "Mammalia", "Carnivora", "Phocidae"))
        assertEquals("carn", series("Mammalia", "Mammalia", "Carnivora", "Herpestidae"))
        assertEquals("avx", series("Aves", "Aves", "Sphenisciformes", "Spheniscidae"))
        assertEquals("libe", series("Insecta", "Insecta", "Odonata", "Libellulidae"))
        assertEquals("inse", series("Insecta", "Insecta", "Hemiptera", "Cicadidae"))
        assertEquals("aran", series("Arachnida", "Arachnida", "Araneae", "Araneidae"))
        assertEquals("iNaturalist only says that a crab is an animal", "crus", series("Animalia", "Malacostraca", "Decapoda", "Carcinidae"))
        assertEquals("nor of a shark", "alta", series("Animalia", "Chondrichthyes", "Carcharhiniformes", "Carcharhinidae"))
        assertNull("a plant has none", series("Plantae", "", null, null))
        assertEquals("another catalogue has the lion", "carn", series("Mammalia", "", null, null, id = LION))
        assertNull("until its family is known", album("mediterranean_europe", testObservation(1, UNLISTED, SPAIN).copy(iconicTaxon = "Aves")).outside.single().seriesKey)
    }

    @Test
    fun `squares show every species of a series, whatever the order and what is collapsed`() {
        val album = small(ducks, listOf(entry(19, "ducks", found = true), entry(20, "ducks", found = true).copy(seriesKey = null)))
        assertEquals(
            listOf("series-ducks: 4 6 19 1 2 3 5 7 8 9", "outside: 20"),
            rows(album, order = AlbumOrder.NAME, collapsed = setOf("ducks"), squares = true),
        )
        assertEquals(listOf("series-ducks: 1 2 3 5 7 8 9"), rows(album, filter = FoundFilter.TO_FIND, squares = true))
    }

    @Test
    fun `only the chosen levels of rarity are shown, together with the other filters`() {
        val levels = listOf(EncounterRarity.COMMON, EncounterRarity.RARE, EncounterRarity.VERY_RARE, EncounterRarity.UNKNOWN)
        // 4 has no reviewed level and 6 is rare.
        val leveled = ducks.mapIndexed { i, duck -> duck.copy(card = duck.card.copy(rarity = levels[i % 4])) }
        val album = small(leveled + owls, listOf(entry(19, "ducks", found = true)))
        val rare = setOf(EncounterRarity.RARE)
        assertEquals("nothing chosen is everything", rows(album), rows(album, rarities = emptySet()))
        assertEquals(listOf("ducks", "6 2"), rows(album, rarities = rare))
        assertEquals(listOf("ducks", "2"), rows(album, rarities = rare, filter = FoundFilter.TO_FIND))
        assertEquals(listOf("series-ducks: 6 2 3 7"), rows(album, rarities = rare + EncounterRarity.VERY_RARE, squares = true))
        assertEquals(2, album.count("birds", FoundFilter.ALL, rare))
        assertEquals(1, album.count(null, FoundFilter.FOUND, rare))
    }

    @Test
    fun `invertebrates have series of their own and count for the landscape but not in the total`() {
        val seen = listOf(1L to "Lepidoptera", 2L to "Odonata", 3L to "Lepidoptera").map { (i, order) ->
            testObservation(i, UNLISTED + i, SPAIN).copy(iconicTaxon = "Insecta") to Lineage(UNLISTED + i, "Insecta", order, null)
        }
        val poppy = testObservation(4, UNLISTED, SPAIN).copy(iconicTaxon = "Plantae")
        val snapshot = snapshot(testObservation(5, ROBIN, SPAIN), poppy, *seen.map { it.first }.toTypedArray())
            .copy(lineages = seen.associate { it.second.taxonId to it.second })
        val album = albums(snapshot, catalogue).first { it.regionKey == "mediterranean_europe" }
        assertEquals(listOf(1, 798, 3, 4), listOf(album.found, album.total, album.invertebrates, album.inLandscape))
        assertEquals("only the plant says so", listOf(UNLISTED), album.outside.filter { it.card.isOutside }.map { it.taxonId })
        assertEquals(listOf(3, 3, 0), FoundFilter.entries.map { album.count("invertebrates", it) })
        assertEquals("not in the count of the catalogue", 798, album.count(null, FoundFilter.ALL))

        val group = albumRows(album, "invertebrates", FoundFilter.ALL, AlbumOrder.SERIES, emptySet(), 3)
        assertEquals(listOf("extra-note", "series-papa", "series-libe"), group.filter { it !is AlbumRow.Cards }.map(AlbumRow::key))
        assertEquals(listOf(2, 1), group.filterIsInstance<AlbumRow.SeriesHeading>().map { it.outside })
        val squares = albumRows(album, null, FoundFilter.FOUND, AlbumOrder.SERIES, emptySet(), 3, squares = true)
        assertEquals(listOf("squares-series-tord", "extra-note", "squares-series-papa", "squares-series-libe", "squares-outside"), squares.map(AlbumRow::key))
        assertTrue("nothing to find", albumRows(album, "invertebrates", FoundFilter.TO_FIND, AlbumOrder.SERIES, emptySet(), 3).isEmpty())
    }

    @Test
    fun `a series of nothing in the catalogue has its own heading`() {
        val penguin = entry(19, "ducks", found = true).copy(seriesKey = "penguins")
        val penguins = SeriesProgress(AlbumSeries("penguins", "birds", CatalogueText("Pingüins", "Penguins")), emptyList())
        val album = small(ducks + owls, listOf(penguin)).copy(seriesOutside = listOf(penguins))
        assertEquals(listOf("ducks", "4 6 +7", "penguins", "19", "owls", "10 11 +7"), rows(album))
        assertEquals(listOf("ducks", "4 6 +7", "penguins", "owls", "10 11 +7"), rows(album, collapsed = setOf("penguins")))
        assertEquals("the series the user closed", listOf("ducks", "penguins", "19", "owls"), rows(album, collapsed = setOf("ducks", "owls")))
    }

    // What the page shows, with a small album.

    private fun entry(id: Int, series: String, found: Boolean = false, name: String = "Animal $id", sightings: Int = 1) =
        AlbumEntry(
            SpeciesCardModel(id.toLong(), name, if (series == "bats") "mammals" else "birds", id, found),
            "Species $id", seriesKey = series, sightings = if (found) sightings else 0,
            foundOn = LocalDate.of(2026, 1, id).takeIf { found },
        )

    private fun small(entries: List<AlbumEntry>, outside: List<AlbumEntry> = emptyList()) = Album(
        "mediterranean_europe", entries, outside,
        entries.groupBy { it.seriesKey!! }.map { (key, own) ->
            SeriesProgress(AlbumSeries(key, own.first().card.group, CatalogueText("Sèrie $key", "Series $key")), own)
        },
        emptyList(), emptyList(),
    )

    private fun rows(
        album: Album, group: String? = null, filter: FoundFilter = FoundFilter.ALL,
        order: AlbumOrder = AlbumOrder.SERIES, opened: Set<String> = emptySet(), columns: Int = 3,
        collapsed: Set<String> = emptySet(), squares: Boolean = false, rarities: Set<EncounterRarity> = emptySet(),
    ) = albumRows(album, group, filter, order, opened, columns, collapsed, squares, rarities).map { row ->
        when (row) {
            is AlbumRow.SeriesHeading -> row.progress.series.key
            is AlbumRow.OutsideHeading -> "outside"
            is AlbumRow.ExtraSeriesNote -> "note"
            is AlbumRow.Squares -> "${row.heading.key}: ${row.entries.joinToString(" ") { it.taxonId.toString() }}"
            is AlbumRow.Cards -> row.entries.map { it.taxonId.toString() }
                .plus(listOfNotNull(row.rest.takeIf { it > 0 }?.let { "+$it" }, "less".takeIf { row.closes })).joinToString(" ")
        }
    }

    private val ducks = (1..9).map { entry(it, "ducks", found = it == 4 || it == 6) }
    private val owls = (10..18).map { entry(it, "owls") }

    @Test
    fun `a series shows what was found and only the spaces that complete the row`() {
        assertEquals(listOf("ducks", "4 6 +7"), rows(small(ducks)))
        assertEquals(listOf("owls", "10 11 +7"), rows(small(owls)))
        assertEquals("one column, for very large text", listOf("ducks", "4", "6", "+7"), rows(small(ducks), columns = 1))
        assertEquals("nothing is hidden when it fits", listOf("ducks", "4 6 1"), rows(small(listOf(ducks[0], ducks[3], ducks[5]))))
        assertEquals(listOf("ducks", "4 6 1", "2 3 5", "7 8 9", "less"), rows(small(ducks), opened = setOf("ducks")))
    }

    @Test
    fun `series with something found come first, except when looking for the missing ones`() {
        val album = small(owls + ducks)
        assertEquals(listOf("ducks", "owls"), rows(album).filter { !it.contains(' ') })
        assertEquals(
            listOf("owls", "10 11 12", "13 14 +4", "ducks", "1 2 3", "5 7 +2"),
            rows(album, filter = FoundFilter.TO_FIND),
        )
        assertEquals(listOf("ducks", "4 6"), rows(album, filter = FoundFilter.FOUND))
    }

    @Test
    fun `groups, orders and species without a number`() {
        val bats = listOf(entry(20, "bats", found = true, name = "Àvia", sightings = 9))
        val album = small(ducks + bats, outside = listOf(entry(30, "none", found = true).copy(seriesKey = null)))
        assertEquals(listOf("bats", "20"), rows(album, group = "mammals"))
        assertEquals(listOf("30 20 6", "4"), rows(album, order = AlbumOrder.NEWEST))
        assertEquals("20", rows(album, order = AlbumOrder.MOST_SEEN).first().substringBefore(' '))
        assertEquals("1", rows(album, order = AlbumOrder.NAME).first().substringBefore(' '))
        assertEquals("outside", rows(album).dropLast(1).last())
        val placed = album.copy(outside = album.outside.map { it.copy(seriesKey = "ducks") })
        assertEquals("in its series, which counts the same", listOf("ducks", "4 6 30", "1 2 +5"), rows(placed, group = "birds"))
        assertTrue("what is missing has no date", "ducks" in rows(album, filter = FoundFilter.TO_FIND, order = AlbumOrder.NEWEST))
        assertTrue(rows(small(owls), filter = FoundFilter.FOUND).isEmpty())
    }

    @Test
    fun `every row has a key of its own`() {
        val album = album("mediterranean_europe", testObservation(1, ROBIN, SPAIN), testObservation(2, UNLISTED, SPAIN))
        for (order in AlbumOrder.entries) for (columns in 1..3) {
            val keys = albumRows(album, null, FoundFilter.ALL, order, setOf("tord"), columns).map(AlbumRow::key)
            assertEquals(keys.size, keys.toSet().size)
        }
    }

    // Search, with the real names.

    private val all = albums(snapshot(testObservation(1, ROBIN, SPAIN)), catalogue)
    private val open = all.first { it.regionKey == "mediterranean_europe" }

    private fun names(hits: List<SearchHit>) = hits.map { it.entry.card.name }

    @Test
    fun `search ignores accents and capitals and puts found species apart`() {
        val results = searchAlbums("ANEC coll", open, all)
        assertEquals("Ànec collverd", names(results.toFind).first())
        assertEquals(listOf("Pit-roig"), names(searchAlbums("pit-roig", open, all).found))
        assertEquals(listOf(0..3), searchAlbums("ànec", open, all).toFind.first().letters)
    }

    @Test
    fun `search finds English and scientific names and says which one it was`() {
        val english = searchAlbums("european robin", open, all).found.single()
        assertEquals("Pit-roig" to "European Robin", english.entry.card.name to english.otherName)
        assertEquals("Erithacus rubecula", searchAlbums("erithacus", open, all).found.single().otherName)
    }

    @Test
    fun `search finds series and looks in other regions`() {
        assertEquals("Ànecs, oques i cignes", searchAlbums("anec", open, all).series.single().series.name.catalan)
        val seaLion = searchAlbums("california sea lion", open, all).otherRegions
        assertTrue(seaLion.any { it.entry.taxonId == 41740L && it.regionKey == "temperate_boreal_north_america" })
        val lion = searchAlbums("panthera leo", open, all)
        assertTrue(lion.noneHere)
        assertEquals("east_africa", lion.otherRegions.first().regionKey)
        assertTrue(searchAlbums("a", open, all).otherRegions.size <= 3)
        assertTrue(searchAlbums("xyzxyz", open, all).let { it.noneHere && it.otherRegions.isEmpty() })
    }

    @Test
    fun `a search everywhere gives each species once with the regions that have it`() {
        val results = searchEverywhere("a", all)
        val hits = results.found + results.toFind
        assertEquals(hits.size, hits.distinctBy { it.entry.taxonId }.size)
        assertTrue("some species live in two regions", hits.any { it.inCatalogues.size > 1 })
        assertEquals(listOf("east_africa", "southern_africa"), searchEverywhere("panthera leo", all).toFind.first().inCatalogues)
        assertEquals("mediterranean_europe", searchEverywhere("pit-roig", all).found.single().regionKey)
        assertTrue(startsWord("Àfrica oriental", "orient") && !startsWord("Àfrica oriental", "frica"))
    }

    @Test
    fun `the words can go in any order`() {
        val hit = searchAlbums("collverd anec", open, all).toFind.first()
        assertEquals("Ànec collverd" to listOf(5..12, 0..3), hit.entry.card.name to hit.letters)
        assertTrue("every word has to be there", searchAlbums("collverd xyz", open, all).nothing)
    }

    @Test
    fun `a wrong letter is forgiven only when nothing has that name`() {
        val regions = mapOf("caribbean" to "Carib", "mediterranean_europe" to "Europa mediterrània", "east_africa" to "Àfrica oriental")
        fun look(query: String, here: Album? = open) = search(query, here, all, regions)
        for (wrong in listOf("colverd", "collverrd", "collberd", "colvlerd", "anec colverd")) {
            val results = look(wrong)
            assertTrue(wrong, results.guessed && "Ànec collverd" in names(results.toFind))
        }
        assertEquals(false, look("collverd").guessed)
        assertTrue("three letters are too few", look("xoc").nothing || !look("xoc").guessed)
        assertTrue(look("xyzxyz").nothing && !look("xyzxyz").moreElsewhere)
        assertEquals("a region is only in the other search", listOf("caribbean"), look("carib", null).regions.map(Album::regionKey))
        assertTrue(look("orientxyz").nothing)
        assertTrue("the lion is in another region", look("panthera leo").otherRegions.isNotEmpty())
        assertTrue(look("a").moreElsewhere)
    }

    @Test
    fun `letters to underline are the ones of the text as it is written`() {
        val name = SearchText("Gal·lineta d’aigua")
        assertEquals(listOf(0..7), name.find("galline")!!.letters)
        assertEquals("aigua", name.text.substring(name.find("aigua")!!.letters.single()))
        assertEquals("d’aigua", name.text.substring(name.find("d'aigua")!!.letters.single()))
        assertNull("two letters inside a word say nothing", name.find("ne"))
    }

    private companion object {
        const val ROBIN = 13094L
        const val UNLISTED = 999_999_999L
        const val LION = 41_964L
        const val SPAIN = 6774L
        const val AUSTRALIA = 6744L
    }
}
