package com.wildlife.feasibility.game

import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.data.News
import com.wildlife.feasibility.data.NewsType.PUBLIC
import com.wildlife.feasibility.data.NewsType.RESEARCH_GRADE
import com.wildlife.feasibility.data.Observation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CelebrationTest {
    private val content = GameContent(emptyList(), emptyMap(), emptyMap())
    private val linked = Account(1, "robin", lastSyncedAtMs = 1, lastFullSyncAtMs = 1, historySeen = true)

    @Test
    fun `nothing is shown before the first complete sync`() {
        assertNull(next(linked.copy(lastFullSyncAtMs = null, historySeen = false), listOf(observation(1))))
        assertNull(next(null, listOf(observation(1))))
    }

    @Test
    fun `a new observation brings all of its rewards`() {
        val sighting = sightings(listOf(observation(1)), News(1, PUBLIC)).single()

        assertTrue(sighting.isNew)
        assertEquals(
            listOf(RewardType.OBSERVATION, RewardType.NEW_SPECIES),
            sighting.rewards.map(Reward::type),
        )
    }

    @Test
    fun `a confirmation brings only its own reward`() {
        val sighting = sightings(listOf(observation(1, "research")), News(1, RESEARCH_GRADE)).single()

        assertFalse(sighting.isNew)
        assertEquals(listOf(RewardType.RESEARCH_GRADE), sighting.rewards.map(Reward::type))
    }

    @Test
    fun `two pieces of news about one observation are one sighting without double XP`() {
        val news = arrayOf(News(1, PUBLIC), News(1, RESEARCH_GRADE))
        val celebration = next(linked, listOf(observation(1, "research")), *news) as Celebration.Sightings

        assertEquals(1, celebration.sightings.size)
        assertEquals(celebration.progress.xp, celebration.xp)
    }

    @Test
    fun `a withdrawn Research Grade is not celebrated`() {
        assertNull(next(linked, listOf(observation(1)), News(1, RESEARCH_GRADE)))
    }

    @Test
    fun `a captive animal is announced without XP`() {
        val sighting = sightings(listOf(observation(1).copy(captive = true)), News(1, PUBLIC)).single()

        assertEquals(0, sighting.xp)
    }

    private fun next(account: Account?, observations: List<Observation>, vararg news: News) =
        nextCelebration(account, observations, news.toList()) { content }

    private fun sightings(observations: List<Observation>, vararg news: News) =
        (next(linked, observations, *news) as Celebration.Sightings).sightings

    private fun observation(id: Long, grade: String = "needs_id") = Observation(
        id = id, uuid = "$id", observedOn = "2026-05-01", observedAtMs = null, createdAtMs = null,
        updatedAtMs = 0, qualityGrade = grade, captive = false, latitude = null, longitude = null,
        obscured = false, placeIds = emptyList(), taxonId = 9, speciesId = 9, taxonRank = "species",
        scientificName = null, commonName = null, iconicTaxon = null, photoUrl = null,
        photoLicence = null, photoAttribution = null,
    )
}
