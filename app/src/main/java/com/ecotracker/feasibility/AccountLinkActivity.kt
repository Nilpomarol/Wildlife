package com.wildlife.feasibility

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Color
import android.net.Uri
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
import com.wildlife.feasibility.ui.screens.account.AccountLinkScreen
import com.wildlife.feasibility.ui.screens.account.AccountLinkUiState
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Chooses which public iNaturalist account to follow. The main screen then downloads it. */
class AccountLinkActivity : ComponentActivity() {
    private val repository by lazy { WildlifeRepository.get(this) }
    private var state by mutableStateOf(AccountLinkUiState(isLoading = true))

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.rgb(8, 11, 9)),
        )
        state = state.copy(username = savedInstanceState?.getString(KEY_USERNAME).orEmpty())
        lifecycleScope.launch {
            repository.account.collect { state = state.copy(account = it, isLoading = false) }
        }
        setContent {
            WildlifeTheme {
                AccountLinkScreen(
                    state = state,
                    onBack = ::finish,
                    onUsernameChange = { state = state.copy(username = it, message = null) },
                    onLink = ::link,
                    onDone = ::finish,
                    onOpenPublicProfile = { login ->
                        openUrl("https://www.inaturalist.org/people/$login")
                    },
                    onUnlink = ::unlink,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_USERNAME, state.username)
    }

    private fun link() {
        if (state.linking) return
        val username = state.username.trim()
        if (username.isEmpty()) {
            state = state.copy(message = "Enter your iNaturalist username.")
            return
        }
        state = state.copy(linking = true, message = null)
        lifecycleScope.launch {
            val message = try {
                val account = repository.linkAccount(username)
                if (account == null) {
                    "iNaturalist has no user called “$username”. Check the spelling and try again."
                } else {
                    null
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                "iNaturalist could not be reached. Check your connection and try again."
            }
            state = state.copy(linking = false, message = message)
        }
    }

    private fun unlink() {
        lifecycleScope.launch {
            repository.unlinkAccount()
            ObservationSyncScheduler.cancel(this@AccountLinkActivity)
            state = state.copy(username = "", message = "Account unlinked. Nothing changed on iNaturalist.")
        }
    }

    private fun openUrl(url: String) = try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        state = state.copy(message = "This phone has no web browser.")
    }

    private companion object {
        const val KEY_USERNAME = "account_username"
    }
}
