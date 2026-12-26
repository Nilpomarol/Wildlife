package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.ui.screens.account.AccountLinkScreen
import com.wildlife.feasibility.ui.screens.account.AccountLinkUiState
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Output lands in `app/build/screenshots/account-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
    fun account() = capture(
        "account-1-start" to { Link(AccountLinkUiState()) },
        "account-2-not-found" to {
            Link(
                AccountLinkUiState(
                    username = "naturalsit",
                    message = "iNaturalist has no user called “naturalsit”. Check the spelling and try again.",
                ),
            )
        },
        "account-3-linked" to { Link(AccountLinkUiState(account = Account(42, "naturalist"))) },
        "account-4-large-text" to { LargeText { Link(AccountLinkUiState()) } },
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
    private fun Link(state: AccountLinkUiState) = AccountLinkScreen(
        state = state,
        onBack = {}, onUsernameChange = {}, onLink = {}, onDone = {}, onOpenPublicProfile = {},
        onUnlink = {},
    )

    @Composable
    private fun LargeText(content: @Composable () -> Unit) = CompositionLocalProvider(
        LocalDensity provides Density(LocalDensity.current.density, fontScale = 2f), content,
    )
}
