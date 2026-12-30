package com.wildlife.feasibility.game

import com.wildlife.feasibility.EncounterRarity
import com.wildlife.feasibility.ProgressionLevel
import com.wildlife.feasibility.data.Observation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressTest {
    private val rules = GameRules(
        observation = listOf(10, 5, 5),
        newSpecies = 500,
        researchGrade = 50,
        regionalDiscovery = 100,
        regionalRarity = mapOf(EncounterRarity.RARE to 150),
        regionalIcon = 1_000,
        essentialsComplete = 1_500,
        iconsComplete = 3_000,
        levels = listOf(
            ProgressionLevel("one", "One", 0),
            ProgressionLevel("two", "Two", 600),
            ProgressionLevel("three", "Three", 1_600),
        ),
    )
    private val africa = RegionGuide(
        "east_africa",
        rarity = mapOf(
            LION to EncounterRarity.COMMON,
            GORILLA_SUBSPECIES to EncounterRarity.RARE,
            HIPPO to EncounterRarity.COMMON,
            OLD_WREN to EncounterRarity.UNKNOWN,
        ),
        essentials = setOf(HIPPO, OLD_WREN),
        icons = setOf(LION, GORILLA_SUBSPECIES),
    )
    private val europe = RegionGuide(
        "mediterranean_europe", mapOf(LION to EncounterRarity.COMMON), emptySet(), emptySet(),
    )
    private val content = GameContent(
        listOf(europe, africa),
        placeRegions = mapOf(KENYA to "east_africa", SPAIN to "mediterranean_europe", CHILE to "andes"),
        renamedTaxa = mapOf(NEW_WREN to OLD_WREN),
    )

    @Test
    fun `nothing observed is the first level`() {
        val progress = progress()
        assertEquals(0, progress.xp)
        assertEquals("one", progress.level.key)
        assertEquals(1, progress.step.step)
        assertEquals(200, progress.xpToNextStep)
        assertEquals(0f, progress.stepFraction)
    }

    @Test
    fun `a species with a hidden location counts through its country`() {
        val progress = progress(observation(1, LION, KENYA).copy(obscured = true))

        assertEquals(setOf(LION), region(progress, "east_africa").found)
        assertEquals(1, region(progress, "east_africa").iconsFound)
        assertEquals(10 + 500 + 100 + 1_000, progress.xp)
    }

    @Test
    fun `counts only in the region where it was seen`() {
        val progress = progress(observation(1, LION, KENYA), observation(2, LION, SPAIN))

        assertEquals(setOf(LION), region(progress, "mediterranean_europe").found)
        assertEquals("the species itself is new only once", 1, count(progress, RewardType.NEW_SPECIES))
        assertEquals(2, count(progress, RewardType.REGIONAL_DISCOVERY))
        assertEquals(1, count(progress, RewardType.REGIONAL_ICON))
    }

    @Test
    fun `sightings at sea or outside the guides earn standard XP`() {
        assertEquals(510, progress(observation(1, LION, place = null)).xp)
        assertEquals(510, progress(observation(1, LION, CHILE)).xp)
        assertEquals("not in the guide", 510, progress(observation(1, 999, KENYA)).xp)
    }

    @Test
    fun `a late identification earns everything it would have earned at first`() {
        val unidentified = observation(1, speciesId = null, place = KENYA)
        assertEquals(10, progress(unidentified).xp)

        val identified = observation(1, LION, KENYA).copy(qualityGrade = "research")
        assertEquals(10 + 500 + 50 + 100 + 1_000, progress(identified).xp)
    }

    @Test
    fun `losing an identification lowers XP and level`() {
        assertEquals("three", progress(observation(1, LION, KENYA)).level.key)
        assertEquals("one", progress(observation(1, speciesId = null, place = KENYA)).level.key)
    }

    @Test
    fun `completing a checklist is rewarded once`() {
        val progress = progress(
            observation(1, HIPPO, KENYA),
            observation(2, NEW_WREN, KENYA),
            observation(3, HIPPO, KENYA),
        )
        assertEquals(1, count(progress, RewardType.ESSENTIALS_COMPLETE))
        assertEquals(2L, progress.rewards.single { it.type == RewardType.ESSENTIALS_COMPLETE }.observationId)
        assertEquals(2, region(progress, "east_africa").essentialsFound)
        assertEquals("an empty checklist is never complete", 0, count(progress(observation(1, LION, SPAIN)), RewardType.ICONS_COMPLETE))
    }

    @Test
    fun `a guide can list a subspecies`() {
        val mountain = observation(1, GORILLA, KENYA).copy(taxonId = GORILLA_SUBSPECIES)
        val other = observation(1, GORILLA, KENYA)

        assertEquals(setOf(GORILLA_SUBSPECIES), region(progress(mountain), "east_africa").found)
        assertEquals(150, progress(mountain).rewards.single { it.type == RewardType.REGIONAL_RARITY }.xp)
        assertTrue(region(progress(other), "east_africa").found.isEmpty())
    }

    @Test
    fun `repeats in one week earn less and then nothing`() {
        val week = (1L..5L).map { observation(it, LION, null, "2026-05-0${it + 3}") }
        assertEquals(10 + 5 + 5 + 500, progress(*week.toTypedArray()).xp)

        val newYear = arrayOf(
            observation(1, LION, null, "2026-12-31"),
            observation(2, LION, null, "2027-01-01"),
        )
        assertEquals("one week across new year", 10 + 5 + 500, progress(*newYear).xp)
        val nextWeek = observation(6, LION, null, "2026-05-11")
        assertEquals(10 + 5 + 5 + 10 + 500, progress(*week.toTypedArray(), nextWeek).xp)
    }

    @Test
    fun `captive animals earn nothing`() {
        val progress = progress(observation(1, LION, KENYA).copy(captive = true))
        assertEquals(0, progress.xp)
        assertEquals(0, progress.speciesCount)
        assertTrue(region(progress, "east_africa").found.isEmpty())
    }

    @Test
    fun `adding an old photo does not move earlier rewards`() {
        val before = progress(observation(5, LION, KENYA, "2026-05-01")).rewards
        val after = progress(
            observation(9, LION, KENYA, "2020-01-01"),
            observation(5, LION, KENYA, "2026-05-01"),
        ).rewards
        assertEquals(before, after.dropLast(1))
        assertEquals(Reward(RewardType.OBSERVATION, 10, 9), after.last())
    }

    @Test
    fun `a rank has three steps at equal parts of its XP, and the last one only one`() {
        assertEquals(
            listOf("one" to 0, "one" to 200, "one" to 400, "two" to 600, "two" to 933, "two" to 1_266, "three" to 1_600),
            rules.levels.steps().map { it.level.key to it.thresholdXp },
        )
        assertEquals(listOf(1, 2, 3, 1, 2, 3, 1), rules.levels.steps().map(RankStep::step))
    }

    @Test
    fun `reports progress towards the next step`() {
        val progress = progress(observation(1, LION, null), observation(2, HIPPO, null))
        assertEquals(1_020, progress.xp)
        assertEquals("two", progress.level.key)
        assertEquals(2, progress.step.step)
        assertEquals(1_266 - 1_020, progress.xpToNextStep)
        assertEquals(87f / 333, progress.stepFraction, 0.001f)

        val top = progress(observation(1, LION, KENYA))
        assertNull(top.xpToNextStep)
        assertEquals(1f, top.stepFraction)
    }

    private fun progress(vararg observations: Observation) =
        calculateProgress(observations.toList(), content, rules)

    private fun region(progress: Progress, key: String) =
        progress.regions.single { it.guide.regionKey == key }

    private fun count(progress: Progress, type: RewardType) = progress.rewards.count { it.type == type }

    private fun observation(id: Long, speciesId: Long?, place: Long?, date: String? = "2026-0${id % 9 + 1}-01") =
        Observation(
            id = id, uuid = "uuid-$id", observedOn = date, observedAtMs = null, createdAtMs = null,
            updatedAtMs = 0, qualityGrade = "needs_id", captive = false, latitude = null,
            longitude = null, obscured = false, placeIds = listOfNotNull(97_391L, place),
            taxonId = speciesId, speciesId = speciesId, taxonRank = null, scientificName = null,
            commonName = null, iconicTaxon = null, photoUrl = null, photoLicence = null,
            photoAttribution = null,
        )

    private companion object {
        const val KENYA = 7042L
        const val SPAIN = 6774L
        const val CHILE = 7182L
        const val LION = 1L
        const val GORILLA = 2L
        const val GORILLA_SUBSPECIES = 3L
        const val HIPPO = 4L
        const val OLD_WREN = 5L
        const val NEW_WREN = 6L
    }
}
