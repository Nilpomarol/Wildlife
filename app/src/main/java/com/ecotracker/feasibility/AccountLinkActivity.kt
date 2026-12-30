package com.wildlife.feasibility

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.screens.account.LinkActions
import com.wildlife.feasibility.ui.screens.account.LinkProblem
import com.wildlife.feasibility.ui.screens.account.LinkScreen
import com.wildlife.feasibility.ui.screens.account.LinkUiState
import com.wildlife.feasibility.ui.theme.LocalAppRegion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Chooses which public iNaturalist account to follow. The main screen then downloads it. */
class AccountLinkActivity : ComponentActivity() {
    private var state by mutableStateOf(LinkUiState())

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(newBase.withAppSettings())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        state = LinkUiState(username = savedInstanceState?.getString(KEY_USERNAME).orEmpty())
        val actions = LinkActions(
            onUsername = { state = LinkUiState(it) },
            onFind = ::find,
            onYes = ::link,
            onNo = { state = state.copy(found = null) },
            onCreateAccount = { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(INaturalistApp.WEB_SIGNUP_URL))) },
            onBack = ::finish,
        )
        val region = RegionContextStore(this).appRegion
        setContent {
            CompositionLocalProvider(LocalAppRegion provides region) {
                LinkScreen(state, actions)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_USERNAME, state.username)
    }

    private fun find() {
        if (state.linking) return
        val asked = state.username
        if (asked.isBlank()) {
            state = state.copy(problem = LinkProblem.EMPTY)
            return
        }
        state = state.copy(linking = true, problem = null)
        lifecycleScope.launch {
            val answer = try {
                val user = WildlifeRepository.get(this@AccountLinkActivity).findAccount(asked)
                LinkUiState(asked, problem = LinkProblem.NOT_FOUND.takeIf { user == null }, found = user)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                LinkUiState(asked, problem = LinkProblem.NOT_REACHED)
            }
            // The text may have changed while it was looking.
            if (state.username == asked) state = answer
        }
    }

    private fun link() {
        val user = state.found ?: return
        lifecycleScope.launch {
            WildlifeRepository.get(this@AccountLinkActivity).linkAccount(user)
            finish()
        }
    }

    private companion object {
        const val KEY_USERNAME = "account_username"
    }
}
