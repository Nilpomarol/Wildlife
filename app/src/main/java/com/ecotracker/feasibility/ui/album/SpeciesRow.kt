package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.R
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * One species in a list, such as a search result.
 *
 * @param match the letters of the name to underline.
 * @param line the second line, usually the scientific name.
 */
@Composable
fun SpeciesRow(
    species: SpeciesCardModel,
    line: AnnotatedString,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    match: List<IntRange> = emptyList(),
) {
    val colors = AlbumTheme.colors
    val under = LocalDensity.current.fontScale >= LARGE_TEXT
    val description = "${speciesDescription(species)}, $line"
    Row(
        modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Micro)
            .clearAndSetSemantics {
                contentDescription = description
                role = Role.Button
                onClick { onClick(); true }
            },
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SpeciesThumbnail(species, Modifier.size(56.dp), SpeciesCardSize.Thumbnail)
        Column(Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    if (species.number != null) {
                        withStyle(SpanStyle(color = colors.number)) { append(species.number.toString()) }
                        append("  ")
                    }
                    withStyle(SpanStyle(fontStyle = if (species.nameIsScientific) FontStyle.Italic else null)) {
                        append(species.name.underlined(match))
                    }
                },
                style = AlbumTheme.type.cardNameTwo,
                color = colors.ink,
            )
            Text(line, Modifier.padding(top = 2.dp), style = AlbumTheme.type.small, color = colors.inkSoft)
            if (under) Standing(species)
        }
        if (!under) Standing(species)
    }
}

/** What the colour of the frame means, in words. */
@Composable
private fun Standing(species: SpeciesCardModel) {
    val colors = AlbumTheme.colors
    if (species.icon) OutlinedLabel(stringResource(R.string.species_icon), colors.ink, edge = colors.iconFrame)
    else if (species.essential) OutlinedLabel(stringResource(R.string.species_essential), colors.ink, edge = colors.essentialFrame)
}

/** This text with some of its letters underlined. */
fun String.underlined(letters: List<IntRange>): AnnotatedString = buildAnnotatedString {
    append(this@underlined)
    letters.forEach { addStyle(SpanStyle(textDecoration = TextDecoration.Underline), it.first, it.last + 1) }
}
