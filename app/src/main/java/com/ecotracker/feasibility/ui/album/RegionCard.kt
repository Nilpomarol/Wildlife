package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.game.posterLayers
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.RegionTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/** A region's album from outside: its landscape, its name and one line about it. */
@Composable
fun RegionCard(regionKey: String, speciesFound: Int, line: String, onClick: () -> Unit, modifier: Modifier = Modifier) =
    RegionTheme(regionKey) {
        val colors = AlbumTheme.colors
        Column(
            modifier
                .fillMaxWidth()
                .shadow(AlbumDimens.CardElevation, AlbumShapes.Panel)
                .background(colors.card, AlbumShapes.Panel)
                .clip(AlbumShapes.Panel)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(7.dp),
        ) {
            Box(Modifier.fillMaxWidth().height(168.dp).clip(AlbumShapes.CardTwoPhoto).background(colors.page)) {
                RegionPoster(regionKey, posterLayers(speciesFound), decorative = true)
            }
            Text(
                regionName(regionKey),
                Modifier.padding(start = WildlifeSpacing.Small, top = WildlifeSpacing.Card, end = WildlifeSpacing.Small),
                style = AlbumTheme.type.section,
                color = colors.onCard,
            )
            Text(
                line,
                Modifier.padding(horizontal = WildlifeSpacing.Small, vertical = WildlifeSpacing.Micro),
                style = AlbumTheme.type.small,
                color = colors.onCardSoft,
            )
        }
    }
