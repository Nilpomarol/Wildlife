package com.wildlife.feasibility.ui.screens.account

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.wildlife.feasibility.data.Account
import com.wildlife.feasibility.ui.components.WildlifeLoadingState
import com.wildlife.feasibility.ui.components.WildlifeScaffold
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.WildlifeTheme

data class AccountLinkUiState(
    val username: String = "",
    val account: Account? = null,
    /** The stored account is still being read. */
    val isLoading: Boolean = false,
    /** The username is being looked up on iNaturalist. */
    val linking: Boolean = false,
    val message: String? = null,
)

@Composable
fun AccountLinkScreen(
    state: AccountLinkUiState,
    onBack: () -> Unit,
    onUsernameChange: (String) -> Unit,
    onLink: () -> Unit,
    onDone: () -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onUnlink: () -> Unit,
) {
    var confirmUnlink by remember { mutableStateOf(false) }

    WildlifeScaffold(title = "Link iNaturalist", onBack = onBack) { innerPadding ->
        if (state.isLoading) {
            WildlifeLoadingState(label = "Opening your account…", modifier = Modifier.padding(innerPadding))
            return@WildlifeScaffold
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = WildlifeSpacing.Screen,
                end = WildlifeSpacing.Screen,
                bottom = WildlifeSpacing.Section,
            ),
            verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Screen),
        ) {
            item {
                Text(
                    text = "Wildlife only reads what is public on iNaturalist. It never asks for " +
                        "your password and cannot create, edit or delete observations.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WildlifeTheme.colors.mutedText,
                )
            }
            if (state.linking) {
                item { StatusCard("Looking for this account on iNaturalist…", loading = true) }
            } else if (state.message != null) {
                item { StatusCard(state.message, loading = false) }
            }
            item {
                if (state.account == null) {
                    UsernameContent(state, onUsernameChange, onLink)
                } else {
                    LinkedContent(
                        account = state.account,
                        onDone = onDone,
                        onOpenPublicProfile = onOpenPublicProfile,
                        onRequestUnlink = { confirmUnlink = true },
                    )
                }
            }
        }
    }

    if (confirmUnlink) {
        AlertDialog(
            onDismissRequest = { confirmUnlink = false },
            icon = { Icon(Icons.Outlined.Link, contentDescription = null) },
            title = { Text("Unlink ${state.account?.login.orEmpty()}?") },
            text = {
                Text(
                    "Your collection and XP disappear from this phone. Nothing changes on " +
                        "iNaturalist, and linking the account again brings them back.",
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmUnlink = false
                        onUnlink()
                    },
                ) { Text("Unlink", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { confirmUnlink = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun UsernameContent(
    state: AccountLinkUiState,
    onUsernameChange: (String) -> Unit,
    onLink: () -> Unit,
) {
    SectionCard {
        Text(
            text = "Your iNaturalist username",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        OutlinedTextField(
            value = state.username,
            onValueChange = onUsernameChange,
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.linking,
            singleLine = true,
            label = { Text("Username") },
            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onLink() }),
        )
        Button(onClick = onLink, modifier = Modifier.fillMaxWidth(), enabled = !state.linking) {
            Icon(Icons.Outlined.Link, contentDescription = null)
            Text("Link account", Modifier.padding(start = WildlifeSpacing.Small))
        }
        Text(
            text = "Every public observation you already have counts. The first download can take " +
                "a minute.",
            style = MaterialTheme.typography.bodySmall,
            color = WildlifeTheme.colors.mutedText,
        )
    }
}

@Composable
private fun LinkedContent(
    account: Account,
    onDone: () -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onRequestUnlink: () -> Unit,
) {
    SectionCard {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
        ) {
            Icon(
                imageVector = Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = WildlifeTheme.colors.confirmed,
            )
            Text("Linked account", style = MaterialTheme.typography.titleLarge)
        }
        AccountIdentity(login = account.login, userId = account.userId)
        Text(
            text = "Wildlife follows this account's public observations, even if the username changes.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Done") }
        OutlinedButton(
            onClick = { onOpenPublicProfile(account.login) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null)
            Text("Open public profile", Modifier.padding(start = WildlifeSpacing.Small))
        }
        TextButton(onClick = onRequestUnlink, modifier = Modifier.fillMaxWidth()) {
            Text("Unlink account", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun AccountIdentity(login: String, userId: Long) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Column(
            modifier = Modifier.padding(WildlifeSpacing.Card),
            verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
        ) {
            Text(login, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "iNaturalist user ID #$userId",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SectionCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Column(
            modifier = Modifier.padding(WildlifeSpacing.Card),
            verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            content = content,
        )
    }
}

@Composable
private fun StatusCard(message: String, loading: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(0.dp),
    ) {
        Row(
            modifier = Modifier.padding(WildlifeSpacing.Card),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.padding(WildlifeSpacing.Micro),
                    color = MaterialTheme.colorScheme.primary,
                    strokeWidth = 2.dp,
                )
            }
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF080B09, widthDp = 390, heightDp = 780)
@Composable
private fun AccountLinkUsernamePreview() = PreviewScreen(AccountLinkUiState(username = "naturalist"))

@Preview(showBackground = true, backgroundColor = 0xFF080B09, widthDp = 390, heightDp = 780)
@Composable
private fun AccountLinkNotFoundPreview() = PreviewScreen(
    AccountLinkUiState(
        username = "naturalsit",
        message = "iNaturalist has no user called “naturalsit”. Check the spelling and try again.",
    ),
)

@Preview(showBackground = true, backgroundColor = 0xFF080B09, widthDp = 390, heightDp = 780)
@Composable
private fun AccountLinkLinkedPreview() =
    PreviewScreen(AccountLinkUiState(account = Account(42, "naturalist")))

@Composable
private fun PreviewScreen(state: AccountLinkUiState) = WildlifeTheme {
    AccountLinkScreen(
        state = state,
        onBack = {}, onUsernameChange = {}, onLink = {}, onDone = {}, onOpenPublicProfile = {},
        onUnlink = {},
    )
}
