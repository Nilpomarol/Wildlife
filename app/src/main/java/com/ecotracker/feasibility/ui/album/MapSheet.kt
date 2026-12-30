package com.wildlife.feasibility.ui.album

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme

/**
 * A map on the whole page and a [list] of what is on it, in a sheet over its lower half. Pulled
 * down, the sheet leaves nearly the whole map. In landscape the list is on the right.
 *
 * @param peek what shows of the list when it is down, without its handle.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapWithSheet(peek: Dp, map: @Composable (Modifier) -> Unit, list: @Composable (Modifier) -> Unit) = BoxWithConstraints {
    val colors = AlbumTheme.colors
    if (LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE) {
        val wide = maxWidth * LIST_PART
        Row {
            Box(Modifier.weight(1f).fillMaxHeight()) {
                map(Modifier)
                UnderClock()
            }
            list(Modifier.width(wide).fillMaxHeight().statusBarsPadding())
        }
        return@BoxWithConstraints
    }
    val most = maxHeight * LIST_PART
    // It never gets lower, because the list may depend on what the map shows and the map would move again.
    var listHeight by remember(most) { mutableStateOf(0.dp) }
    val density = LocalDensity.current
    val sheet = rememberStandardBottomSheetState(SheetValue.Expanded)
    val covered = if (sheet.targetValue == SheetValue.Expanded) listHeight + HANDLE else HANDLE + peek
    BottomSheetScaffold(
        sheetContent = { list(Modifier.heightIn(min = listHeight, max = most).onSizeChanged { listHeight = with(density) { it.height.toDp() } }) },
        scaffoldState = rememberBottomSheetScaffoldState(sheet),
        sheetPeekHeight = HANDLE + peek,
        sheetMaxWidth = Dp.Unspecified,
        sheetShape = AlbumShapes.Sheet,
        sheetContainerColor = colors.page,
        sheetContentColor = colors.ink,
        sheetShadowElevation = 0.dp,
        sheetDragHandle = {
            Box(Modifier.height(HANDLE), Alignment.Center) { Box(Modifier.size(36.dp, 4.dp).background(colors.line, CircleShape)) }
        },
        containerColor = colors.map.sea,
    ) {
        // The map ends under the round corners of the sheet, so that what it centres is in view. Not before the
        // list has a height, because the map begins in the middle of what it leaves.
        if (listHeight > 0.dp) {
            map(Modifier.fillMaxSize().padding(bottom = (covered - CORNERS).coerceAtLeast(0.dp)))
            UnderClock()
        }
    }
}

/** So that the clock can be read over the names of the map. */
@Composable
private fun UnderClock() = Spacer(
    Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(AlbumTheme.colors.map.land.copy(alpha = 0.7f)),
)

/** The most that the list covers of the page. */
private const val LIST_PART = 0.5f
private val HANDLE = 24.dp
/** How much of the map is under the corners of the sheet. */
internal val CORNERS = 12.dp
