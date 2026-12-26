package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.art.TaxonSilhouette
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumFixedColors
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** A full-width button. One screen has one main button; the others are [secondary]. */
@Composable
fun WildlifeButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, secondary: Boolean = false) {
    val colors = AlbumTheme.colors
    val look = if (secondary) {
        Modifier.border(AlbumDimens.Outline, colors.ink, AlbumShapes.Control)
    } else {
        Modifier.background(colors.button, AlbumShapes.Control)
    }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = AlbumDimens.ButtonHeight)
            .then(look)
            .clip(AlbumShapes.Control)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Card),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = AlbumTheme.type.button,
            color = if (secondary) colors.ink else colors.onButton,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * Two or three exclusive views of the same thing. They go one under another with very large text.
 *
 * @param onPanel true on a sheet or another quiet panel, where the page colour makes them visible.
 */
@Composable
fun SegmentedTabs(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onPanel: Boolean = false,
) {
    val group = modifier
        .fillMaxWidth()
        .background(if (onPanel) AlbumTheme.colors.page else AlbumTheme.colors.surface, AlbumShapes.Tabs)
        .padding(3.dp)
        .selectableGroup()
    if (LocalDensity.current.fontScale >= VERY_LARGE_TEXT) {
        Column(group) {
            options.forEachIndexed { i, text -> Tab(text, i == selected, { onSelect(i) }, Modifier.fillMaxWidth()) }
        }
    } else {
        Row(group) {
            options.forEachIndexed { i, text -> Tab(text, i == selected, { onSelect(i) }, Modifier.weight(1f)) }
        }
    }
}

@Composable
private fun Tab(text: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier) {
    val colors = AlbumTheme.colors
    Box(
        modifier
            .heightIn(min = AlbumDimens.Target)
            .clip(AlbumShapes.Tab)
            .then(if (selected) Modifier.background(colors.button) else Modifier)
            .selectable(selected, role = Role.Tab, onClick = onSelect)
            .padding(horizontal = 6.dp, vertical = WildlifeSpacing.Small),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = AlbumTheme.type.label,
            color = if (selected) colors.onButton else colors.inkSoft,
            textAlign = TextAlign.Center,
        )
    }
}

/** @param group the animal group whose mark goes before the text, if any. */
data class FilterOption(val text: String, val group: String? = null, val count: Int? = null)

/**
 * A row of filters that scrolls sideways. The selected one has an outline.
 *
 * @param start the space before the first one, smaller when something else goes before the row.
 */
@Composable
fun FilterRow(
    options: List<FilterOption>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    start: Dp = WildlifeSpacing.Screen,
) {
    val colors = AlbumTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = start, end = WildlifeSpacing.Screen)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
    ) {
        options.forEachIndexed { i, option ->
            val color = if (i == selected) colors.ink else colors.inkSoft
            Row(
                Modifier
                    .sizeIn(minWidth = AlbumDimens.Target, minHeight = AlbumDimens.Target)
                    .clip(AlbumShapes.Control)
                    .then(
                        if (i != selected) Modifier
                        else Modifier.border(AlbumDimens.Outline, colors.ink, AlbumShapes.Control),
                    )
                    .selectable(i == selected, role = Role.Tab, onClick = { onSelect(i) })
                    .padding(horizontal = WildlifeSpacing.Card),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (option.group != null) {
                    TaxonSilhouette(option.group, color, Modifier.size(width = 26.dp, height = 17.dp))
                }
                Text(option.text, style = AlbumTheme.type.label, color = color)
                if (option.count != null) {
                    Text(option.count.toString(), style = AlbumTheme.type.credit, color = color)
                }
            }
        }
    }
}

/** @param floating true over a picture, where it needs a background. */
@Composable
fun IconCircle(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    floating: Boolean = false,
) {
    val colors = AlbumTheme.colors
    Box(
        modifier
            .size(AlbumDimens.Target)
            .clip(CircleShape)
            .then(if (floating) Modifier.background(colors.surface) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, description, tint = colors.ink) }
}

/**
 * The heading of a section, with the space above and below it.
 *
 * @param action text that opens the rest, such as "All".
 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = WildlifeSpacing.Screen)
            // With the space around the text, sections are 32dp apart.
            .padding(top = WildlifeSpacing.Large - WildlifeSpacing.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            Modifier
                .weight(1f)
                .padding(vertical = WildlifeSpacing.Card)
                .semantics { heading() },
            style = AlbumTheme.type.section,
            color = AlbumTheme.colors.ink,
        )
        if (action != null) {
            Row(
                Modifier
                    .sizeIn(minWidth = AlbumDimens.Target, minHeight = AlbumDimens.Target)
                    .clickable(role = Role.Button, onClick = onAction),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(action, style = AlbumTheme.type.label, color = AlbumTheme.colors.inkSoft)
                Icon(AlbumIcons.Next, null, Modifier.size(17.dp), tint = AlbumTheme.colors.inkSoft)
            }
        }
    }
}

/** An underlined text that does something. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier
            .sizeIn(minWidth = AlbumDimens.Target, minHeight = AlbumDimens.Target)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = WildlifeSpacing.Small),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            style = AlbumTheme.type.label.copy(textDecoration = TextDecoration.Underline),
            color = AlbumTheme.colors.ink,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * One dot per step, for 2 to 12 steps. Nothing for other totals: the count next to it, which is
 * also what screen readers hear, is enough.
 */
@Composable
fun ProgressDots(done: Int, total: Int, modifier: Modifier = Modifier) {
    if (total !in 2..12) return
    val ink = AlbumTheme.colors.ink
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(3.5.dp)) {
        repeat(total) { step ->
            Box(
                Modifier.size(8.dp).drawBehind {
                    val line = AlbumDimens.Dash.toPx()
                    if (step < done) drawCircle(ink) else {
                        drawCircle(
                            ink, radius = (size.minDimension - line) / 2,
                            center = Offset(size.width / 2, size.height / 2), style = Stroke(line),
                        )
                    }
                },
            )
        }
    }
}

/** How much of something there is, from 0 to 1. The number next to it is what screen readers hear. */
@Composable
fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(AlbumDimens.Bar).background(AlbumTheme.colors.line, CircleShape)) {
        Box(Modifier.fillMaxWidth(fraction).height(AlbumDimens.Bar).background(AlbumTheme.colors.accent, CircleShape))
    }
}

/**
 * One line of a list of things to complete, such as a series.
 *
 * @param checked marks the one the user has chosen.
 * @param note a small text under the bar.
 */
@Composable
fun ProgressLine(
    title: String, done: Int, total: Int, modifier: Modifier = Modifier, checked: Boolean = false, note: String? = null,
) {
    val colors = AlbumTheme.colors
    Column(modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen)) {
        Row(
            Modifier.padding(top = 13.dp, bottom = WildlifeSpacing.Micro),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
        ) {
            Row(Modifier.weight(1f), Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f, fill = false), style = AlbumTheme.type.label)
                if (checked) Icon(AlbumIcons.Check, null, Modifier.size(20.dp))
            }
            Text(stringResource(R.string.count_of, done, total), style = AlbumTheme.type.small, color = colors.inkSoft)
        }
        ProgressBar(done.toFloat() / total)
        if (note != null) Text(note, Modifier.padding(top = WildlifeSpacing.Micro), style = AlbumTheme.type.small)
        HorizontalDivider(Modifier.padding(top = 13.dp), color = colors.line)
    }
}

/**
 * A plain row with a line under it: a name, and what it has now. With large text the second goes below.
 *
 * @param onClick null when the row only tells something.
 */
@Composable
fun ListRow(
    title: String,
    detail: String = "",
    modifier: Modifier = Modifier,
    detailStyle: TextStyle = AlbumTheme.type.body,
    onClick: (() -> Unit)? = null,
) {
    val colors = AlbumTheme.colors
    val under = LocalDensity.current.fontScale >= LARGE_TEXT
    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
                else Modifier.semantics(mergeDescendants = true) {},
            )
            .padding(horizontal = WildlifeSpacing.Screen),
    ) {
        Row(
            Modifier.heightIn(min = AlbumDimens.ButtonHeight).padding(vertical = WildlifeSpacing.Small),
            Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = AlbumTheme.type.label, color = colors.ink)
                if (under && detail.isNotEmpty()) Text(detail, style = detailStyle, color = colors.inkSoft)
            }
            if (!under && detail.isNotEmpty()) {
                Text(
                    detail, Modifier.widthIn(max = 200.dp), style = detailStyle, color = colors.inkSoft,
                    textAlign = TextAlign.End,
                )
            }
            if (onClick != null) Icon(AlbumIcons.Next, null, Modifier.size(20.dp), tint = colors.inkSoft)
        }
        HorizontalDivider(color = colors.line)
    }
}

/**
 * One line of a short list of things to know. The list ends with a line of its own.
 *
 * @param onClick null when it only tells something.
 */
@Composable
fun FactRow(icon: ImageVector, text: String, onClickLabel: String? = null, onClick: (() -> Unit)? = null) {
    val colors = AlbumTheme.colors
    HorizontalDivider(color = colors.line)
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (onClick == null) Modifier
                else Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick),
            )
            .heightIn(min = AlbumDimens.Target)
            .padding(vertical = WildlifeSpacing.Card),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(24.dp), tint = colors.inkSoft)
        Text(
            text,
            style = AlbumTheme.type.body.copy(textDecoration = TextDecoration.Underline.takeIf { onClick != null }),
        )
    }
}

/** One of several exclusive options on a sheet. The selected one has a tick. */
@Composable
fun ChoiceRow(text: String, selected: Boolean, onSelect: () -> Unit, icon: (@Composable () -> Unit)? = null) = Row(
    Modifier
        .fillMaxWidth()
        .heightIn(min = AlbumDimens.Target)
        .selectable(selected, role = Role.RadioButton, onClick = onSelect)
        .padding(vertical = if (icon == null) 0.dp else WildlifeSpacing.Micro),
    Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
) {
    icon?.invoke()
    Text(text, Modifier.weight(1f), style = if (selected) AlbumTheme.type.label else AlbumTheme.type.body)
    if (selected) Icon(AlbumIcons.Check, null)
}

/**
 * One line to write in.
 *
 * @param description what it is for, which screen readers say.
 * @param error what is wrong with the text. The caller also writes it under the field.
 * @param end what goes inside, after the text.
 */
@Composable
fun WildlifeTextField(
    text: String,
    onText: (String) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    hint: String = "",
    error: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    onAction: () -> Unit = {},
    end: @Composable () -> Unit = {},
) {
    val colors = AlbumTheme.colors
    var focused by remember { mutableStateOf(false) }
    val edge = if (error != null) colors.number else if (focused) colors.ink else null
    BasicTextField(
        text,
        onText,
        modifier
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                contentDescription = description
                if (error != null) error(error)
            },
        textStyle = AlbumTheme.type.lead.copy(color = colors.ink),
        singleLine = true,
        cursorBrush = SolidColor(colors.number),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = imeAction),
        keyboardActions = KeyboardActions { onAction() },
        decorationBox = { field ->
            Row(
                Modifier
                    .heightIn(min = AlbumDimens.ButtonHeight)
                    .background(colors.surface, AlbumShapes.Control)
                    .then(if (edge != null) Modifier.border(AlbumDimens.Outline, edge, AlbumShapes.Control) else Modifier)
                    .padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (text.isEmpty()) Text(hint, style = AlbumTheme.type.lead, color = colors.inkSoft, maxLines = 1)
                    field()
                }
                end()
            }
        },
    )
}

/**
 * A sheet from the bottom, for a choice that does not deserve a screen.
 *
 * @param opensFully true when it ends in a button that must be in view.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WildlifeSheet(
    title: String, onDismiss: () -> Unit, opensFully: Boolean = false, content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = opensFully),
        shape = AlbumShapes.Sheet,
        containerColor = AlbumTheme.colors.surface,
        contentColor = AlbumTheme.colors.ink,
        scrimColor = AlbumFixedColors.Scrim,
        dragHandle = null,
    ) { WildlifeSheetContent(title, Modifier.verticalScroll(rememberScrollState()), content) }
}

/** What is inside [WildlifeSheet], on its own for previews. */
@Composable
internal fun WildlifeSheetContent(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Section),
    ) {
        Text(
            title,
            Modifier.padding(bottom = WildlifeSpacing.Card).semantics { heading() },
            style = AlbumTheme.type.section,
            color = AlbumTheme.colors.ink,
        )
        content()
    }
}
