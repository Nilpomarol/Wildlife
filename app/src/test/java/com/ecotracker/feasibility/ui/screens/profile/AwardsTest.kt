package com.wildlife.feasibility.ui.screens.profile

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.PlaceName
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.data.testObservation
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.album.AWARD_STARS
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.album.AwardGroup
import com.wildlife.feasibility.ui.screens.records.Records
import com.wildlife.feasibility.ui.screens.records.records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AwardsTest {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val content = catalogue.gameContent()
    private val guide = content.guides.first { it.regionKey == MEDITERRANEAN }
    private var lastId = 0L

    private fun seen(day: String, taxonId: Long? = ROBIN) = testObservation(++lastId, taxonId, SPAIN)
        .copy(observedOn = day, latitude = 41.4, longitude = 2.2)

    private fun records(sightings: List<Observation>, named: Boolean = true): Records = records(
        Snapshot(null, sightings.sortedByDescending(Observation::observedOn), content, calculateProgress(sightings, content)),
        catalogue,
        placeNames = if (named) mapOf("41.40,2.20" to PlaceName("41.40,2.20", "ca", "Barcelona", null, null, null)) else emptyMap(),
    )

    private fun award(award: Award, sightings: List<Observation>, named: Boolean = true) =
        records(sightings, named).awards.single { it.award == award }

    private fun taxa(vararg series: String) =
        catalogue.taxa(MEDITERRANEAN).filter { it.seriesKey in series }.map { it.taxonId }

    private fun once(taxa: List<Long>, day: String = "2025-05-01") = taxa.map { seen(day, it) }

    @Test
    fun `with nothing found there is one region and no star`() {
        val awards = records(emptyList()).awards
        assertEquals(Award.entries, awards.map { it.award })
        assertTrue(awards.all { it.stars == 0 && it.steps.size == AWARD_STARS && it.next!!.done == 0 && it.species.isEmpty() })
        assertEquals(MEDITERRANEAN, awards.single { it.award == Award.Region }.regionKey)
    }

    @Test
    fun `each star needs more than the one before`() {
        assertTrue(Award.entries.filter { it != Award.Region }.all { it.levels.size == AWARD_STARS && it.levels == it.levels.distinct().sorted() })
        val prey = taxa("rapd", "noct")
        fun stars(count: Int) = award(Award.BirdsOfPrey, once(prey.take(count))).let { it.stars to it.next?.total }
        assertEquals(listOf(0 to 3, 1 to 10, 1 to 10, 2 to 20, 3 to null), listOf(2, 3, 9, 10, 20).map(::stars))
        assertEquals("the same species twice", 0, award(Award.BirdsOfPrey, once(prey.take(2) + prey.take(2))).stars)
    }

    @Test
    fun `every animal of the catalogues counts for one kind, by its series, and maybe for a narrower one inside it`() {
        val all = catalogue.taxa(MEDITERRANEAN)
        val (within, kinds) = records(once(all.map { it.taxonId })).awards.filter { it.award.group == AwardGroup.Animals }
            .partition { it.award in WITHIN }
        assertEquals(taxa("blau", "carn", "ungu", "serp", "tort").size, within.sumOf { it.species.size })
        assertEquals(taxa("tort").toSet(), within.single { it.award == Award.Turtles }.species.map { it.card.taxonId }.toSet())
        assertEquals(all.size, kinds.sumOf { it.species.size })
        fun counted(award: Award) = kinds.single { it.award == award }.species.map { it.card.taxonId }.toSet()
        assertEquals(taxa("anec", "garsa", "grua", "limi").toSet(), counted(Award.WaterBirds))
        assertEquals(taxa("cete").toSet(), counted(Award.MarineMammals))
        assertTrue(kinds.none { it.award == Award.Mammals && it.species.any { own -> own.card.taxonId in taxa("cete") } })
        assertTrue(kinds.all { it.award.series(it) })
    }

    /** The third star can be won in the Mediterranean alone. */
    private fun Award.series(progress: AwardProgress) = progress.species.size >= levels.last()

    @Test
    fun `the stars of a region are for 25 species and each of its lists, in any order`() {
        val icons = award(Award.Region, once(guide.icons.toList()))
        assertEquals(1, icons.stars)
        assertEquals(listOf(R.string.award_region_species, R.string.essentials, R.string.icons), icons.steps.map { it.name })
        assertTrue(icons.steps.last().won)

        val almost = award(Award.Region, once(guide.essentials.drop(1)))
        assertEquals(R.string.essentials, almost.next!!.name)
        assertEquals("what is missing is said by its name", listOf(guide.essentials.first()), almost.missing.map { it.card.taxonId })
        val rest = catalogue.taxa(MEDITERRANEAN).map { it.taxonId }.take(60)
        assertEquals(AWARD_STARS, award(Award.Region, once((guide.icons + guide.essentials + rest).distinct())).stars)
    }

    @Test
    fun `the months are of any year and any animal`() {
        val four = listOf(seen("2024-01-05"), seen("2025-01-05"), seen("2025-04-05", null), seen("2023-07-05").copy(captive = true), seen("2023-10-05"))
        assertEquals(1, award(Award.AllYear, four).stars)
        assertEquals(0, award(Award.AllYear, four.dropLast(1)).stars)
        assertEquals(2, award(Award.AllYear, four).months.first())
    }

    @Test
    fun `an old friend is one species in different years, and never captive`() {
        val years = listOf(seen("2023-05-01"), seen("2023-06-01"))
        assertEquals(0, award(Award.OldFriends, years).stars)
        assertEquals(0, award(Award.OldFriends, years + seen("2024-05-01").copy(captive = true)).stars)
        assertEquals(0, award(Award.OldFriends, years + once(guide.icons.take(1), "2024-05-01")).stars)
        val friend = award(Award.OldFriends, years + seen("2024-05-01") + seen("2025-05-01"))
        assertEquals(2 to ROBIN, friend.stars to friend.friend?.card?.taxonId)
    }

    @Test
    fun `a day and a place count different species, and a place needs a name`() {
        val ten = once(guide.rarity.keys.take(10).toList()) + once(guide.rarity.keys.drop(10).take(3).toList(), "2025-05-02")
        assertEquals(2, award(Award.BigDay, ten).stars)
        assertEquals("2025-05-01", award(Award.BigDay, ten).day.toString())
        assertEquals(1 to "Barcelona", award(Award.FavouriteSpot, ten).let { it.stars to it.place?.name })
        assertEquals("a whole region is not a place", 0, award(Award.FavouriteSpot, ten, named = false).stars)
    }

    @Test
    fun `weeks in a row begin on Monday, and one without sightings ends them`() {
        // The Sunday and the Monday of two weeks, the next one, and then a week without any.
        val days = listOf("2025-05-04", "2025-05-05", "2025-05-11", "2025-05-18", "2025-06-01")
        assertEquals(3, award(Award.EveryWeek, days.map { seen(it) }).steps.first().done)
        assertEquals("a new year does not end them", 2, award(Award.EveryWeek, listOf(seen("2024-12-29"), seen("2025-01-03"))).steps.first().done)
    }

    @Test
    fun `the hour is the one of the place, and without it nothing counts`() {
        val hours = listOf("20:59", "21:00", "00:10", "04:59", "05:00", "08:59", "09:00", null)
        val seen = hours.zip(guide.rarity.keys.take(hours.size)).map { (hour, taxon) -> seen("2025-05-01", taxon).copy(observedTime = hour) }
        assertEquals(3 to 2, award(Award.NightWatch, seen).species.size to award(Award.EarlyBird, seen).species.size)
    }

    @Test
    fun `a great year counts each species only the first time`() {
        val taxa = guide.rarity.keys.take(12).toList()
        val year = award(Award.GreatYear, once(taxa.take(10), "2024-05-01") + once(taxa, "2025-05-01"))
        assertEquals(Triple(1, 2024, 10), Triple(year.stars, year.year, year.species.size))
    }

    @Test
    fun `new corners are areas of 10 km, and never the random place of a hidden one`() {
        val corners = listOf(41.43, 41.47, 42.43).map { seen("2025-05-01").copy(latitude = it) }
        assertEquals(2, award(Award.NewCorners, corners).steps.first().done)
        assertEquals(1, award(Award.NewCorners, corners.map { it.copy(obscured = it.latitude == 42.43) }).steps.first().done)
    }

    @Test
    fun `threatened species are the ones of the Red List`() {
        assertTrue(catalogue.threatened.isNotEmpty() && ROBIN !in catalogue.threatened)
        val threatened = guide.rarity.keys.filter { it in catalogue.threatened }.take(4)
        assertEquals(2, award(Award.Threatened, once(threatened + ROBIN)).stars)
    }

    @Test
    fun `finds count rare species, confirmed observations and regions`() {
        val rare = guide.rarity.filterValues { it == EncounterRarity.RARE || it == EncounterRarity.VERY_RARE }.keys.take(5).toList()
        val common = guide.rarity.filterValues { it == EncounterRarity.COMMON }.keys.take(5).toList()
        assertEquals(2, award(Award.RarelySeen, once(rare + common)).stars)
        val confirmed = List(10) { seen("2025-05-01").copy(qualityGrade = "research") } + seen("2025-05-01").copy(qualityGrade = "needs_id")
        assertEquals(listOf(10, 10, 10), award(Award.Confirmed, confirmed).steps.map { it.done })
        assertEquals(0, award(Award.Travels, confirmed).stars)
        assertEquals(1, award(Award.Travels, confirmed + seen("2025-05-02").copy(placeIds = listOf(KENYA))).stars)
    }

    @Test
    fun `the profile begins with the most stars and then the closest`() {
        val awards = records(once(guide.icons.toList())).awards.closestFirst()
        assertEquals(awards.map { it.stars }.sortedDescending(), awards.map { it.stars })
        val none = awards.filter { it.stars == 0 }.map { it.next!!.part }
        assertEquals(none.sortedDescending(), none)
    }

    @Test
    fun `the XP sources add up to the total with the bonus in its discoveries`() {
        val progress = calculateProgress(guide.rarity.keys.take(60).map { seen("2025-05-01", it) }, content)
        assertTrue(progress.rewards.any { it.type == RewardType.REGIONAL_RARITY })
        val sources = xpSources(progress.rewards)
        assertEquals(progress.xp, sources.sumOf { it.second })
        assertEquals(sources.size, sources.distinctBy { it.first }.size)
        assertEquals(sources, sources.sortedByDescending { it.second })
    }

    private companion object {
        val WITHIN = setOf(Award.Kingfishers, Award.Carnivores, Award.Hoofed, Award.Snakes, Award.Turtles)
        const val MEDITERRANEAN = "mediterranean_europe"
        const val ROBIN = 13094L
        const val SPAIN = 6774L
        const val KENYA = 7042L
    }
}
