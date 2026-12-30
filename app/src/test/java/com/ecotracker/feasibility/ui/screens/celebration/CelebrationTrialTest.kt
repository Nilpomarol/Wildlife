package com.wildlife.feasibility.ui.screens.celebration

import androidx.test.core.app.ApplicationProvider
import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.data.Catalogue
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.data.Snapshot
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.records.records
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CelebrationTrialTest {
    private val catalogue = Catalogue(ApplicationProvider.getApplicationContext())
    private val sample = SampleNews()

    private fun trials(account: Account?, observations: List<Observation>): Map<CelebrationTrial, List<CelebrationUi>?> {
        val content = catalogue.gameContent()
        val snapshot = Snapshot(account, observations, content, calculateProgress(observations, content))
        return CelebrationTrial.entries.associateWith { trial -> celebrationTrial(trial, snapshot) { records(it, catalogue) } }
    }

    private fun check(trials: Map<CelebrationTrial, List<CelebrationUi>?>) {
        fun new(trial: CelebrationTrial) = trials[trial]!!.first() as CelebrationUi.NewSpecies
        assertEquals(1, new(CelebrationTrial.NEW).region!!.let { it.found - it.before })
        assertTrue(new(CelebrationTrial.ICON).xp.size > new(CelebrationTrial.NEW).xp.size)
        assertTrue(new(CelebrationTrial.LESS_SEEN).xp.size > new(CelebrationTrial.NEW).xp.size)
        fun award(trial: CelebrationTrial) = (trials[trial]!!.single() as CelebrationUi.NewAward).let { it.from to it.award.stars }
        assertEquals(
            listOf(0 to 1, 2 to 3, 0 to 1, 2 to 3),
            listOf(CelebrationTrial.AWARD, CelebrationTrial.AWARD_COMPLETE, CelebrationTrial.REGION_STAR, CelebrationTrial.REGION_COMPLETE).map(::award),
        )
        assertTrue(trials[CelebrationTrial.RANK]!!.last() is CelebrationUi.NewRank)
        val reached = trials[CelebrationTrial.REACHED]!!
        assertEquals(2, reached.size)
        assertTrue((reached[0] as CelebrationUi.NewSpecies).goal != null)
        assertTrue(reached[1] is CelebrationUi.NewAward)
        assertEquals(10, trials[CelebrationTrial.LIST_COMPLETE]!!.filterIsInstance<CelebrationUi.ListComplete>().single().cards.size)
        assertNull(new(CelebrationTrial.OUTSIDE).region)
        assertNull(new(CelebrationTrial.NO_PHOTO).sighting.photoUrl)
        val (icon, essential, rest) = trials[CelebrationTrial.SEVERAL]!!
        assertTrue((icon as CelebrationUi.NewSpecies).sighting.card!!.icon)
        assertTrue((essential as CelebrationUi.NewSpecies).sighting.card!!.essential)
        assertEquals(5, (rest as CelebrationUi.Several).cards.size)
        val many = trials[CelebrationTrial.MANY]!!
        assertEquals(3, many.filterIsInstance<CelebrationUi.NewSpecies>().count { it.sighting.card!!.icon })
        assertEquals(5, many.filterIsInstance<CelebrationUi.Several>().single().cards.count { it.icon || it.essential })
        assertTrue(trials[CelebrationTrial.PAST]!!.first() is CelebrationUi.Past)
        fun update(trial: CelebrationTrial) = trials[trial]!!.first() as CelebrationUi.Update
        assertTrue(update(CelebrationTrial.ANOTHER).times > 1)
        assertTrue(!update(CelebrationTrial.CONFIRMED).news.isNew)
        assertNull(update(CelebrationTrial.UNIDENTIFIED).news.sighting.observation.speciesId)
        assertTrue(update(CelebrationTrial.CAPTIVE).news.sighting.observation.captive)
        assertTrue(trials[CelebrationTrial.UPDATES]!!.first() is CelebrationUi.Updates)
    }

    @Test
    fun everyCelebrationCanBeTriedWithoutAnAccount() = check(trials(null, emptyList()))

    @Test
    fun everyCelebrationCanBeTriedWithSightingsOfTheUser() {
        val own = sample.ordinary.take(30).map { sample.seen(it) } + sample.seen(sample.ordinary.first())
        val trials = trials(Account(1, "ocell", 1, 1, true), own)
        check(trials)
        val shown = (trials[CelebrationTrial.NEW]!!.first() as CelebrationUi.NewSpecies).sighting.observation
        assertTrue(shown in own)
    }
}
