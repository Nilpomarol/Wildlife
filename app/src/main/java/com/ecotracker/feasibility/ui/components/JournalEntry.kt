package com.wildlife.feasibility.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wildlife.feasibility.ui.art.StampRing
import com.wildlife.feasibility.ui.theme.FieldStampStyle
import com.wildlife.feasibility.ui.theme.FieldTallyStyle
import com.wildlife.feasibility.ui.theme.WildlifeOutlineSubtle
import com.wildlife.feasibility.ui.theme.WildlifeTheme

/**
 * The surfaces of a *dated journal entry*, as opposed to the reference surfaces in
 * `FieldGuide.kt`.
 *
 * The distinction is the point of the design: Collection is the printed reference section
 * of the guide — plates in a grid, browsed by narrowing. Home is the loose dated page at
 * the front, where a ranger records what happened today. These components carry that
 * second voice: mounted photographs, typed datelines, stamped tallies, stacked slips.
 *
 * They share the page, the palette, the type and the header ground with the reference
 * surfaces. Nothing here re-decides those.
 */

// ---------------------------------------------------------------- masthead

// ---------------------------------------------------------------- mounted specimen

/**
 * A struck rubber stamp: the ring with its word across the middle.
 *
 * The label is set a little tighter than [FieldStampStyle] elsewhere, because the inner
 * ring is roughly 0.74 of [size] and a word has to clear it — at the default that is about
 * 47dp of room, which holds eight mono characters.
 */
@Composable
fun FieldStamp(
    label: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    /** Spoken instead of [label] where the stamped word is an abbreviation. */
    description: String = label,
) {
    // The ring grows with the type scale, because the word inside it does. Left fixed, a
    // scaled label spills past the stamp and out of whatever laid it out — the ring is
    // sized to clear the word, so it has to be measured in the same units.
    val ring = size * LocalDensity.current.fontScale.coerceIn(1f, 1.5f)
    Box(
        modifier.semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        StampRing(tint.copy(alpha = 0.85f), Modifier.size(ring))
        Text(
            label.uppercase(),
            style = FieldStampStyle.copy(fontSize = 9.sp, letterSpacing = 0.5.sp),
            color = tint,
            maxLines = 1,
        )
    }
}

/**
 * The journal's action: a stamped word in an olive pill.
 *
 * Deliberately not a Material button. A filled Material button is the single loudest way
 * for this page to stop reading as paper, and its label would be the only sentence-case
 * sans on a screen where every other control is a stamped word.
 */
@Composable
fun JournalButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    /** Draws the pill filled rather than outlined, for the one primary action on a page. */
    primary: Boolean = false,
    /**
     * Overrides the olive ink, for an action that is not part of the journal's ordinary
     * business — a destructive one. Not a decoration: an olive delete control reads as one
     * more thing to do, which is the wrong thing for the page to say about it.
     */
    accent: Color? = null,
    /** Optional selection semantics when the stamped action chooses one of a small set. */
    selected: Boolean? = null,
) {
    val colors = WildlifeTheme.colors
    val ink = accent ?: colors.oliveStrong
    val interaction = if (selected == null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    }
    Box(
        modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (primary) colors.oliveDark else Color.Transparent)
            .border(
                width = if (primary) 1.5.dp else 1.dp,
                color = ink.copy(alpha = if (primary) 0.85f else 0.45f),
                shape = RoundedCornerShape(8.dp),
            )
            .then(interaction)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label.uppercase(),
            style = FieldStampStyle,
            color = if (primary) colors.parchment else ink,
            maxLines = 1,
        )
    }
}

// ---------------------------------------------------------------- stacked slips

/**
 * One typed line of a record: a stamped label, a leader of dots, and its value.
 *
 * The leader is what makes it a form rather than a list row — the eye is carried across
 * the gap instead of jumping it.
 */
@Composable
fun RecordLine(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueTint: Color? = null,
) {
    val colors = WildlifeTheme.colors
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label.uppercase(), style = FieldStampStyle, color = colors.parchmentDim)
        Box(
            Modifier
                .weight(1f)
                .padding(horizontal = 7.dp)
                .height(1.dp)
                .background(WildlifeOutlineSubtle),
        )
        Text(value, style = FieldTallyStyle, color = valueTint ?: colors.parchment)
    }
}
