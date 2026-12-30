package com.wildlife.feasibility.ui.album

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumDimens
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * One thing with its photo on top and what is known of it under it, all in one card.
 *
 * @param ratio width by height of the photo.
 * @param mark the colour of the frame of an Icon or an Essential.
 */
@Composable
internal fun PhotoCard(
    ratio: Float,
    photo: @Composable BoxScope.() -> Unit,
    modifier: Modifier = Modifier,
    mark: Color? = null,
    onClickLabel: String? = null,
    onClick: (() -> Unit)? = null,
    text: @Composable ColumnScope.() -> Unit,
) = Column(
    modifier.card()
        .then(if (mark == null) Modifier else Modifier.border(AlbumDimens.FrameMark, mark, AlbumShapes.Card))
        .then(if (onClick == null) Modifier else Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)),
) {
    Box(Modifier.fillMaxWidth().aspectRatio(ratio), content = photo)
    text()
}

/** The paper of a card that has no frame. */
@Composable
internal fun Modifier.card() = shadow(AlbumDimens.CardElevation, AlbumShapes.Card).background(AlbumTheme.colors.surface)

/**
 * The card on top of a page, under its back button. A photo that is higher than wide is cut to a
 * square, and what is under the photo has to be in view too.
 *
 * @param own width by height of the photo, when it is known.
 */
@Composable
internal fun PageCard(own: Float?, photo: @Composable BoxScope.() -> Unit, text: @Composable ColumnScope.() -> Unit) {
    val phone = LocalConfiguration.current
    val landscape = phone.orientation == Configuration.ORIENTATION_LANDSCAPE
    val width = minOf(phone.screenWidthDp - 2 * WildlifeSpacing.Screen.value, if (landscape) 460f else 560f)
    val lowest = width / (phone.screenHeightDp * if (landscape) 0.7f else 0.58f)
    val ratio = own ?: AlbumDimens.PHOTO_RATIO
    Box(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = WildlifeSpacing.Screen, top = AlbumDimens.Target + WildlifeSpacing.Screen, end = WildlifeSpacing.Screen),
        Alignment.TopCenter,
    ) {
        PhotoCard(
            maxOf(if (ratio < HIGH_RATIO) minOf(ratio * MOST_CROP, HIGH_RATIO) else ratio, lowest).coerceAtMost(2f),
            photo, Modifier.widthIn(max = width.dp), text = text,
        )
    }
}

/** Width by height of the photos that are higher than wide. */
internal const val HIGH_RATIO = 1f

/** The name on a [PageCard]. With [onClick] it leads to the page about it. */
@Composable
internal fun CardTitle(
    title: String, onClickLabel: String, onClick: (() -> Unit)?, style: TextStyle = AlbumTheme.type.pageTitle,
    under: @Composable () -> Unit = {},
) = Row(
    Modifier
        .fillMaxWidth()
        .then(if (onClick == null) Modifier else Modifier.clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick))
        .padding(start = WildlifeSpacing.Screen, top = WildlifeSpacing.Card, end = WildlifeSpacing.Screen, bottom = WildlifeSpacing.Micro),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Text(title, Modifier.semantics { heading() }, style = style)
        under()
    }
    if (onClick != null) Icon(AlbumIcons.Next, null, Modifier.size(24.dp))
}

/** Something short that is known, such as the day. */
@Composable
internal fun Fact(icon: ImageVector, text: String) = Row(
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro), verticalAlignment = Alignment.CenterVertically,
) {
    Icon(icon, null, Modifier.size(16.dp), tint = AlbumTheme.colors.inkSoft)
    Text(text, style = AlbumTheme.type.small)
}

/** A [number] with the word for it, without the number. */
internal class StripNumber(val icon: ImageVector, val number: Int, val word: String, val onClick: (() -> Unit)? = null) {
    /** All of it is one button, or one thing to read. [among] others that are buttons it is as high as them. */
    fun cell(among: Boolean): Modifier =
        if (onClick == null) Modifier.semantics(mergeDescendants = true) {}.then(if (among) Modifier.padding(vertical = WildlifeSpacing.Small) else Modifier)
        else Modifier.clickable(role = Role.Button, onClick = onClick).padding(vertical = WildlifeSpacing.Small)
}

/** The numbers that close a [PhotoCard], side by side. With large text, one under another. */
@Composable
internal fun NumberStrip(numbers: List<StripNumber>) {
    val buttons = numbers.any { it.onClick != null }
    // When only some are buttons, an arrow says which.
    val arrows = buttons && numbers.any { it.onClick == null }
    val strip = Modifier.fillMaxWidth().background(AlbumTheme.colors.slot)
        .padding(horizontal = WildlifeSpacing.Screen, vertical = if (buttons) 0.dp else WildlifeSpacing.Small)
    if (LocalDensity.current.fontScale >= LARGE_TEXT) {
        Column(strip) {
            numbers.forEach {
                Row(it.cell(buttons).then(if (it.onClick == null) Modifier else Modifier.fillMaxWidth()), Arrangement.spacedBy(WildlifeSpacing.Small), Alignment.CenterVertically) {
                    Number(it, arrows && it.onClick != null)
                    Text(it.word, style = AlbumTheme.type.small)
                }
            }
        }
    } else {
        Row(strip) {
            numbers.forEach {
                Column(Modifier.weight(1f).then(it.cell(buttons)), horizontalAlignment = Alignment.CenterHorizontally) {
                    Number(it, arrows && it.onClick != null)
                    Text(it.word, style = AlbumTheme.type.small)
                }
            }
        }
    }
}

@Composable
private fun Number(number: StripNumber, arrow: Boolean) = Row(
    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro), verticalAlignment = Alignment.CenterVertically,
) {
    Icon(number.icon, null, Modifier.size(AlbumDimens.SmallIcon), tint = AlbumTheme.colors.number)
    Text(String.format(LocalConfiguration.current.locales[0], "%,d", number.number), style = AlbumTheme.type.section)
    if (arrow) Icon(AlbumIcons.Next, null, Modifier.size(AlbumDimens.SmallIcon), tint = AlbumTheme.colors.inkSoft)
}
