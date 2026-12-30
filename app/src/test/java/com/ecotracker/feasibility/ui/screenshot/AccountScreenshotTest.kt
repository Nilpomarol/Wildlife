package com.wildlife.feasibility.ui.screenshot

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.wildlife.feasibility.data.RemoteUser
import com.wildlife.feasibility.ui.album.WildlifeSheetContent
import com.wildlife.feasibility.ui.screens.account.CreateAccount
import com.wildlife.feasibility.ui.screens.account.Found
import com.wildlife.feasibility.ui.screens.account.LinkActions
import com.wildlife.feasibility.ui.screens.account.LinkProblem
import com.wildlife.feasibility.ui.screens.account.LinkScreen
import com.wildlife.feasibility.ui.screens.account.LinkUiState
import com.wildlife.feasibility.ui.theme.AlbumTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Pictures of the page that links an account, in `app/build/screenshots/account-*.png`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class AccountScreenshotTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val states = mapOf(
        "start" to LinkUiState(),
        "linking" to LinkUiState("ocell", linking = true),
        "empty" to LinkUiState(problem = LinkProblem.EMPTY),
        "not-found" to LinkUiState("oscell", problem = LinkProblem.NOT_FOUND),
        "not-reached" to LinkUiState("ocell", problem = LinkProblem.NOT_REACHED),
        "found" to LinkUiState("ocell", found = RemoteUser(1, "ocell", "Ocell de Prova", null, 1_284)),
    )

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun phone() = capture("", states.keys + "create", themes = listOf(false, true))

    @Test
    @Config(sdk = [34], qualifiers = "en-w360dp-h640dp-xhdpi")
    fun smallPhoneInEnglish() = capture("-small-en", listOf("start", "not-found", "found", "create"))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h1400dp-xhdpi")
    fun veryLargeText() = capture("-very-large", listOf("start", "not-found", "found", "create"), 1.8f)

    @Test
    @Config(sdk = [34], qualifiers = "ca-w892dp-h412dp-land-xhdpi")
    fun landscape() = capture("-landscape", listOf("start"))

    @Test
    @Config(sdk = [34], qualifiers = "ca-w412dp-h892dp-xhdpi")
    fun aNameIsWrittenAndSent() {
        var state by mutableStateOf(LinkUiState())
        var sent = 0
        val done = mutableListOf<String>()
        composeRule.setContent {
            LinkScreen(
                state,
                LinkActions(
                    onUsername = { state = LinkUiState(it) }, onFind = { sent++ }, onYes = { done += "yes" },
                    onNo = {
                        done += "no"
                        state = state.copy(found = null)
                    },
                    onCreateAccount = { done += "create" },
                ),
            )
        }
        val field = composeRule.onNodeWithContentDescription("Nom d’usuari")

        field.performTextInput("ocell")
        assertEquals("ocell", state.username)
        composeRule.onNodeWithText("Enllaça").performClick()
        field.performImeAction()
        assertEquals(2, sent)

        state = state.copy(problem = LinkProblem.NOT_FOUND)
        val message = "iNaturalist no té cap usuari que es digui «ocell». Revisa com està escrit."
        composeRule.onNodeWithText(message).assertExists()
        field.assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, message))

        state = LinkUiState("ocell", found = RemoteUser(1, "ocell"))
        composeRule.onNodeWithText("@ocell").assertExists()
        composeRule.onNodeWithText("Sí, soc jo").performClick()
        composeRule.onNodeWithText("No, el torno a escriure").performClick()
        composeRule.onNodeWithText("Ets tu?").assertDoesNotExist()
        composeRule.onNodeWithText("Crea un compte").performScrollTo().performClick()
        composeRule.onNodeWithText("Ves al formulari").performClick()
        assertEquals(listOf("yes", "no", "create"), done)
    }

    private fun capture(
        suffix: String, names: Collection<String>, fontScale: Float = 1f, themes: List<Boolean> = listOf(false),
    ) {
        var shown by mutableStateOf(names.first() to false)
        composeRule.setContent {
            key(shown) {
                ScaledFont(fontScale) {
                    SystemTheme(dark = shown.second) {
                        val state = states[shown.first]
                        // A sheet is a window of its own, which the picture of the page leaves out.
                        AlbumTheme {
                            if (shown.first == "create") WildlifeSheetContent("Crea un compte a iNaturalist") { CreateAccount({}, {}) }
                            else if (state?.found != null) WildlifeSheetContent("Ets tu?") { Found(state.found!!, LinkActions()) }
                            else LinkScreen(state!!, LinkActions())
                        }
                    }
                }
            }
        }
        for (name in names) for (dark in themes) {
            shown = name to dark
            composeRule.waitForIdle()
            composeRule.onRoot().capturePage("build/screenshots/account-$name${if (dark) "-dark" else ""}$suffix.png")
        }
    }
}
