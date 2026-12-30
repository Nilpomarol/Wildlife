package com.wildlife.feasibility.ui.navigation

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.album.AlbumIcons
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumFixedColors
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** The main pages, in the order of the bar. */
enum class WildlifeDestination(val route: String, @StringRes val label: Int, internal val icon: ImageVector) {
    HOME("home", R.string.tab_home, AlbumIcons.Home),
    ANIMALS("animals", R.string.tab_animals, AlbumIcons.Paw),
    REGIONS("collection", R.string.tab_regions, AlbumIcons.Globe),
    NEARBY("nearby", R.string.tab_nearby, AlbumIcons.Compass),
}

/**
 * The bar of the main pages: `docs/style.md` §9. It is under the page, or on its left in landscape.
 * The button in the centre adds a sighting. It is not a page, so it is never the selected one.
 */
@Composable
fun WildlifeBar(
    selected: WildlifeDestination,
    onSelect: (WildlifeDestination) -> Unit,
    onCapture: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val room = barRoom()
    val nav = AlbumTheme.colors.nav
    // The names have to fit side by side, so they stop growing before the rest of the texts.
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, density.fontScale.coerceAtMost(LARGEST_LABEL)),
    ) {
        if (isLandscape()) {
            val start = room.calculateStartPadding(LocalLayoutDirection.current)
            Column(modifier.fillMaxWidth()) {
                // It also covers the clock strip, whose icons have one colour for the whole width.
                Box(
                    Modifier.fillMaxWidth().background(nav)
                        .height(WindowInsets.statusBars.asPaddingValues().calculateTopPadding()),
                )
                Column(
                    Modifier
                        .width(start)
                        .weight(1f)
                        .background(nav)
                        .padding(start = start - RAIL, bottom = WildlifeSpacing.Small)
                        .selectableGroup(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    WildlifeDestination.entries.forEach { tab ->
                        if (tab.ordinal == CENTRE) AddButton(onCapture)
                        Tab(tab, tab == selected, { onSelect(tab) }, Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
        } else {
            Row(
                modifier
                    .fillMaxWidth()
                    .height(room.calculateBottomPadding())
                    .background(nav)
                    .padding(bottom = bottomInset())
                    .padding(horizontal = WildlifeSpacing.Small)
                    .selectableGroup(),
            ) {
                WildlifeDestination.entries.forEach { tab ->
                    if (tab.ordinal == CENTRE) {
                        // As wide as a tab, so that it is in the centre of the screen.
                        Box(Modifier.weight(1f).fillMaxHeight(), Alignment.Center) { AddButton(onCapture) }
                    }
                    Tab(tab, tab == selected, { onSelect(tab) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

/** The space that the bar takes from a main page. */
@Composable
fun barRoom(): PaddingValues =
    if (isLandscape()) {
        PaddingValues(
            start = RAIL + WindowInsets.safeDrawing.asPaddingValues().calculateStartPadding(LocalLayoutDirection.current),
        )
    } else PaddingValues(bottom = maxOf(BAR, TAB + bottomInset()))

@Composable
private fun Tab(tab: WildlifeDestination, selected: Boolean, onSelect: () -> Unit, modifier: Modifier) {
    val color = if (selected) AlbumTheme.colors.navActive else AlbumTheme.colors.navIdle
    Column(
        modifier
            .heightIn(min = AlbumDimens.Target)
            .clip(AlbumShapes.Large)
            .selectable(selected, role = Role.Tab, onClick = onSelect),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro, Alignment.CenterVertically),
    ) {
        Icon(tab.icon, null, Modifier.size(24.dp), tint = color)
        Text(
            stringResource(tab.label),
            Modifier.drawBehind {
                if (!selected) return@drawBehind
                val y = size.height + 2.dp.toPx()
                drawLine(color, Offset(0f, y), Offset(size.width, y), AlbumDimens.Outline.toPx())
            },
            color = color,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            style = AlbumTheme.type.small,
        )
    }
}

@Composable
private fun AddButton(onClick: () -> Unit) = Box(
    Modifier
        .size(AlbumDimens.ButtonHeight)
        .clip(CircleShape)
        .background(AlbumFixedColors.Camera)
        .clickable(role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
) { Icon(AlbumIcons.Plus, stringResource(R.string.add_sighting), Modifier.size(WildlifeSpacing.Section), tint = AlbumFixedColors.OnStrong) }

@Composable
private fun isLandscape() = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

@Composable
private fun bottomInset(): Dp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

/** With the gesture area of the phone. It is higher over three navigation buttons. */
private val BAR = 86.dp

/** The least height of a tab. */
private val TAB = 62.dp
private val RAIL = 92.dp

/** The button goes before this tab. */
private val CENTRE = WildlifeDestination.entries.size / 2
private const val LARGEST_LABEL = 1.3f
