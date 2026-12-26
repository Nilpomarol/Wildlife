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
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.ui.screens.celebration.Celebrate
import com.wildlife.feasibility.ui.screens.celebration.CelebrationActions
import com.wildlife.feasibility.ui.screens.celebration.CelebrationPage
import com.wildlife.feasibility.ui.screens.celebration.CelebrationUi
import com.wildlife.feasibility.ui.screens.celebration.SampleNews
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.LYNX
import com.wildlife.feasibility.ui.screens.celebration.SampleNews.Companion.ROBIN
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
        listOf(LYNX, ROBIN, sample.ordinary[20], sample.ordinary[21], sample.ordinary[0]).map { sample.seen(it) } + sample.seen(null),
        nine.take(2),
    )!!
    private val past = sample.celebrate(
        sample.ordinary.take(60).map { sample.seen(it, "2021-04-05") } + sample.african.take(14).map { sample.inAfrica(it) } +
            sample.seen(LYNX),
        historySeen = false,
    )!!
    private val list = sample.celebrate(nine, listOf(sample.seen(sample.ordinary[0]), sample.seen(null)), nine.drop(1).take(3))!!
    private val repeat = sample.celebrate(nine, listOf(sample.seen(sample.ordinary[0])))!!

    private val pages = mapOf("new" to newSpecies, "several" to several, "past" to past)
    private val sheets = mapOf("repeat" to repeat, "list" to list)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun pages() = capture(
        "",
        pages + mapOf(
            "new-icon" to sample.celebrate(ten, listOf(sample.seen(LYNX)))!!,
            "new-page" to sample.celebrate(
                sample.essentials.dropLast(1).map { sample.seen(it) }, listOf(sample.seen(sample.essentials.last())),
            )!!,
            "new-no-photo" to sample.celebrate(nine, listOf(sample.seen(ROBIN, photo = false)))!!,
            "new-no-album" to sample.celebrate(nine, listOf(sample.withoutAlbum(4_242).copy(commonName = null)))!!,
            "new-long" to sample.celebrate(ten, listOf(sample.seen(sample.longestName)))!!,
            "new-less-seen" to sample.celebrate(nine, listOf(sample.seen(sample.lessSeen)))!!,
            "new-first" to sample.celebrate(emptyList(), listOf(sample.seen(ROBIN)))!!,
            "new-animals" to sample.celebrate(
                sample.ordinary.take(249).map { sample.seen(it, "2026-01-05") }, listOf(sample.seen(ROBIN)),
            )!!,
            "new-trees-africa" to sample.celebrate(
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
    fun smallPhoneInEnglish() = capture("-small-en", pages + sheets)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi", fontScale = 1.8f)
    fun veryLargeText() = capture("-very-large", pages + sheets)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", pages + sheets)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun motion() {
        var at by mutableStateOf(0f)
        composeRule.setContent { CelebrationPage(newSpecies as CelebrationUi.Page, { at }, {}, CelebrationActions()) }
        for (moment in listOf(300, 1_300, 1_900, 3_000)) {
            at = moment.toFloat()
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage("build/screenshots/celebrate-motion-$moment.png")
        }
    }

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun aTapSkipsTheMotionAndTheButtonLeavesOnlyOnceItCanBeSeen() {
        val opened = mutableListOf<String>()
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent { Celebrate(newSpecies, CelebrationActions(onAlbum = { region, series -> opened += "$region $series" })) }
        composeRule.mainClock.advanceTimeBy(500)
        composeRule.onRoot().performTouchInput { click(Offset(centerX, height * 0.92f)) }
        composeRule.mainClock.advanceTimeBy(100)
        assertEquals("it only skipped", emptyList<String>(), opened)
        composeRule.onNodeWithText("Afegeix-la a l’àlbum").performClick()
        composeRule.mainClock.advanceTimeBy(100)
        val series = (newSpecies as CelebrationUi.NewSpecies).seriesKey
        assertEquals(listOf("mediterranean_europe $series"), opened)
    }

    private fun capture(suffix: String, news: Map<String, CelebrationUi>, themes: List<Boolean> = listOf(false)) {
        var shown by mutableStateOf(news.entries.first() to false)
        composeRule.setContent { key(shown) { Shown(shown.first.value, shown.second) } }
        for (entry in news.entries) for (dark in themes) {
            shown = entry to dark
            composeRule.waitForIdle()
            // The sheet has a window of its own.
            composeRule.onAllNodes(isRoot()).onLast()
                .captureRoboImage("build/screenshots/celebrate-${entry.key}${if (dark) "-dark" else ""}$suffix.png")
        }
    }

    @Composable
    private fun Shown(news: CelebrationUi, dark: Boolean) = Column { SystemTheme(dark) { Celebrate(news, CelebrationActions()) } }
}
