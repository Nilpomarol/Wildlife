package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * A row that moves sideways, for a few cards of a longer list. All are as high as the highest one seen,
 * and they are wider with larger text, but never so much that the next one is out of view.
 *
 * @param onAll opens the whole list, from one more card at the end.
 * @param card puts the modifier it gets on the card, which has its size.
 */
@Composable
fun <T> Carousel(
    items: List<T>,
    key: (T) -> Any,
    width: Dp,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    onAll: (() -> Unit)? = null,
    card: @Composable (T, Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val widest = LocalConfiguration.current.screenWidthDp.dp - WildlifeSpacing.Screen * 2 - WildlifeSpacing.Section
    val size = minOf(width * density.fontScale.coerceAtLeast(1f), widest)
    var highest by remember(items, density) { mutableIntStateOf(0) }
    LazyRow(
        modifier,
        state,
        contentPadding = PaddingValues(horizontal = WildlifeSpacing.Screen),
        horizontalArrangement = Arrangement.spacedBy(AlbumDimens.GridTwoColumnGap),
    ) {
        fun Modifier.sized() = width(size).heightIn(min = with(density) { highest.toDp() })
        items(items, key) { item -> card(item, Modifier.sized().onSizeChanged { highest = maxOf(highest, it.height) }) }
        if (onAll != null) item("all") { AllCard(onAll, Modifier.sized()) }
    }
}

@Composable
private fun AllCard(onClick: () -> Unit, modifier: Modifier) = Column(
    modifier.clip(AlbumShapes.Card).background(AlbumTheme.colors.surface).clickable(role = Role.Button, onClick = onClick)
        .padding(WildlifeSpacing.Small),
    Arrangement.spacedBy(WildlifeSpacing.Small, Alignment.CenterVertically), Alignment.CenterHorizontally,
) {
    Icon(AlbumIcons.Next, null, Modifier.background(AlbumTheme.colors.button, CircleShape).padding(WildlifeSpacing.Small), tint = AlbumTheme.colors.onButton)
    Text(stringResource(R.string.show_all), style = AlbumTheme.type.cardName, textAlign = TextAlign.Center)
}
