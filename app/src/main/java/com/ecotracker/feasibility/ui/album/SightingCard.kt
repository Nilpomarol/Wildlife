package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import coil.compose.AsyncImage
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * One sighting as a card: its photo, a title and lines such as the date. Without a photo it has the
 * drawing of its [group], and one of the [lines] should say so.
 */
@Composable
fun SightingCard(
    photoUrl: String?,
    group: String,
    title: String,
    lines: List<String>,
    onClickLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AlbumTheme.colors
    var failed by remember(photoUrl) { mutableStateOf(false) }
    val photo = photoUrl.takeUnless { failed }
    Column(
        modifier
            .shadow(AlbumDimens.CardElevation, AlbumShapes.CardTwo)
            .background(colors.card, AlbumShapes.CardTwo)
            .clip(AlbumShapes.CardTwo)
            .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .padding(SpeciesCardSize.Two.border),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(AlbumShapes.CardTwoPhoto)
                .background(if (photo == null) colors.cardRule else colors.slot),
            contentAlignment = Alignment.Center,
        ) {
            if (photo == null) {
                SpeciesSilhouette(null, group, Modifier.fillMaxSize(0.82f), colors.onCard)
            } else {
                AsyncImage(
                    photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop, onError = { failed = true },
                )
            }
        }
        Column(Modifier.padding(horizontal = WildlifeSpacing.Micro).padding(top = WildlifeSpacing.Small)) {
            Text(title, style = AlbumTheme.type.cardNameTwo, color = colors.onCard)
            lines.forEach { Text(it, style = AlbumTheme.type.small, color = colors.onCardSoft) }
        }
    }
}
