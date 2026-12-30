package com.wildlife.feasibility.ui.album

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.expand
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
import com.wildlife.feasibility.ui.theme.AlbumMotion
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.StateColors
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import kotlin.math.abs
import kotlin.math.floor

/**
 * A full-width button. One screen has one main button; the others are [secondary].
 *
 * @param danger for the last step of deleting something.
 */
@Composable
fun WildlifeButton(
    text: String, onClick: () -> Unit, modifier: Modifier = Modifier, secondary: Boolean = false,
    danger: Boolean = false, enabled: Boolean = true,
    icon: (@Composable () -> Unit)? = null,
) {
    val colors = AlbumTheme.colors
    val look = if (secondary) {
        Modifier.border(AlbumDimens.Outline, colors.ink, AlbumShapes.Large)
    } else {
        Modifier.background(if (danger) colors.problem.ink else colors.button, AlbumShapes.Large)
    }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = AlbumDimens.ButtonHeight)
            .alpha(if (enabled) 1f else 0.4f)
            .then(look)
            .clip(AlbumShapes.Large)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Card),
        Arrangement.spacedBy(WildlifeSpacing.Small, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        icon?.invoke()
        Text(
            text,
            style = AlbumTheme.type.button,
            color = if (secondary) colors.ink else if (danger) colors.problem.fill else colors.onButton,
            textAlign = TextAlign.Center,
        )
    }
}

/** One of two or three doors to other pages, side by side, or one alone with an [arrow]. The size comes from the [modifier]. */
@Composable
fun DoorButton(
    icon: ImageVector, title: String, detail: String, onClick: () -> Unit, modifier: Modifier = Modifier, arrow: Boolean = false,
) {
    val colors = AlbumTheme.colors
    Row(
        modifier
            .heightIn(min = AlbumDimens.ButtonHeight)
            .background(colors.button, AlbumShapes.Large)
            .clip(AlbumShapes.Large)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(WildlifeSpacing.Card),
        Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(28.dp), tint = colors.onButton)
        Column(Modifier.weight(1f)) {
            Text(title, style = AlbumTheme.type.button, color = colors.onButton)
            Text(detail, style = AlbumTheme.type.credit, color = colors.onButton)
        }
        if (arrow) Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = colors.onButton)
    }
}

/** The main action of a panel, next to its title. [description] says all of it to a screen reader. */
@Composable
fun SmallButton(icon: ImageVector, text: String, description: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AlbumTheme.colors
    Row(
        modifier
            .heightIn(min = AlbumDimens.Target)
            .slimBackground(colors.button)
            .clip(AlbumShapes.Large)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = WildlifeSpacing.Card),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = colors.onButton)
        Text(text, Modifier.semantics { contentDescription = description }, style = AlbumTheme.type.label, color = colors.onButton)
    }
}

/**
 * Two or three exclusive views of the same thing. The mark slides to the selected one. They go one
 * under another with very large text, and then it does not slide.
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
    val mark = AlbumTheme.colors.button
    val track = if (onPanel) AlbumTheme.colors.page else AlbumTheme.colors.surface
    if (LocalDensity.current.fontScale >= VERY_LARGE_TEXT) {
        Column(modifier.fillMaxWidth().background(track, AlbumShapes.Large).padding(TRACK_EDGE).selectableGroup()) {
            options.forEachIndexed { i, text ->
                val look = if (i == selected) Modifier.background(mark, AlbumShapes.Card) else Modifier
                Tab(text, i == selected, { onSelect(i) }, Modifier.fillMaxWidth().then(look)) { if (i == selected) 1f else 0f }
            }
        }
    } else {
        SlidingRow(options.size, selected, track, modifier.fillMaxWidth()) { i, under ->
            Tab(options[i], i == selected, { onSelect(i) }, Modifier.weight(1f), under)
        }
    }
}

/**
 * [SegmentedTabs] with icons, small enough to go beside a heading.
 *
 * @param options each icon with what a screen reader says.
 */
@Composable
fun IconTabs(options: List<Pair<ImageVector, String>>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AlbumTheme.colors
    SlidingRow(options.size, selected, colors.surface, modifier) { i, _ ->
        val (icon, description) = options[i]
        Box(
            Modifier.size(AlbumDimens.Target).clip(AlbumShapes.Card).selectable(i == selected, role = Role.Tab) { onSelect(i) },
            Alignment.Center,
        ) {
            Icon(icon, description, Modifier.size(AlbumDimens.SmallIcon), tint = if (i == selected) colors.onButton else colors.ink)
        }
    }
}

/** Options of the same width over a mark that slides to the selected one. */
@Composable
private fun SlidingRow(
    count: Int, selected: Int, track: Color, modifier: Modifier, option: @Composable RowScope.(i: Int, under: () -> Float) -> Unit,
) {
    val mark = AlbumTheme.colors.button
    val at by animateFloatAsState(selected.toFloat(), tween(AlbumMotion.SWITCH_MS), label = "tab")
    Row(
        modifier.slimBackground(track).drawBehind {
            val edge = TRACK_EDGE.toPx()
            val top = AlbumDimens.SlimInset.toPx() + edge
            val width = (size.width - 2 * edge) / count
            drawRoundRect(
                mark, Offset(edge + width * at, top), Size(width, size.height - 2 * top),
                CornerRadius(AlbumShapes.Card.topStart.toPx(size, this)),
            )
        }.padding(horizontal = TRACK_EDGE).selectableGroup(),
    ) { repeat(count) { i -> option(i) { 1 - abs(at - i) } } }
}

/** @param under how much of the mark is behind it, up to 1. */
@Composable
private fun Tab(text: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier, under: () -> Float) {
    val colors = AlbumTheme.colors
    Box(
        modifier
            .heightIn(min = AlbumDimens.Target)
            .clip(AlbumShapes.Card)
            .selectable(selected, role = Role.Tab, onClick = onSelect)
            .padding(horizontal = 6.dp, vertical = WildlifeSpacing.Small),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text, style = AlbumTheme.type.label.copy(textAlign = TextAlign.Center),
            color = { lerp(colors.inkSoft, colors.onButton, under().coerceIn(0f, 1f)) },
        )
    }
}

/** The background of a control that looks lower than the 48dp it takes. */
private fun Modifier.slimBackground(color: Color, edge: Color? = null) = drawBehind {
    val inset = AlbumDimens.SlimInset.toPx()
    val room = Size(size.width, size.height - 2 * inset)
    val corner = CornerRadius(AlbumShapes.Large.topStart.toPx(room, this))
    drawRoundRect(color, Offset(0f, inset), room, corner)
    if (edge != null) {
        val line = AlbumDimens.Outline.toPx()
        drawRoundRect(
            edge, Offset(line / 2, inset + line / 2), Size(room.width - line, room.height - line), corner, Stroke(line),
        )
    }
}

/** Between the edge of a switch and its mark. */
private val TRACK_EDGE = 3.dp

/** From the middle of a filter to the line under it. */
private val UNDERLINE = 14.dp

/** @param group the animal group whose mark goes before the text, if any. */
data class FilterOption(val text: String, val group: String? = null, val count: Int? = null)

/**
 * A row of filters that scrolls sideways. The selected one has its text and its mark in colour, and a line under them.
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
            // The text of the first one, and not its target, begins where the page does.
            .padding(horizontal = start - WildlifeSpacing.Small)
            .selectableGroup(),
    ) {
        options.forEachIndexed { i, option ->
            val color = if (i == selected) colors.accent else colors.inkSoft
            Row(
                Modifier
                    .sizeIn(minWidth = AlbumDimens.Target, minHeight = AlbumDimens.Target)
                    .clip(AlbumShapes.Large)
                    .selectable(i == selected, role = Role.Tab, onClick = { onSelect(i) })
                    .padding(horizontal = WildlifeSpacing.Small)
                    .drawBehind {
                        if (i != selected) return@drawBehind
                        val y = size.height / 2 + UNDERLINE.toPx()
                        drawLine(color, Offset(0f, y), Offset(size.width, y), AlbumDimens.Outline.toPx())
                    },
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

/**
 * @param floating true over a picture, where it needs a background.
 * @param small the same on a small picture. It looks smaller, but not to the finger.
 */
@Composable
fun IconCircle(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    floating: Boolean = false,
    small: Boolean = false,
) {
    val colors = AlbumTheme.colors
    Box(
        modifier
            .size(AlbumDimens.Target)
            .clip(CircleShape)
            .then(if (floating) Modifier.background(colors.surface) else Modifier)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (small) Box(Modifier.size(28.dp).background(colors.surface, CircleShape))
        Icon(icon, description, if (small) Modifier.size(18.dp) else Modifier, tint = colors.ink)
    }
}

/** A step of something that takes a while. */
data class Step(val icon: ImageVector, val title: String, val text: String)

/** What will happen, one step under another. */
@Composable
fun StepList(steps: List<Step>, modifier: Modifier = Modifier) = Column(
    modifier.fillMaxWidth(),
) {
    val colors = AlbumTheme.colors
    steps.forEachIndexed { i, step ->
        Row(Modifier.height(IntrinsicSize.Min), Arrangement.spacedBy(WildlifeSpacing.Screen)) {
            Column(Modifier.fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(STEP).background(colors.button, CircleShape), Alignment.Center) {
                    Icon(step.icon, null, Modifier.size(28.dp), tint = colors.onButton)
                }
                if (i < steps.lastIndex) Box(Modifier.width(AlbumDimens.Outline).weight(1f).background(colors.line))
            }
            Column(
                Modifier.weight(1f).heightIn(min = STEP).padding(bottom = if (i < steps.lastIndex) WildlifeSpacing.Large else 0.dp)
                    .semantics(mergeDescendants = true) {},
                Arrangement.spacedBy(WildlifeSpacing.Micro),
            ) {
                Text(step.title, style = AlbumTheme.type.cardNameTwo)
                Text(step.text, style = AlbumTheme.type.body, color = colors.inkSoft)
            }
        }
    }
}

private val STEP = 52.dp

/** How far something has gone, in a few words side by side. The first [done] of the [steps] have a tick. */
@Composable
fun StepLine(steps: List<String>, done: Int, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth()) {
    val colors = AlbumTheme.colors
    steps.forEachIndexed { i, step ->
        val reached = i < done
        val description = stringResource(if (reached) R.string.shared_step_done else R.string.shared_step_to_do, step)
        Column(
            Modifier.weight(1f).clearAndSetSemantics { contentDescription = description },
            Arrangement.spacedBy(WildlifeSpacing.Micro), Alignment.CenterHorizontally,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val line = Modifier.weight(1f).height(AlbumDimens.Outline)
                Box(line.background(if (i == 0) Color.Transparent else if (reached) colors.ink else colors.line))
                Box(
                    Modifier.size(24.dp).then(
                        if (reached) Modifier.background(colors.button, CircleShape)
                        else Modifier.border(AlbumDimens.Outline, if (i == done) colors.ink else colors.line, CircleShape),
                    ),
                    Alignment.Center,
                ) { if (reached) Icon(AlbumIcons.Check, null, Modifier.size(16.dp), tint = colors.onButton) }
                Box(line.background(if (i == steps.lastIndex) Color.Transparent else if (i + 1 < done) colors.ink else colors.line))
            }
            Text(step, style = if (i == done) AlbumTheme.type.label else AlbumTheme.type.small, textAlign = TextAlign.Center)
        }
    }
}

/**
 * The heading of a part of a page, with the space above and below it. What goes on the right moves
 * below when there is no room.
 *
 * @param detail something short about it, such as how many there are.
 * @param small for a part inside another one, such as a series of an album.
 * @param first right under the controls of the page, where it needs no more space above it.
 * @param progress how many of how many are found, as dots when they fit and always as the [detail].
 * @param action text that opens the rest, such as "All". Without it, [onAction] is for the whole heading.
 * @param open whether what is under it shows, for a heading whose [onAction] hides it and shows it again.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    detail: String = "",
    small: Boolean = false,
    first: Boolean = false,
    progress: Pair<Int, Int>? = null,
    action: String? = null,
    actionLabel: String? = null,
    open: Boolean? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = AlbumTheme.colors
    val whole = action == null
    FlowRow(
        modifier
            .fillMaxWidth()
            .padding(top = if (first) 0.dp else if (small) WildlifeSpacing.Small else WildlifeSpacing.Section - WildlifeSpacing.Card)
            .then(
                if (whole && onAction != null) Modifier.clickable(onClickLabel = actionLabel, role = Role.Button, onClick = onAction)
                else Modifier,
            )
            .padding(horizontal = WildlifeSpacing.Screen)
            .then(
                if (whole) Modifier.semantics(mergeDescendants = true) {
                    heading()
                    if (open == true) collapse { onAction?.invoke(); true }
                    if (open == false) expand { onAction?.invoke(); true }
                } else Modifier,
            ),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.align(Alignment.CenterVertically).padding(end = WildlifeSpacing.Small, top = WildlifeSpacing.Card)
                .padding(bottom = if (whole && detail.isEmpty() && progress == null) WildlifeSpacing.Card else WildlifeSpacing.Small),
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                Modifier.weight(1f, fill = false).then(if (whole) Modifier else Modifier.semantics { heading() }),
                style = if (small) AlbumTheme.type.series else AlbumTheme.type.section,
                color = colors.ink,
            )
            if (progress != null && progress.first < progress.second) ProgressDots(progress.first, progress.second)
        }
        val text = action ?: progress?.let { stringResource(R.string.count_of, it.first, it.second) } ?: detail
        if (text.isEmpty() && onAction == null) return@FlowRow
        Row(
            Modifier
                .align(Alignment.CenterVertically)
                .then(
                    if (whole || onAction == null) Modifier.padding(vertical = WildlifeSpacing.Micro)
                    else Modifier
                        .sizeIn(minWidth = AlbumDimens.Target, minHeight = AlbumDimens.Target)
                        .clickable(role = Role.Button, onClick = onAction),
                ),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (progress != null && progress.first == progress.second) {
                Icon(AlbumIcons.Check, null, Modifier.padding(end = WildlifeSpacing.Micro).size(AlbumDimens.SmallIcon), tint = colors.number)
            }
            Text(text, style = AlbumTheme.type.label, color = colors.inkSoft)
            if (open != null) {
                val turn by animateFloatAsState(if (open) 180f else 0f, tween(AlbumMotion.SWITCH_MS), label = "open")
                Icon(
                    AlbumIcons.Down, null,
                    Modifier.padding(start = WildlifeSpacing.Micro).size(AlbumDimens.SmallIcon).graphicsLayer { rotationZ = turn },
                    tint = colors.ink,
                )
            } else if (onAction != null) Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = colors.inkSoft)
        }
    }
}

/** The top of a page without a picture: its name, with what goes [before] and [after] it. */
@Composable
internal fun PageTitle(
    title: String,
    before: (@Composable () -> Unit)? = null,
    after: (@Composable () -> Unit)? = null,
) = Row(
    Modifier
        .fillMaxWidth()
        .heightIn(min = AlbumDimens.PageTitleHeight)
        .padding(start = if (before == null) WildlifeSpacing.Screen else WildlifeSpacing.Micro, end = WildlifeSpacing.Small),
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
    verticalAlignment = Alignment.CenterVertically,
) {
    before?.invoke()
    Text(title, Modifier.weight(1f).semantics { heading() }, style = AlbumTheme.type.pageTitle)
    after?.invoke()
}

/** The name of a page under its picture, with the lines about it. */
@Composable
internal fun PictureTitle(title: String, modifier: Modifier = Modifier, lines: @Composable ColumnScope.() -> Unit) = Column(
    modifier.fillMaxWidth().padding(horizontal = WildlifeSpacing.Screen).padding(top = WildlifeSpacing.Screen),
    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
) {
    Text(title, Modifier.semantics { heading() }, style = AlbumTheme.type.pageTitle)
    lines()
}

/**
 * A word about one thing, such as its rarity or that it is captive. It does nothing.
 *
 * @param fill what is behind it over a photo.
 * @param large on a photo that fills the page.
 */
@Composable
internal fun OutlinedLabel(
    text: String, color: Color, modifier: Modifier = Modifier, fill: Color = Color.Transparent, edge: Color = color,
    large: Boolean = false,
) = Text(
    text,
    modifier.background(fill, AlbumShapes.Photo).border(AlbumDimens.Dash, edge, AlbumShapes.Photo)
        .padding(horizontal = if (large) WildlifeSpacing.Small else WildlifeSpacing.Micro, vertical = if (large) WildlifeSpacing.Micro else 0.dp),
    style = if (large) AlbumTheme.type.label else AlbumTheme.type.credit,
    color = color,
)

/**
 * Something short with its icon, one of a few side by side.
 *
 * @param end a number after it.
 * @param look for a state, which has its own colours.
 */
@Composable
internal fun Pill(icon: ImageVector, text: String, modifier: Modifier = Modifier, end: String? = null, look: StateColors? = null) {
    val colors = AlbumTheme.colors
    val ink = look?.ink ?: colors.ink
    Row(
        modifier.background(look?.fill ?: colors.surface, AlbumShapes.Large).semantics(mergeDescendants = true) {}
            .padding(horizontal = WildlifeSpacing.Small, vertical = 6.dp),
        Arrangement.spacedBy(6.dp), Alignment.CenterVertically,
    ) {
        Icon(icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = look?.ink ?: colors.number)
        Text(text, Modifier.weight(1f, fill = false), style = AlbumTheme.type.small, color = ink)
        if (end != null) Text(end, style = AlbumTheme.type.label, color = look?.ink ?: colors.number)
    }
}

/**
 * One dot per page, with the open one filled. What it means is said by the pages themselves.
 *
 * @param position the open page, with the part of the way to the next one. The fill stretches to that
 * one and then leaves this one, so it follows the finger.
 */
@Composable
internal fun PageDots(count: Int, position: () -> Float, modifier: Modifier = Modifier) {
    if (count < 2) return
    val ink = AlbumTheme.colors.ink
    Canvas(modifier.size(DOT * count + WildlifeSpacing.Small * (count - 1), DOT)) {
        val dot = DOT.toPx()
        val step = dot + WildlifeSpacing.Small.toPx()
        val line = AlbumDimens.Dash.toPx()
        repeat(count) { drawCircle(ink, (dot - line) / 2, Offset(it * step + dot / 2, dot / 2), style = Stroke(line)) }
        val at = position().coerceIn(0f, count - 1f)
        val page = floor(at)
        val start = page + (2 * (at - page) - 1).coerceAtLeast(0f)
        val end = page + (2 * (at - page)).coerceAtMost(1f)
        drawRoundRect(ink, Offset(start * step, 0f), Size((end - start) * step + dot, dot), CornerRadius(dot / 2))
    }
}

private val DOT = 9.dp

/** An underlined text that does something, with an [icon] before it when that says what it leads to. */
@Composable
fun TextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    Row(
        modifier
            .sizeIn(minWidth = AlbumDimens.Target, minHeight = AlbumDimens.Target)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = WildlifeSpacing.Small),
        Arrangement.spacedBy(WildlifeSpacing.Micro, Alignment.CenterHorizontally), Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = AlbumTheme.colors.number)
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
 * One of several things to complete, such as a series. The chosen one is on a card, with a tick.
 *
 * @param icon a drawing of up to 44dp.
 * @param note a small text under the bar.
 */
@Composable
fun ProgressChoice(
    title: String, done: Int, total: Int, chosen: Boolean, onChoose: () -> Unit, modifier: Modifier = Modifier,
    note: String? = null, icon: @Composable () -> Unit,
) = ProgressRow(
    title, done, total, note, icon, AlbumIcons.Check.takeIf { chosen },
    modifier
        .padding(horizontal = WildlifeSpacing.Small)
        .clip(AlbumShapes.Card)
        .then(
            if (chosen) Modifier.background(AlbumTheme.colors.surface).border(AlbumDimens.Outline, AlbumTheme.colors.ink, AlbumShapes.Card)
            else Modifier,
        )
        .selectable(chosen, role = Role.RadioButton, onClick = onChoose)
        .padding(horizontal = WildlifeSpacing.Small),
)

/** The same row when it opens the page of that thing. */
@Composable
fun ProgressDoor(title: String, done: Int, total: Int, onClick: () -> Unit, icon: @Composable () -> Unit) = ProgressRow(
    title, done, total, null, icon, AlbumIcons.Next,
    Modifier.clickable(role = Role.Button, onClick = onClick).padding(horizontal = WildlifeSpacing.Screen),
)

@Composable
private fun ProgressRow(
    title: String, done: Int, total: Int, note: String?, icon: @Composable () -> Unit, end: ImageVector?, modifier: Modifier,
) {
    val soft = AlbumTheme.colors.inkSoft
    Row(
        modifier.fillMaxWidth().padding(vertical = WildlifeSpacing.Card),
        Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
    ) {
        Box(Modifier.width(44.dp), Alignment.Center) { icon() }
        Column(Modifier.weight(1f), Arrangement.spacedBy(WildlifeSpacing.Micro)) {
            Row(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
                Text(title, Modifier.weight(1f), style = AlbumTheme.type.label)
                Text(stringResource(R.string.count_of, done, total), style = AlbumTheme.type.small, color = soft)
            }
            ProgressBar(done.toFloat() / total)
            if (note != null) Text(note, style = AlbumTheme.type.small, color = soft)
        }
        Box(Modifier.size(AlbumDimens.SmallIcon)) { if (end != null) Icon(end, null) }
    }
}

/**
 * A plain row with a line under it: a name, and what it has now. With large text the second goes below.
 *
 * @param note what it is for, when the name does not say it.
 * @param danger for what deletes something.
 * @param onClick null when the row only tells something.
 */
@Composable
fun ListRow(
    title: String,
    detail: String = "",
    modifier: Modifier = Modifier,
    detailStyle: TextStyle = AlbumTheme.type.body,
    icon: ImageVector? = null,
    note: String = "",
    danger: Boolean = false,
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
            Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, null, Modifier.size(24.dp), tint = if (danger) colors.problem.ink else colors.number)
            Column(Modifier.weight(1f)) {
                Text(title, style = AlbumTheme.type.label, color = if (danger) colors.problem.ink else colors.ink)
                if (note.isNotEmpty()) Text(note, style = AlbumTheme.type.small, color = colors.inkSoft)
                if (under && detail.isNotEmpty()) Text(detail, style = detailStyle, color = colors.inkSoft)
            }
            if (!under && detail.isNotEmpty()) {
                Text(
                    detail, Modifier.widthIn(max = 200.dp), style = detailStyle, color = colors.inkSoft,
                    textAlign = TextAlign.End,
                )
            }
            if (onClick != null) Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = colors.inkSoft)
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

/**
 * One option of a list. The selected one has a tick.
 *
 * @param several true when more than one can be on.
 */
@Composable
fun ChoiceRow(
    text: String, selected: Boolean, onSelect: () -> Unit, several: Boolean = false, icon: (@Composable () -> Unit)? = null,
) = Row(
    Modifier
        .fillMaxWidth()
        .heightIn(min = AlbumDimens.Target)
        .then(
            if (several) Modifier.toggleable(selected, role = Role.Checkbox) { onSelect() }
            else Modifier.selectable(selected, role = Role.RadioButton, onClick = onSelect),
        )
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
 * @param slim inside the controls of a page, instead of in a form.
 * @param icon before the text.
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
    slim: Boolean = false,
    icon: ImageVector? = null,
    end: @Composable () -> Unit = {},
) {
    val colors = AlbumTheme.colors
    var focused by remember { mutableStateOf(false) }
    val edge = if (error != null) colors.number else if (focused) colors.ink else colors.line.takeUnless { slim }
    val style = if (slim) AlbumTheme.type.body else AlbumTheme.type.lead
    val look = if (slim) Modifier.heightIn(min = AlbumDimens.Target).slimBackground(colors.surface, edge)
    else Modifier
        .heightIn(min = AlbumDimens.ButtonHeight)
        .background(colors.surface, AlbumShapes.Large)
        .then(if (edge != null) Modifier.border(AlbumDimens.Outline, edge, AlbumShapes.Large) else Modifier)
    BasicTextField(
        text,
        onText,
        modifier
            .onFocusChanged { focused = it.isFocused }
            .semantics {
                contentDescription = description
                if (error != null) error(error)
            },
        textStyle = style.copy(color = colors.ink),
        singleLine = true,
        cursorBrush = SolidColor(colors.number),
        keyboardOptions = KeyboardOptions(KeyboardCapitalization.None, autoCorrectEnabled = false, imeAction = imeAction),
        keyboardActions = KeyboardActions { onAction() },
        decorationBox = { field ->
            Row(
                look.padding(start = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (icon != null) Icon(icon, null, Modifier.padding(end = WildlifeSpacing.Small).size(24.dp), tint = colors.inkSoft)
                Box(Modifier.weight(1f)) {
                    if (text.isEmpty()) Text(hint, style = style, color = colors.inkSoft, maxLines = 1)
                    field()
                }
                end()
            }
        },
    )
}

/**
 * The slim field that finds something by its name, with the keyboard open as soon as it appears.
 *
 * @param onClose for a field that takes the place of other controls. The cross clears the text first.
 */
@Composable
fun SearchField(
    query: String, onQuery: (String) -> Unit, hint: String, modifier: Modifier = Modifier, onClose: (() -> Unit)? = null,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focus = remember { FocusRequester() }
    // Not when the user comes back from a species.
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (!opened) focus.requestFocus()
        opened = true
    }
    WildlifeTextField(
        query, onQuery, hint, modifier.focusRequester(focus), hint,
        imeAction = ImeAction.Search, onAction = { keyboard?.hide() }, slim = true,
    ) {
        if (query.isNotEmpty()) {
            IconCircle(AlbumIcons.Close, stringResource(R.string.search_clear), {
                onQuery("")
                focus.requestFocus()
            })
        } else if (onClose != null) IconCircle(AlbumIcons.Close, stringResource(R.string.search_close), onClose)
    }
}

/** It looks like a [SearchField] and opens a page with one. */
@Composable
fun SearchButton(hint: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AlbumTheme.colors
    Row(
        modifier
            .heightIn(min = AlbumDimens.Target)
            .slimBackground(colors.surface)
            .clip(AlbumShapes.Large)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = WildlifeSpacing.Small),
        Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically,
    ) {
        Icon(AlbumIcons.Search, null, Modifier.size(AlbumDimens.SmallIcon), tint = colors.inkSoft)
        Text(hint, style = AlbumTheme.type.body, color = colors.inkSoft)
    }
}

/**
 * A button that opens a few choices under it. For more than two short lists, use a [WildlifeSheet].
 *
 * @param content [ChoiceRow]s, which call `close` when choosing one is all there is to do.
 */
@Composable
fun WildlifeMenu(
    icon: ImageVector, description: String, modifier: Modifier = Modifier, content: @Composable ColumnScope.(close: () -> Unit) -> Unit,
) = Box(modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    IconCircle(icon, description, { open = true })
    DropdownMenu(
        open, { open = false }, shape = AlbumShapes.Large, containerColor = AlbumTheme.colors.surface,
    ) {
        Column(Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Micro)) { content { open = false } }
    }
}

/** Two or three cards in a row, as part of a [WildlifeMenu]. */
@Composable
internal fun ColumnChoices(columns: Int, onColumns: (Int) -> Unit) {
    ChoiceTitle(stringResource(R.string.album_columns), Modifier.padding(top = WildlifeSpacing.Small))
    listOf(
        Triple(2, R.string.album_columns_two, AlbumIcons.TwoColumns), Triple(3, R.string.album_columns_three, AlbumIcons.ThreeColumns),
    ).forEach { (option, name, icon) ->
        ChoiceRow(stringResource(name), option == columns, { onColumns(option) }) { Icon(icon, null) }
    }
}

/** The name of one list of [ChoiceRow]s, when there is more than one. */
@Composable
internal fun ChoiceTitle(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, style = AlbumTheme.type.small, color = AlbumTheme.colors.inkSoft)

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
