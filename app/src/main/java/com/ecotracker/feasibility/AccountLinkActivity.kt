package com.wildlife.feasibility

import android.content.Context
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.wildlife.feasibility.data.WildlifeRepository
import com.wildlife.feasibility.ui.screens.account.LinkProblem
import com.wildlife.feasibility.ui.screens.account.LinkScreen
import com.wildlife.feasibility.ui.screens.account.LinkUiState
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
        setContent {
            LinkScreen(state, onUsername = { state = LinkUiState(it) }, onLink = ::link, onBack = ::finish)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_USERNAME, state.username)
    }

    private fun link() {
        if (state.linking) return
        val asked = state.username
        if (asked.isBlank()) {
            state = state.copy(problem = LinkProblem.EMPTY)
            return
        }
        state = state.copy(linking = true, problem = null)
        lifecycleScope.launch {
            val problem = try {
                if (WildlifeRepository.get(this@AccountLinkActivity).linkAccount(asked) == null) LinkProblem.NOT_FOUND else null
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                LinkProblem.NOT_REACHED
            }
            if (problem == null) finish() else state = LinkUiState(asked, problem = problem)
        }
    }

    private companion object {
        const val KEY_USERNAME = "account_username"
    }
}
