package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * One line on a page that has content: offline, old data, a failed download. The content stays.
 * With large text the action goes under the sentence.
 */
@Composable
fun WildlifeStrip(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val under = LocalDensity.current.fontScale >= LARGE_TEXT
    Column(
        modifier
            .fillMaxWidth()
            .background(AlbumTheme.colors.surface, AlbumShapes.Card)
            .heightIn(min = AlbumDimens.Target)
            .padding(start = WildlifeSpacing.Card, end = WildlifeSpacing.Micro),
    ) {
        Row(Modifier.heightIn(min = AlbumDimens.Target), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = AlbumTheme.colors.inkSoft)
            Text(
                text,
                Modifier.weight(1f).padding(start = 10.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
                style = AlbumTheme.type.small,
                color = AlbumTheme.colors.ink,
            )
            if (action != null && !under) TextLink(action, onAction)
        }
        if (action != null && under) TextLink(action, onAction, Modifier.padding(start = 22.dp))
    }
}

/**
 * Something about the page that deserves more than a line: an icon in a circle, a title and a text.
 *
 * @param onClick opens it. Without it, the panel only tells something and may have an [action].
 */
@Composable
fun IconPanel(
    icon: ImageVector,
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = AlbumTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(colors.surface, AlbumShapes.Card)
            .clip(AlbumShapes.Card)
            .then(
                if (onClick == null) Modifier
                else Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick),
            )
            .padding(WildlifeSpacing.Card),
        Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(AlbumDimens.Target).background(colors.page, CircleShape), Alignment.Center) {
            Icon(icon, null, Modifier.size(24.dp), tint = colors.number)
        }
        Column(Modifier.weight(1f)) {
            Text(title, style = AlbumTheme.type.series, color = colors.ink)
            Text(text, Modifier.padding(top = WildlifeSpacing.Micro), style = AlbumTheme.type.small, color = colors.inkSoft)
            // The space inside the link lines it up with the text.
            if (action != null) TextLink(action, onAction, Modifier.offset(x = -WildlifeSpacing.Small))
        }
        if (onClick != null) Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = colors.inkSoft)
    }
}

/**
 * What is loading, over still shapes where the cards will be. Nothing in it moves.
 *
 * @param columns as many as the page will have.
 * @param large the page begins with one large card.
 */
@Composable
fun WildlifeLoading(text: String, modifier: Modifier = Modifier, columns: Int = rememberSpeciesColumns(3).count, large: Boolean = false) {
    val slot = AlbumTheme.colors.slot
    Column(
        modifier.fillMaxWidth().padding(WildlifeSpacing.Screen),
        verticalArrangement = Arrangement.spacedBy(AlbumDimens.GridRowGap),
    ) {
        Text(text, style = AlbumTheme.type.body, color = AlbumTheme.colors.inkSoft)
        if (large) Spacer(Modifier.fillMaxWidth().aspectRatio(1.1f).background(slot, AlbumShapes.Large))
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridColumnGap)) {
                repeat(columns) { Spacer(Modifier.weight(1f).aspectRatio(1f).background(slot, AlbumShapes.Card)) }
            }
        }
    }
}

/**
 * A page, or a part of one, that has no content: what will be here or what to do.
 *
 * @param icon for a whole page with nothing in it, which then has it all in the middle.
 */
@Composable
fun WildlifeMessage(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    icon: ImageVector? = null,
    actionIcon: ImageVector? = null,
) {
    val align = if (icon == null) TextAlign.Start else TextAlign.Center
    Column(
        modifier.fillMaxWidth().then(if (icon == null) Modifier else Modifier.fillMaxHeight().verticalScroll(rememberScrollState()))
            .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Large),
        if (icon == null) Arrangement.Top else Arrangement.Center,
        if (icon == null) Alignment.Start else Alignment.CenterHorizontally,
    ) {
        if (icon != null) {
            Box(
                Modifier.padding(bottom = WildlifeSpacing.Screen).size(88.dp).background(AlbumTheme.colors.surface, CircleShape),
                Alignment.Center,
            ) { Icon(icon, null, Modifier.size(40.dp), tint = AlbumTheme.colors.number) }
        }
        Text(
            title,
            Modifier.semantics { heading() },
            style = AlbumTheme.type.section,
            color = AlbumTheme.colors.ink,
            textAlign = align,
        )
        Text(
            text,
            Modifier.padding(top = WildlifeSpacing.Small),
            style = AlbumTheme.type.lead,
            color = AlbumTheme.colors.ink,
            textAlign = align,
        )
        if (action != null) {
            WildlifeButton(
                action, onAction, Modifier.padding(top = WildlifeSpacing.Section),
                icon = actionIcon?.let { { Icon(it, null, tint = AlbumTheme.colors.onButton) } },
            )
        }
    }
}
