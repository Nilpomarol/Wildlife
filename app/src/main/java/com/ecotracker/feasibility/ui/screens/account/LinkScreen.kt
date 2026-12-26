package com.wildlife.feasibility.ui.screens.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.album.IconCircle
import com.wildlife.feasibility.ui.album.WildlifeButton
import com.wildlife.feasibility.ui.album.WildlifeTextField
import com.wildlife.feasibility.ui.screens.collection.AlbumBackground
import com.wildlife.feasibility.ui.screens.collection.pageEnd
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

enum class LinkProblem { EMPTY, NOT_FOUND, NOT_REACHED }

data class LinkUiState(
    val username: String = "",
    /** The username is being looked up on iNaturalist. */
    val linking: Boolean = false,
    /** About [username] as it is now. */
    val problem: LinkProblem? = null,
)

/** Asks only for a username: `docs/style.md` §10.12. */
@Composable
fun LinkScreen(state: LinkUiState, onUsername: (String) -> Unit, onLink: () -> Unit, onBack: () -> Unit) = AlbumTheme {
    AlbumBackground {
        Column(Modifier.statusBarsPadding().imePadding()) {
            IconCircle(AlbumIcons.Back, stringResource(R.string.back), onBack, Modifier.padding(WildlifeSpacing.Micro))
            LazyColumn(contentPadding = pageEnd()) {
                item {
                    Column(
                        Modifier.padding(horizontal = WildlifeSpacing.Screen),
                        Arrangement.spacedBy(WildlifeSpacing.Card),
                    ) {
                        Form(state, onUsername, onLink)
                        val text = AlbumTheme.type.body
                        val color = AlbumTheme.colors.ink
                        Line(AlbumIcons.Check, stringResource(R.string.link_public), text, color, Modifier.padding(top = WildlifeSpacing.Section))
                        Line(AlbumIcons.Check, stringResource(R.string.link_read_only), text, color)
                        Line(AlbumIcons.Check, stringResource(R.string.link_on_phone), text, color)
                    }
                }
            }
        }
    }
}

@Composable
private fun Form(state: LinkUiState, onUsername: (String) -> Unit, onLink: () -> Unit) {
    val problem = when (state.problem) {
        null -> null
        LinkProblem.EMPTY -> stringResource(R.string.link_empty)
        LinkProblem.NOT_FOUND -> stringResource(R.string.link_not_found, state.username.trim())
        LinkProblem.NOT_REACHED -> stringResource(R.string.link_not_reached)
    }
    val label = stringResource(R.string.link_username)
    // It would split the name of iNaturalist.
    val title = AlbumTheme.type.pageTitle.copy(hyphens = Hyphens.None)
    Text(stringResource(R.string.link_title), Modifier.semantics { heading() }, style = title)
    Text(stringResource(R.string.link_text), style = AlbumTheme.type.lead)
    // The field says its name to screen readers by itself.
    Text(label, Modifier.padding(top = WildlifeSpacing.Small).clearAndSetSemantics {}, style = AlbumTheme.type.label)
    WildlifeTextField(state.username, onUsername, label, error = problem, imeAction = ImeAction.Done, onAction = onLink)
    if (problem != null) {
        Line(
            AlbumIcons.Close, problem, AlbumTheme.type.label, AlbumTheme.colors.number,
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
    WildlifeButton(
        stringResource(if (state.linking) R.string.link_searching else R.string.link), onLink,
        Modifier.padding(top = WildlifeSpacing.Small).semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun Line(icon: ImageVector, text: String, style: TextStyle, color: Color, modifier: Modifier = Modifier) =
    Row(modifier, Arrangement.spacedBy(WildlifeSpacing.Small)) {
        Icon(icon, null, Modifier.size(20.dp), tint = color)
        Text(text, style = style, color = color)
    }
