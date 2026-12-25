package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
            .background(AlbumTheme.colors.surface, AlbumShapes.Panel)
            .heightIn(min = AlbumDimens.Target)
            .padding(start = WildlifeSpacing.Card, end = WildlifeSpacing.Micro),
    ) {
        Row(Modifier.heightIn(min = AlbumDimens.Target), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, Modifier.size(20.dp), tint = AlbumTheme.colors.inkSoft)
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

/** What is loading, over still shapes where the cards will be. Nothing in it moves. */
@Composable
fun WildlifeLoading(text: String, modifier: Modifier = Modifier) {
    val slot = AlbumTheme.colors.slot
    Column(
        modifier.fillMaxWidth().padding(WildlifeSpacing.Screen),
        verticalArrangement = Arrangement.spacedBy(AlbumDimens.GridRowGap),
    ) {
        Text(text, style = AlbumTheme.type.body, color = AlbumTheme.colors.inkSoft)
        repeat(3) {
            Row(horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridColumnGap)) {
                repeat(3) { Spacer(Modifier.weight(1f).aspectRatio(0.8f).background(slot, AlbumShapes.Card)) }
            }
        }
    }
}

/** A page, or a part of one, that has no content: what will be here or what to do. */
@Composable
fun WildlifeMessage(
    title: String,
    text: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    Column(modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Large)) {
        Text(
            title,
            Modifier.semantics { heading() },
            style = AlbumTheme.type.section,
            color = AlbumTheme.colors.ink,
        )
        Text(
            text,
            Modifier.padding(top = WildlifeSpacing.Small),
            style = AlbumTheme.type.lead,
            color = AlbumTheme.colors.ink,
        )
        if (action != null) WildlifeButton(action, onAction, Modifier.padding(top = WildlifeSpacing.Section))
    }
}
