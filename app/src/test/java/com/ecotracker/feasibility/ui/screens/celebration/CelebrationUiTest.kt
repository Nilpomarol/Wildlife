package com.wildlife.feasibility.ui.screens.celebration

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.ChosenGoal
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.GeneratedProgressionConfig
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.game.GameRules
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.AFRICA
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.MEDITERRANEAN
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.ROBIN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Which form each piece of news takes and what it says: `docs/style.md` §10.10. */
@RunWith(AndroidJUnit4::class)
class CelebrationUiTest {
    private val sample = SampleNews()
    private fun ordinary(count: Int) = sample.ordinary.take(count).map { sample.seen(it, "2026-01-05") }

    @Test
    fun `a new species has the page to itself, with its reasons and what it adds to the region`() {
        val steps = sample.steps(ordinary(9), listOf(sample.seen(ROBIN)))!!
        val page = steps.first() as CelebrationUi.NewSpecies

        assertEquals(ROBIN, page.sighting.card?.taxonId)
        assertEquals(
            setOf(R.string.xp_one_sighting, R.string.xp_one_new_species, R.string.xp_one_regional),
            page.xp.map { it.first }.toSet(),
        )
        assertEquals(MEDITERRANEAN, page.region?.regionKey)
        assertEquals(9 to 10, page.region?.let { it.before to it.found })
        // The tenth species at one place and in one year: both badges follow the sighting on their own pages.
        assertEquals(
            listOf(Award.FavouriteSpot to 0, Award.GreatYear to 0),
            steps.drop(1).map { (it as CelebrationUi.NewAward).let { award -> award.award.award to award.from } },
        )
    }

    @Test
    fun `the bonus of a species that fewer people see has a line of its own`() {
        val rules = GameRules()
        val new = sample.seen(sample.lessSeen)
        val one = (sample.celebrate(emptyList(), listOf(new)) as CelebrationUi.NewSpecies).xp.toMap()
        assertEquals(rules.regionalDiscovery, one[R.string.xp_one_regional])
        assertEquals(rules.regionalRarity[EncounterRarity.VERY_RARE], one[R.string.xp_one_less_seen])

        val several = sample.celebrate(emptyList(), listOf(new, sample.seen(sample.common))) as CelebrationUi.Several
        assertEquals(rules.regionalRarity[EncounterRarity.VERY_RARE], several.xp.toMap()[R.string.xp_less_seen])
    }

    @Test
    fun `the last Essential is followed by a page of the whole list, with its own XP`() {
        val before = sample.essentials.dropLast(1).map { sample.seen(it) }
        val steps = sample.steps(before, listOf(sample.seen(sample.essentials.last())))!!
        val (new, list) = steps
        list as CelebrationUi.ListComplete

        assertEquals(sample.essentials.size, list.cards.size)
        assertTrue(list.cards.all { it.found })
        assertFalse(list.icons)
        assertEquals(GameRules().essentialsComplete, list.xp)
        // It was also the goal, said on the list page, and the region badge follows after it.
        assertEquals(MEDITERRANEAN, list.goal?.regionKey)
        assertNull((new as CelebrationUi.NewSpecies).goal)
        assertTrue(steps.drop(2).any { it is CelebrationUi.NewAward && it.award.award == Award.Region })
        assertTrue(new.xp.none { it.first == R.string.xp_icons })
    }

    @Test
    fun `a new rank goes last, and only when the XP reaches it`() {
        val levels = GeneratedProgressionConfig.levels
        val seen = sample.ordinary.take(60).map { sample.seen(it, "2026-01-05") }
        val ranks = (1..seen.size).mapNotNull { n ->
            sample.steps(seen.take(n - 1), listOf(seen[n - 1]))!!.also { steps -> assertTrue(steps.dropLast(1).none { it is CelebrationUi.NewRank }) }
                .last() as? CelebrationUi.NewRank
        }
        assertEquals(Rank.Tourist to Rank.Explorer, ranks.first().let { it.from.rank to it.to.rank })
        assertEquals("each one once", ranks.map { it.to.rank }.distinct(), ranks.map { it.to.rank })
        assertTrue(ranks.all { it.progress.xp >= levels[it.to.rank.ordinal].thresholdXp })
    }

    @Test
    fun `a new level of the same rank is said with the sighting, never next to a new rank`() {
        val seen = sample.ordinary.take(60).map { sample.seen(it, "2026-01-05") }
        val steps = seen.indices.map { n -> sample.steps(seen.take(n), listOf(seen[n]))!! }
        val levels = steps.map { (it.first() as CelebrationUi.NewSpecies).level }

        assertEquals("210 XP", RankLevel(Rank.Tourist, 2), levels.first())
        assertEquals("each one once", levels.filterNotNull().distinct(), levels.filterNotNull())
        assertTrue(levels.filterNotNull().all { it.level > 1 })
        steps.zip(levels).forEach { (pages, level) -> assertTrue(level == null || pages.none { it is CelebrationUi.NewRank }) }
    }

    @Test
    fun `every earned badge and star gets a page after the sighting, with completed badges first`() {
        fun awards(before: List<Observation>, new: List<Observation>) =
            sample.steps(before, new)!!.filterIsInstance<CelebrationUi.NewAward>().map { it.award.award to (it.from to it.award.stars) }
        val months = (1..12).map { sample.seen(ROBIN, "2025-%02d-15".format(it)) }
        assertEquals(
            Award.AllYear to (2 to 3),
            awards(months.drop(1), months.take(1) + sample.seen(sample.ordinary[0], "2025-01-16")).first(),
        )
        assertEquals(listOf(Award.AllYear to (1 to 2)), awards(months.take(7), months.subList(7, 8)))
    }

    @Test
    fun `an award and a chosen series are celebrated the day they are reached`() {
        val robin = { year: Int -> sample.seen(ROBIN, "$year-05-01") }
        val (first, second, third) = listOf(robin(2023), robin(2024), robin(2025))
        val steps = sample.steps(listOf(first, second), listOf(third))!!
        assertTrue(steps[0] is CelebrationUi.Update)
        assertEquals(Award.OldFriends to (1 to 2), (steps[1] as CelebrationUi.NewAward).let { it.award.award to (it.from to it.award.stars) })
        val again = sample.steps(listOf(first, second, third), listOf(robin(2026)))!!
        assertEquals(1, again.size)
        assertTrue(again.single() is CelebrationUi.Update)

        val (series, species) = sample.smallSeries
        val goal = ChosenGoal(MEDITERRANEAN, series)
        fun goalReached(found: Int) = (sample.steps(species.take(found - 1).map { sample.seen(it) }, listOf(sample.seen(species[found - 1])), goal = goal)!!
            .first() as CelebrationUi.NewSpecies).goal
        assertNull(goalReached(species.size - 1))
        assertEquals(series, goalReached(species.size)?.seriesKey)
        // Also in a sheet, when the last one was already known from outside the region.
        val before = species.dropLast(1).map { sample.seen(it) } + sample.withoutAlbum(species.last())
        val sheet = sample.steps(before, listOf(sample.seen(species.last())), goal = goal)!!.first() as CelebrationUi.Update
        assertEquals(series, sheet.goal?.seriesKey)
    }

    @Test
    fun `a star that a confirmation gives is celebrated too`() {
        val ten = sample.ordinary.take(10).map { sample.seen(it).copy(qualityGrade = "research") }
        fun stars(own: List<Observation>) =
            sample.steps(own, confirmed = own.takeLast(1))!!.filterIsInstance<CelebrationUi.NewAward>().map { it.award.award }
        assertEquals(listOf(Award.Confirmed), stars(ten))
        assertEquals(emptyList<Award>(), stars(ten.take(9)))
    }

    @Test
    fun `a new species where there is no album changes none`() {
        val page = sample.celebrate(ordinary(2), listOf(sample.withoutAlbum(ROBIN))) as CelebrationUi.NewSpecies

        assertNull(page.region)
        assertNull(page.sighting.regionKey)
        assertEquals(3, page.speciesFound)
    }

    @Test
    fun `several things with a new species are one page that counts each of them once`() {
        val (old, confirmed) = ordinary(2)
        val new = sample.ordinary.drop(2).take(5).map { sample.seen(it) }
        val page = sample.celebrate(
            listOf(old, confirmed),
            new + sample.seen(sample.ordinary[0]) + sample.seen(null) + sample.seen(ROBIN).copy(captive = true),
            listOf(confirmed),
        ) as CelebrationUi.Several

        assertEquals(5, page.cards.size)
        assertEquals(
            mapOf(
                R.plurals.celebration_more_sightings to 1,
                R.plurals.celebration_more_unidentified to 1, R.plurals.celebration_more_captive to 1,
                R.plurals.celebration_more_confirmed to 1,
            ),
            page.others.toMap(),
        )
        assertEquals(7, page.region?.found)
    }

    @Test
    fun `each new Icon and Essential has its page, and the rest comes after`() {
        val new = listOf(sample.ordinary[2], sample.essentials[0], sample.ordinary[3], sample.icons[0]).map { sample.seen(it) }
        val steps = sample.steps(ordinary(2), new + sample.seen(sample.icons[0]))!!
        val (icon, essential, rest) = steps
        icon as CelebrationUi.NewSpecies
        essential as CelebrationUi.NewSpecies
        rest as CelebrationUi.Several

        assertEquals(sample.icons[0] to sample.essentials[0], icon.sighting.card?.taxonId to essential.sighting.card?.taxonId)
        assertEquals(new.take(3).filter { it != new[1] }.map { it.taxonId }.toSet(), rest.cards.map { it.taxonId }.toSet())
        // The second sighting of the Icon.
        assertEquals(listOf(R.plurals.celebration_more_sightings to 1), rest.others)
        assertEquals("each page adds its own", listOf(2 to 3, 3 to 4, 4 to 6), listOf(icon.region, essential.region, rest.region).map { it!!.before to it.found })
        assertEquals(listOf(3, 4, 6), listOf(icon.speciesFound, essential.speciesFound, rest.speciesFound))
        assertTrue(R.string.xp_one_icon in icon.xp.toMap())
        assertFalse(R.string.xp_one_icon in essential.xp.toMap())
    }

    @Test
    fun `of many Icons and Essentials only three have their page, the Icons first`() {
        // An Icon without a photo still goes before an Essential that has one.
        val icons = sample.icons.take(2).map { sample.seen(it, photo = false) }
        val essentials = sample.essentials.take(3).map { sample.seen(it) }
        val steps = sample.steps(ordinary(2), listOf(sample.seen(sample.ordinary[2])) + essentials + icons)!!
        // A new rank comes after them.
        val alone = steps.take(3).map { (it as CelebrationUi.NewSpecies).sighting.card!! }
        val rest = steps[3] as CelebrationUi.Several

        assertEquals(listOf(true, true, false), alone.map { it.icon })
        assertTrue(alone.last().essential)
        assertEquals(listOf(true, true, false), rest.cards.map { it.essential })
        assertEquals("nothing is counted twice", 8, rest.speciesFound)
        assertEquals(5 to 8, rest.region!!.run { before to found })
    }

    @Test
    fun `one more thing next to a new Icon takes the form it has by itself`() {
        val before = ordinary(2)
        val icon = sample.seen(sample.icons[0])
        fun after(vararg new: Observation) = sample.steps(before, listOf(icon) + new)!![1]

        assertTrue(after(sample.seen(sample.ordinary[5])) is CelebrationUi.NewSpecies)
        assertTrue(after(sample.seen(sample.ordinary[0])) is CelebrationUi.Update)
        assertTrue(after(sample.seen(sample.ordinary[0]), sample.seen(null)) is CelebrationUi.Updates)
    }

    @Test
    fun `without a new species it is a sheet`() {
        val before = ordinary(2)
        val again = sample.celebrate(before, listOf(sample.seen(sample.ordinary[0]))) as CelebrationUi.Update
        assertEquals(2, again.times)
        assertTrue(again.news.isNew)

        val confirmed = sample.celebrate(before, confirmed = before.take(1)) as CelebrationUi.Update
        assertFalse(confirmed.news.isNew)
        assertEquals(listOf(R.string.xp_one_confirmed), confirmed.xp.map { it.first })

        val both = sample.celebrate(before, confirmed = before) as CelebrationUi.Updates
        assertTrue(both.news.all { it.xp > 0 })
    }

    @Test
    fun `what was there before linking is one page`() {
        val page = sample.celebrate(
            ordinary(12) + sample.inAfrica(sample.african[0]) + sample.seen(ROBIN, "2019-05-01", photo = false),
            historySeen = false,
        ) as CelebrationUi.Past

        assertEquals(14, page.sightings)
        assertEquals(14, page.species)
        assertEquals(2019, page.since)
        assertEquals(8, page.photos.size)
        assertEquals(listOf(MEDITERRANEAN to 13, AFRICA to 1), page.regions.map { it.regionKey to it.found })
    }

    @Test
    fun `it waits until the pages behind have the sighting too`() {
        val before = ordinary(1)
        assertNull(sample.celebrate(before, listOf(sample.seen(ROBIN)), recordsOf = before))
        assertNull(sample.celebrate(before, confirmed = before, recordsOf = before))
    }
}
