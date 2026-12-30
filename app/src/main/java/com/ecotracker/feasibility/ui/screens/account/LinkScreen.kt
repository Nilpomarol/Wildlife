package com.wildlife.feasibility.ui.screens.account

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wildlife.feasibility.R
import com.wildlife.feasibility.data.RemoteUser
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.Step
import com.wildlife.feasibility.ui.album.StepList
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeSheet
import com.wildlife.feasibility.ui.album.WildlifeTextField
import com.wildlife.feasibility.ui.screens.records.PlainPage
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

enum class LinkProblem { EMPTY, NOT_FOUND, NOT_REACHED }

data class LinkUiState(
    val username: String = "",
    /** The username is being looked up on iNaturalist. */
    val linking: Boolean = false,
    /** About [username] as it is now. */
    val problem: LinkProblem? = null,
    /** The account with that username, until the user says whether it is theirs. */
    val found: RemoteUser? = null,
)

data class LinkActions(
    val onUsername: (String) -> Unit = {},
    val onFind: () -> Unit = {},
    val onYes: () -> Unit = {},
    val onNo: () -> Unit = {},
    val onCreateAccount: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Asks only for a username: `docs/style.md` §10.12. */
@Composable
fun LinkScreen(state: LinkUiState, actions: LinkActions) = PlainPage(stringResource(R.string.begin_link), actions.onBack) {
    var creating by rememberSaveable { mutableStateOf(false) }
    Column(
        Modifier.imePadding().verticalScroll(rememberScrollState()).navigationBarsPadding()
            .padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Small, bottom = WildlifeSpacing.Section),
        Arrangement.spacedBy(WildlifeSpacing.Card),
    ) {
        Form(state, actions)
        WildlifeButton(stringResource(R.string.begin_create), { creating = true }, secondary = true) {
            Icon(AlbumIcons.Plus, null, tint = AlbumTheme.colors.ink)
        }
        Promises()
    }
    if (creating) CreateAccountSheet(actions.onCreateAccount, onHave = { creating = false }) { creating = false }
    if (state.found != null) WildlifeSheet(stringResource(R.string.link_is_you), actions.onNo, opensFully = true) { Found(state.found, actions) }
}

@Composable
private fun Form(state: LinkUiState, actions: LinkActions) {
    val problem = when (state.problem) {
        null -> null
        LinkProblem.EMPTY -> stringResource(R.string.link_empty)
        LinkProblem.NOT_FOUND -> stringResource(R.string.link_not_found, state.username.trim())
        LinkProblem.NOT_REACHED -> stringResource(R.string.link_not_reached)
    }
    Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro)) {
        Text(stringResource(R.string.link_title), Modifier.semantics { heading() }, style = AlbumTheme.type.section)
        Text(stringResource(R.string.link_text), style = AlbumTheme.type.body)
    }
    WildlifeTextField(
        state.username, actions.onUsername, stringResource(R.string.link_username), hint = stringResource(R.string.link_username),
        error = problem, imeAction = ImeAction.Done, onAction = actions.onFind, icon = AlbumIcons.Person,
    )
    // The error takes the place of the help, so that nothing under it moves.
    Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
        val color = if (problem == null) AlbumTheme.colors.inkSoft else AlbumTheme.colors.number
        Icon(if (problem == null) AlbumIcons.Question else AlbumIcons.Close, null, Modifier.size(AlbumDimens.SmallIcon), tint = color)
        Text(
            problem ?: stringResource(R.string.link_where),
            Modifier.semantics { if (problem != null) liveRegion = LiveRegionMode.Polite },
            style = AlbumTheme.type.small, color = color, minLines = 2,
        )
    }
    WildlifeButton(
        stringResource(if (state.linking) R.string.link_searching else R.string.link), actions.onFind,
        Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    ) { Icon(AlbumIcons.Link, null, tint = AlbumTheme.colors.onButton) }
}

/** What the app does with the account and what it never does. */
@Composable
private fun Promises() = Column(
    Modifier.fillMaxWidth().background(AlbumTheme.colors.surface, AlbumShapes.Card).padding(WildlifeSpacing.Screen),
    Arrangement.spacedBy(WildlifeSpacing.Screen),
) {
    for ((icon, text) in listOf(
        AlbumIcons.Eye to R.string.link_public, AlbumIcons.NoEdit to R.string.link_read_only, AlbumIcons.Phone to R.string.link_on_phone,
    )) {
        Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(24.dp), tint = AlbumTheme.colors.number)
            Text(stringResource(text), style = AlbumTheme.type.body)
        }
    }
}

/** Another person can have a very similar username. */
@Composable
internal fun Found(user: RemoteUser, actions: LinkActions) = Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
    Row(
        Modifier.semantics(mergeDescendants = true) {}.padding(bottom = WildlifeSpacing.Small),
        Arrangement.spacedBy(WildlifeSpacing.Screen), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(88.dp).clip(CircleShape).background(AlbumTheme.colors.slot), Alignment.Center) {
            Icon(AlbumIcons.Person, null, Modifier.size(40.dp), tint = AlbumTheme.colors.inkSoft)
            if (user.photoUrl != null) AsyncImage(user.photoUrl, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        Column(Modifier.weight(1f)) {
            val login = stringResource(R.string.link_login, user.login)
            Text(user.name ?: login, style = AlbumTheme.type.cardNameTwo)
            if (user.name != null) Text(login, style = AlbumTheme.type.body, color = AlbumTheme.colors.inkSoft)
            Text(pluralStringResource(R.plurals.sightings, user.observations, user.observations), style = AlbumTheme.type.label)
        }
    }
    WildlifeButton(stringResource(R.string.link_yes), actions.onYes) { Icon(AlbumIcons.Check, null, tint = AlbumTheme.colors.onButton) }
    WildlifeButton(stringResource(R.string.link_no), actions.onNo, secondary = true)
}

/** How to begin without an account. iNaturalist makes it, on its own website. */
@Composable
internal fun CreateAccountSheet(onOpen: () -> Unit, onHave: () -> Unit, onDismiss: () -> Unit) =
    WildlifeSheet(stringResource(R.string.create_title), onDismiss, opensFully = true) { CreateAccount(onOpen, onHave) }

@Composable
internal fun CreateAccount(onOpen: () -> Unit, onHave: () -> Unit) = Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card)) {
    StepList(
        listOf(
            Step(AlbumIcons.Edit, stringResource(R.string.create_form), stringResource(R.string.create_form_text)),
            Step(AlbumIcons.Check, stringResource(R.string.create_confirm), stringResource(R.string.create_confirm_text)),
            Step(AlbumIcons.Link, stringResource(R.string.create_back), stringResource(R.string.create_back_text)),
        ),
        Modifier.padding(bottom = WildlifeSpacing.Small),
    )
    WildlifeButton(stringResource(R.string.create_open), onOpen) { Icon(AlbumIcons.INaturalist, null, tint = AlbumTheme.colors.onButton) }
    WildlifeButton(stringResource(R.string.create_have), onHave, secondary = true)
}
