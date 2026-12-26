package com.wildlife.feasibility.ui.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.game.CelebratedSighting
import com.wildlife.feasibility.game.Celebration
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.Reward
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.screens.capture.CaptureScreen
import com.wildlife.feasibility.ui.screens.capture.CaptureUiState
import com.wildlife.feasibility.ui.screens.capture.SharedPhotoUi
import com.wildlife.feasibility.ui.screens.celebration.CelebrationCard
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import java.time.LocalDateTime
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Output lands in `app/build/screenshots/share-*.png` and `celebrate-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ShareAndCelebrateScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun share() {
        val photos = listOf(
            SharedPhotoUi("one", LocalDateTime.of(2026, 5, 12, 9, 30), hasLocation = true),
            SharedPhotoUi("two", LocalDateTime.of(2026, 5, 12, 9, 31), hasLocation = true),
        )
        capture(
            "share-1-empty" to { Share(CaptureUiState(accountLinked = false)) },
            "share-2-ready" to { Share(CaptureUiState(photos)) },
            "share-3-problems" to {
                Share(
                    CaptureUiState(
                        listOf(SharedPhotoUi("one", null, hasLocation = false)),
                        accountLinked = false,
                        message = "Some photos could not be opened.",
                    ),
                )
            },
            "share-4-large-text" to { LargeText { Share(CaptureUiState(photos)) } },
        )
    }

    @Test
    fun celebrate() {
        val robin = observation(1, "European robin", "Erithacus rubecula")
        val lynx = observation(2, "Iberian lynx", "Lynx pardinus").copy(qualityGrade = "research")
        val unknown = observation(3, null, null)
        val rewards = listOf(
            Reward(RewardType.OBSERVATION, 10, 1), Reward(RewardType.NEW_SPECIES, 100, 1),
            Reward(RewardType.REGIONAL_DISCOVERY, 100, 1),
        )
        val confirmed = listOf(Reward(RewardType.RESEARCH_GRADE, 50, 2))
        fun news(vararg sightings: CelebratedSighting) =
            Celebration.Sightings(sightings.toList(), progress, emptyList())
        val new = CelebratedSighting(robin, isNew = true, rewards)
        val researchGrade = CelebratedSighting(lynx, isNew = false, confirmed)
        val captive = CelebratedSighting(robin.copy(captive = true), isNew = true, emptyList())
        capture(
            "celebrate-1-history" to { Celebrate(Celebration.History(635, progress)) },
            "celebrate-2-new" to { Celebrate(news(new)) },
            "celebrate-3-confirmed" to { Celebrate(news(researchGrade)) },
            "celebrate-4-several" to {
                Celebrate(news(new, researchGrade, CelebratedSighting(unknown, true, rewards.take(1))))
            },
            "celebrate-5-captive" to { Celebrate(news(captive)) },
            "celebrate-6-large-text" to { LargeText { Celebrate(news(new)) } },
        )
    }

    private val progress = calculateProgress(
        List(12) { observation(it + 1L, null, null).copy(speciesId = it + 1L) },
        GameContent(emptyList(), emptyMap(), emptyMap()),
    )

    private fun capture(vararg scenes: Pair<String, @Composable () -> Unit>) {
        var scene by mutableStateOf(scenes.first().second)
        composeRule.setContent { WildlifeTheme { scene() } }
        scenes.forEach { (name, content) ->
            scene = content
            composeRule.waitForIdle()
            composeRule.onRoot().captureRoboImage("build/screenshots/$name.png")
        }
    }

    @Composable
    private fun Share(state: CaptureUiState) = CaptureScreen(
        state = state,
        onBack = {}, onChoosePhotos = {}, onRemovePhoto = {}, onShare = {}, onLinkAccount = {},
        onInstallINaturalist = {}, onUseWebsite = {}, onDismissNotInstalled = {},
    )

    @Composable
    private fun Celebrate(celebration: Celebration) = Box(Modifier.padding(24.dp)) {
        CelebrationCard(celebration, onDismiss = {}, onOpenCollection = {})
    }

    @Composable
    private fun LargeText(content: @Composable () -> Unit) = CompositionLocalProvider(
        LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f), content,
    )

    private fun observation(id: Long, name: String?, scientificName: String?) = Observation(
        id = id, uuid = "$id", observedOn = "2026-05-12", observedAtMs = null, createdAtMs = null,
        updatedAtMs = 0, qualityGrade = "needs_id", captive = false, latitude = null,
        longitude = null, obscured = false, placeIds = emptyList(), taxonId = id, speciesId = id,
        taxonRank = "species", scientificName = scientificName, commonName = name,
        iconicTaxon = null, photoUrl = null, photoLicence = null, photoAttribution = null,
    )
}
