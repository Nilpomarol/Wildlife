package com.wildlife.feasibility.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.wildlife.feasibility.WildlifeNetworkIdentity
import com.wildlife.feasibility.ui.theme.DisplayFontFamily
import com.wildlife.feasibility.ui.theme.FieldStampStyle
import com.wildlife.feasibility.ui.theme.WildlifeOutlineSubtle
import com.wildlife.feasibility.ui.theme.WildlifePlate
import com.wildlife.feasibility.ui.theme.WildlifeSurface
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.WildlifeTheme

/** Photograph size in a record line. Large enough to recognise a species, not a hero. */
private val RecordThumbnail = 54.dp

/**
 * One sighting as a line in the journal's ledger.
 *
 * [titleIsSpecies] switches the identity between the display serif — a named species, the
 * top of the visual hierarchy — and the body sans used for a record that has no species
 * yet, so the page never claims an identification that does not exist.
 */
@Composable
fun ObservationRecordLine(
    photoModel: String?,
    title: String,
    titleIsSpecies: Boolean,
    meta: String,
    modifier: Modifier = Modifier,
    /**
     * A state the *record* has reached, such as research grade. Never rarity or standing.
     *
     * Drawn as a pill on the identity's own line rather than as a rubber stamp beside it.
     * The stamp is a plate device: its ring holds about eight mono characters at full size,
     * and shrunk to fit a row the word breaks out of the ring and over the title.
     */
    markLabel: String? = null,
    markTint: Color? = null,
    contextLabel: String? = null,
    contextTint: Color? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = WildlifeTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(WildlifeSurface.copy(alpha = 0.94f))
            .border(1.dp, WildlifeOutlineSubtle, RoundedCornerShape(10.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(WildlifeSpacing.Small),
        verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RecordPhoto(
                model = photoModel,
                fallbackInitial = title.firstOrNull()?.uppercase() ?: "?",
                size = RecordThumbnail,
                description = if (titleIsSpecies) "$title, your photograph" else null,
            )
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = if (titleIsSpecies) {
                        MaterialTheme.typography.titleMedium.copy(
                            fontFamily = DisplayFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                        )
                    } else {
                        MaterialTheme.typography.titleMedium
                    },
                    color = if (titleIsSpecies) colors.parchment else colors.parchmentDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = meta.uppercase(),
                    style = FieldStampStyle,
                    color = colors.parchmentFaint,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (markLabel != null || contextLabel != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
                    ) {
                        if (markLabel != null) {
                            FieldMarkPill(
                                markName = null,
                                label = markLabel,
                                tint = markTint ?: colors.confirmed,
                            )
                        }
                        if (contextLabel != null) {
                            Text(
                                text = contextLabel.uppercase(),
                                style = FieldStampStyle,
                                color = contextTint ?: colors.parchmentFaint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * A photograph on a plate, or the plate alone when there is none.
 *
 * A missing image is drawn as an empty specimen plate with the record's initial rather than
 * a broken-image glyph: the plate is the field guide's way of saying a specimen is not
 * mounted, and the same treatment is already used for unfound species.
 */
@Composable
private fun RecordPhoto(
    model: String?,
    fallbackInitial: String,
    size: Dp,
    description: String?,
    corner: Dp = 6.dp,
) {
    val context = LocalContext.current
    val shape = RoundedCornerShape(corner)
    val base = Modifier.size(size)
        .clip(shape)
        .background(WildlifePlate)
        .border(1.dp, WildlifeOutlineSubtle, shape)
    if (model.isNullOrBlank()) {
        Box(
            // One label for the plate, so a screen reader is not handed a bare letter.
            base.clearAndSetSemantics {
                contentDescription = description?.let { "$it: no photograph" } ?: "No photograph"
            },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                fallbackInitial,
                fontFamily = DisplayFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 22.sp,
                color = WildlifeTheme.colors.silhouette,
            )
        }
        return
    }
    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(model)
            .crossfade(true)
            .setHeader("User-Agent", WildlifeNetworkIdentity.REFERENCE_MEDIA_USER_AGENT)
            .build(),
        contentDescription = description,
        contentScale = ContentScale.Crop,
        modifier = base,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF0E1209, widthDp = 390)
@Composable
private fun ObservationLedgerPreview() = WildlifeTheme {
    val colors = WildlifeTheme.colors
    Column(
        Modifier.padding(WildlifeSpacing.Screen),
        verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
    ) {
        RecordHead(
            tallies = listOf(
                RecordTally.of(14, "Research Grade", colors.confirmed),
                RecordTally.of(3, "Needs ID", colors.parchmentDim),
            ),
            note = "Wildlife never edits or deletes an iNaturalist record",
        )
        ObservationRecordLine(
            photoModel = null,
            title = "European robin",
            titleIsSpecies = true,
            meta = "12 Aug 2026 · Girona · 2 photos",
            markLabel = "Research",
            markTint = colors.confirmed,
            contextLabel = "Region · Mediterranean Europe",
            contextTint = colors.oliveStrong,
        )
        ObservationRecordLine(
            photoModel = null,
            title = "Not identified yet",
            titleIsSpecies = false,
            meta = "13 Aug 2026 · Montseny",
        )
    }
}
