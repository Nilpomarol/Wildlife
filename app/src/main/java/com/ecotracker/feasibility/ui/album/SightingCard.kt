package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * One sighting, one outing or a species that others saw: its photo, a title and lines such as the date. Without a
 * photo it has the drawing of its [group], and for a sighting one of the [lines] should say so. It has
 * no frame, because only the species of an album are collected: `docs/style.md` §7.
 *
 * @param toFind the space of the album it would fill. Its dashed edge goes around the photo, in the colour of an Icon or an Essential.
 * @param label a word over the corner of the photo.
 * @param wide one card across the page, with a lower photo.
 * @param compact tighter, and with one line for each text. Screen readers always get all of it.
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
    titleStyle: TextStyle = AlbumTheme.type.cardNameTwo,
    silhouette: Silhouette? = null,
    toFind: SpeciesCardModel? = null,
    label: String? = null,
    wide: Boolean = false,
    compact: Boolean = false,
) {
    val colors = AlbumTheme.colors
    val most = if (compact && LocalDensity.current.fontScale < VERY_LARGE_TEXT) 1 else Int.MAX_VALUE
    val description = (listOfNotNull(title, toFind?.standing()) + lines + listOfNotNull(label)).joinToString()
    val ratio = when {
        wide -> AlbumDimens.PHOTO_RATIO_WIDE
        compact -> AlbumDimens.PHOTO_RATIO_COMPACT
        else -> AlbumDimens.PHOTO_RATIO
    }
    val frame = if (toFind == null) 0.dp else AlbumDimens.Frame
    Column(
        modifier
            .clip(AlbumShapes.Card)
            .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .then(if (compact) Modifier.clearAndSetSemantics { contentDescription = description } else Modifier),
    ) {
        Box {
            UserPhoto(
                photoUrl, group,
                Modifier.fillMaxWidth()
                    .then(if (toFind == null) Modifier else Modifier.cardFrame(toFind, SpeciesCardSize.Compact))
                    .padding(frame).aspectRatio(ratio)
                    .clip(if (toFind == null) AlbumShapes.Card else AlbumShapes.Photo),
                silhouette = silhouette,
            )
            if (label != null) {
                OutlinedLabel(label, colors.ink, Modifier.align(Alignment.BottomStart).padding(frame + WildlifeSpacing.Micro), colors.surface)
            }
        }
        Column(Modifier.padding(vertical = if (compact) WildlifeSpacing.Micro else WildlifeSpacing.Small)) {
            Text(title, style = titleStyle, color = colors.ink, maxLines = most, overflow = TextOverflow.Ellipsis)
            lines.forEach {
                Text(
                    it, style = if (compact) AlbumTheme.type.credit else AlbumTheme.type.small, color = colors.inkSoft,
                    maxLines = most, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * A photo among others, with its name over its lower edge. Its [labels] go in the corner, and one of
 * them has to say it when there is no photo. An Icon and an Essential have a line of their colour
 * around it. The size comes from the [modifier].
 */
@Composable
internal fun PhotoTile(
    photoUrl: String?, group: String, title: String, labels: List<String>, onClickLabel: String, onClick: () -> Unit,
    modifier: Modifier = Modifier, titleStyle: TextStyle = AlbumTheme.type.cardName, species: SpeciesCardModel? = null,
) {
    val colors = AlbumTheme.colors
    val description = (listOfNotNull(title, species?.standing()) + labels).joinToString()
    val mark = species?.frameMark()
    Box(
        modifier.clip(AlbumShapes.Card)
            .then(if (mark == null) Modifier else Modifier.border(AlbumDimens.FrameMark, mark, AlbumShapes.Card))
            .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        // The drawing stays clear of the labels and the name.
        val clear = if (photoUrl == null) Modifier.background(colors.cardRule).padding(vertical = WildlifeSpacing.Section) else Modifier
        UserPhoto(photoUrl, group, Modifier.fillMaxSize().then(clear), silhouette = species?.silhouette)
        PhotoLabels(labels)
        Text(
            title,
            Modifier.align(Alignment.BottomStart).fillMaxWidth().background(colors.surface.copy(alpha = 0.9f))
                .padding(horizontal = WildlifeSpacing.Small, vertical = WildlifeSpacing.Micro),
            style = titleStyle, color = colors.ink, overflow = TextOverflow.Ellipsis,
            maxLines = if (LocalDensity.current.fontScale < VERY_LARGE_TEXT) 1 else Int.MAX_VALUE,
        )
    }
}

/** Words over the corner of a photo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun PhotoLabels(labels: List<String>) = FlowRow(
    Modifier.padding(WildlifeSpacing.Small),
    Arrangement.spacedBy(WildlifeSpacing.Micro), Arrangement.spacedBy(WildlifeSpacing.Micro),
) { labels.forEach { OutlinedLabel(it, AlbumTheme.colors.ink, fill = AlbumTheme.colors.surface) } }
