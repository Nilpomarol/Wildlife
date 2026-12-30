package com.wildlife.feasibility.ui.screenshot

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.wildlife.feasibility.ui.album.Award
import com.wildlife.feasibility.ui.album.Rank
import com.wildlife.feasibility.ui.album.RankLevel
import com.wildlife.feasibility.ui.screens.celebration.Celebrate
import com.wildlife.feasibility.ui.screens.celebration.CelebrationActions
import com.wildlife.feasibility.ui.screens.celebration.CelebrationPage
import com.wildlife.feasibility.ui.screens.celebration.CelebrationUi
import com.wildlife.feasibility.ui.screens.celebration.SampleNews
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.LYNX
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.MEDITERRANEAN
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.ROBIN
import com.wildlife.feasibility.ui.screens.celebration.score
import com.wildlife.feasibility.ui.screens.profile.AwardProgress
import com.wildlife.feasibility.ui.screens.profile.AwardStep
import com.wildlife.feasibility.ui.screens.profile.steps
import com.wildlife.feasibility.ui.screens.records.Goal
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pictures of every celebration, in `app/build/screenshots/celebrate-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CelebrateScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @get:Rule
    val images = SampleImages()

    private val sample = SampleNews()
    private val nine = sample.ordinary.take(9).map { sample.seen(it, "2026-01-05") }
    private val ten = nine + sample.seen(sample.ordinary[9], "2026-01-05")

    private val newSpecies = sample.celebrate(nine, listOf(sample.seen(ROBIN)))!!
    private val several = sample.celebrate(
        ten,
        listOf(20, 21, 22, 23, 0).map { sample.seen(sample.ordinary[it]) } + sample.seen(null),
        nine.take(2),
    )!!
    private val past = sample.celebrate(
        sample.ordinary.take(60).map { sample.seen(it, "2021-04-05") } + sample.african.take(14).map { sample.inAfrica(it) } +
            sample.seen(LYNX),
        historySeen = false,
    )!!
    private val list = sample.celebrate(nine, listOf(sample.seen(sample.ordinary[0]), sample.seen(null)), nine.drop(1).take(3))!!
    private val repeat = sample.celebrate(nine, listOf(sample.seen(sample.ordinary[0])))!!

    private val essentials = sample.steps(sample.essentials.dropLast(1).map { sample.seen(it) }, listOf(sample.seen(sample.essentials.last())))!!
    private val rank = CelebrationUi.NewRank(RankLevel(Rank.Explorer, 3), RankLevel(Rank.Naturalist), (past as CelebrationUi.Past).progress)
    private val icon = sample.celebrate(ten, listOf(sample.seen(LYNX)))!!

    private val pages = mapOf("new" to newSpecies, "new-icon" to icon, "several" to several, "past" to past, "list-complete" to essentials[1], "rank" to rank)
    private val sheets = mapOf("repeat" to repeat, "list" to list)

    private val awards = mapOf(
        "award" to CelebrationUi.NewAward(AwardProgress(Award.Snakes, Award.Snakes.steps(1)), 0),
        "award-star" to CelebrationUi.NewAward(AwardProgress(Award.AllYear, Award.AllYear.steps(8)), 1),
        "award-complete" to CelebrationUi.NewAward(AwardProgress(Award.BirdsOfPrey, Award.BirdsOfPrey.steps(20)), 2),
        "award-region" to CelebrationUi.NewAward(AwardProgress(Award.Region, List(3) { AwardStep(1, 1) }, MEDITERRANEAN), 2),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun pages() = capture(
        "",
        pages + mapOf(
            "new-essential" to essentials[0],
            "new-reached" to (newSpecies as CelebrationUi.NewSpecies).copy(
                goal = Goal(MEDITERRANEAN, null, null, emptyList()), level = RankLevel(Rank.Explorer, 2),
            ),
            "new-no-photo" to sample.celebrate(nine, listOf(sample.seen(ROBIN, photo = false)))!!,
            "new-no-region" to sample.celebrate(nine, listOf(sample.withoutAlbum(4_242).copy(commonName = null)))!!,
            "new-long" to sample.celebrate(ten, listOf(sample.seen(sample.longestName)))!!,
            "new-less-seen" to sample.celebrate(nine, listOf(sample.seen(sample.lessSeen)))!!,
            "new-africa" to sample.celebrate(
                sample.african.take(99).map { sample.inAfrica(it) }, listOf(sample.inAfrica(sample.african[99])),
            )!!,
            "past-few" to sample.celebrate(nine.take(2), historySeen = false)!!,
        ),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun sheets() = capture(
        "",
        sheets + mapOf(
            "confirmed" to sample.celebrate(nine, confirmed = nine.take(1))!!,
            "unidentified" to sample.celebrate(nine, listOf(sample.seen(null)))!!,
            "captive" to sample.celebrate(nine, listOf(sample.seen(ROBIN).copy(captive = true)))!!,
        ),
        themes = listOf(false, true),
    )

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h640dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", pages + sheets + awards)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi", fontScale = 1.8f)
    fun veryLargeText() = capture("-very-large", pages + sheets + awards)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", pages + sheets + awards)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun motion() {
        var at by mutableStateOf(0f)
        var page by mutableStateOf(icon as CelebrationUi.Page)
        composeRule.setContent { key(page) { CelebrationPage(page, { at }, {}, {}, CelebrationActions()) } }
        for ((name, moving) in mapOf("icon" to icon, "rank" to rank, "list" to essentials[1], "rare" to sample.celebrate(nine, listOf(sample.seen(sample.lessSeen)))!!) + awards) {
            page = moving as CelebrationUi.Page
            val end = page.score().endMs
            for (tenth in 1..9) {
                at = end * tenth / 10f
                composeRule.waitForIdle()
                composeRule.onRoot().capturePage("build/screenshots/celebrate-motion-$name-$tenth.png")
            }
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun aTapSkipsTheMotionAndTheButtonLeavesOnlyOnceItCanBeSeen() {
        var done = 0
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { Celebrate(listOf(newSpecies, rank), CelebrationActions(onDone = { done++ })) }
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onRoot().performTouchInput { click(Offset(centerX, height * 0.92f)) }
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithText("Espècie nova!").assertExists("it only skipped")
        composeRule.onNodeWithText("Continua").performClick()
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithText("Nou rang!").assertExists()
        assertEquals("the rank is still to see", 0, done)
        composeRule.onNodeWithText("Continua").performClick()
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithText("Continua").performClick()
        composeRule.mainClock.advanceTimeBy(100)
        assertEquals(1, done)
    }

    private fun capture(suffix: String, news: Map<String, CelebrationUi>, themes: List<Boolean> = listOf(false)) {
        var shown by mutableStateOf(news.entries.first() to false)
        composeRule.setContent { key(shown) { Shown(shown.first.value, shown.second) } }
        for (entry in news.entries) for (dark in themes) {
            shown = entry to dark
            composeRule.waitForIdle()
            // The sheet has a window of its own.
            composeRule.onAllNodes(isRoot()).onLast()
                .capturePage("build/screenshots/celebrate-${entry.key}${if (dark) "-dark" else ""}$suffix.png")
        }
    }

    @Composable
    private fun Shown(news: CelebrationUi, dark: Boolean) = Column { SystemTheme(dark) { Celebrate(listOf(news), CelebrationActions()) } }
}
