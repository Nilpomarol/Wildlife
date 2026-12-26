package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * One sighting, or one outing, as a card: its photo, a title and lines such as the date. Without a
 * photo it has the drawing of its [group], and for a sighting one of the [lines] should say so.
 *
 * @param photoRatio width by height.
 * @param highlight a line that stands out, over the others.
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
    photoRatio: Float = 1f,
    titleStyle: TextStyle = AlbumTheme.type.cardNameTwo,
    silhouette: Silhouette? = null,
    highlight: String? = null,
) {
    val colors = AlbumTheme.colors
    Column(
        modifier
            .shadow(AlbumDimens.CardElevation, AlbumShapes.CardTwo)
            .background(colors.card, AlbumShapes.CardTwo)
            .clip(AlbumShapes.CardTwo)
            .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .padding(SpeciesCardSize.Two.border),
    ) {
        UserPhoto(
            photoUrl, group, Modifier.fillMaxWidth().aspectRatio(photoRatio).clip(AlbumShapes.CardTwoPhoto),
            silhouette = silhouette,
        )
        Column(Modifier.padding(horizontal = WildlifeSpacing.Micro).padding(top = WildlifeSpacing.Small)) {
            Text(title, style = titleStyle, color = colors.onCard)
            if (highlight != null) Text(highlight, style = AlbumTheme.type.label, color = colors.cardNumber)
            lines.forEach { Text(it, style = AlbumTheme.type.small, color = colors.onCardSoft) }
        }
    }
}
