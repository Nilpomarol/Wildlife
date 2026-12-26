package com.wildlife.feasibility.ui.screens.celebration

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.GameRules
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.AFRICA
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.MEDITERRANEAN
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.ROBIN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun `a new species has the page to itself, with its reasons and the new part of the landscape`() {
        val page = sample.celebrate(ordinary(9), listOf(sample.seen(ROBIN))) as CelebrationUi.NewSpecies

        assertEquals(ROBIN, page.sighting.card?.taxonId)
        assertNotNull(page.seriesKey)
        assertEquals(
            setOf(R.string.xp_one_sighting, R.string.xp_one_new_species, R.string.xp_one_regional),
            page.xp.map { it.first }.toSet(),
        )
        assertEquals(AlbumChange(MEDITERRANEAN, found = 10, newLayer = true), page.change)
        val next = sample.celebrate(ordinary(10), listOf(sample.seen(ROBIN))) as CelebrationUi.NewSpecies
        assertFalse(next.change!!.newLayer)
    }

    @Test
    fun `the bonus of a species that fewer people see has a line of its own`() {
        val rules = GameRules()
        val new = sample.seen(sample.lessSeen)
        val one = (sample.celebrate(emptyList(), listOf(new)) as CelebrationUi.NewSpecies).xp.toMap()
        assertEquals(rules.regionalDiscovery, one[R.string.xp_one_regional])
        assertEquals(rules.regionalRarity[EncounterRarity.VERY_RARE], one[R.string.xp_one_less_seen])

        val several = sample.celebrate(emptyList(), listOf(new, sample.seen(ROBIN))) as CelebrationUi.Several
        assertEquals(rules.regionalRarity[EncounterRarity.VERY_RARE], several.xp.toMap()[R.string.xp_less_seen])
        assertEquals(several.totalXp, several.xp.sumOf { it.second })
    }

    @Test
    fun `the last Essential completes its page`() {
        val before = sample.essentials.dropLast(1).map { sample.seen(it) }
        val change = (sample.celebrate(before, listOf(sample.seen(sample.essentials.last()))) as CelebrationUi.NewSpecies).change

        assertEquals(sample.essentials.size, change?.completed?.cards?.size)
        assertTrue(change!!.completed!!.cards.all { it.found })
        assertFalse(change.completed!!.icons)
    }

    @Test
    fun `a new species where there is no album changes none`() {
        val page = sample.celebrate(ordinary(2), listOf(sample.withoutAlbum(ROBIN))) as CelebrationUi.NewSpecies

        assertNull(page.change)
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

        assertEquals(5, page.newSpecies)
        assertEquals(3, page.cards.size)
        assertEquals(
            mapOf(
                R.plurals.celebration_more_species to 2, R.plurals.celebration_more_sightings to 1,
                R.plurals.celebration_more_unidentified to 1, R.plurals.celebration_more_captive to 1,
                R.plurals.celebration_more_confirmed to 1,
            ),
            page.others.toMap(),
        )
        assertEquals("the reasons add up", page.totalXp, page.xp.sumOf { it.second })
        assertEquals(7, page.change?.found)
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
        assertEquals(both.totalXp, both.news.sumOf { it.xp })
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
        assertEquals(listOf(MEDITERRANEAN to 13, AFRICA to 1), page.regions)
    }

    @Test
    fun `it waits until the pages behind have the sighting too`() {
        val before = ordinary(1)
        assertNull(sample.celebrate(before, listOf(sample.seen(ROBIN)), recordsOf = before))
        assertNull(sample.celebrate(before, confirmed = before, recordsOf = before))
    }
}
