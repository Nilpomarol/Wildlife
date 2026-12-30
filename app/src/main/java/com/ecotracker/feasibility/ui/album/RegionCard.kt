package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.RegionTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * A region's album from outside: its landscape, its name and one line about it.
 *
 * @param small for a card that shares its row with others.
 */
@Composable
fun RegionCard(
    regionKey: String,
    speciesFound: Int,
    line: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    small: Boolean = false,
) {
    val colors = AlbumTheme.colors
    Column(modifier.fillMaxWidth().clip(AlbumShapes.Card).clickable(role = Role.Button, onClick = onClick)) {
        RegionTheme(regionKey) {
            Box(
                Modifier.fillMaxWidth().height(if (small) 84.dp else 168.dp).clip(AlbumShapes.Card)
                    .background(AlbumTheme.colors.page),
            ) { RegionPoster(regionKey, posterLayers(speciesFound), decorative = true) }
        }
        Text(
            regionName(regionKey),
            Modifier.padding(top = WildlifeSpacing.Small),
            style = if (small) AlbumTheme.type.cardName else AlbumTheme.type.section,
            color = colors.ink,
        )
        Text(
            line, Modifier.padding(vertical = WildlifeSpacing.Micro),
            style = AlbumTheme.type.small, color = colors.inkSoft,
        )
    }
}

/**
 * A region in a list of them: a small landscape, its name and [lines] about it.
 *
 * @param here true for the one where the phone is.
 * @param more something else under the lines.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegionRow(
    regionKey: String, speciesFound: Int, lines: List<String>, onClick: () -> Unit, here: Boolean = false,
    divider: Boolean = true, more: @Composable () -> Unit = {},
) {
    val colors = AlbumTheme.colors
    Column(Modifier.clickable(role = Role.Button, onClick = onClick).padding(horizontal = WildlifeSpacing.Screen)) {
        Row(
            Modifier.padding(vertical = WildlifeSpacing.Small),
            Arrangement.spacedBy(WildlifeSpacing.Card), Alignment.CenterVertically,
        ) {
            RegionTheme(regionKey) {
                Box(Modifier.size(92.dp, 56.dp).clip(AlbumShapes.Card).background(AlbumTheme.colors.page)) {
                    RegionPoster(regionKey, posterLayers(speciesFound), decorative = true)
                }
            }
            Column(Modifier.weight(1f)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
                    Text(regionName(regionKey), style = AlbumTheme.type.cardNameTwo, color = colors.ink)
                    if (here) OutlinedLabel(stringResource(R.string.region_here), colors.ink, Modifier.align(Alignment.CenterVertically))
                }
                lines.forEach { Text(it, style = AlbumTheme.type.small, color = colors.inkSoft) }
                more()
            }
            Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = colors.inkSoft)
        }
        if (divider) HorizontalDivider(color = colors.line)
    }
}
