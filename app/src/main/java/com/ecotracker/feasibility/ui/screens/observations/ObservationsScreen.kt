package com.wildlife.feasibility.ui.screens.observations

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.wildlife.feasibility.WildlifeNetworkIdentity
import com.wildlife.feasibility.ui.components.WildlifeScaffold
import com.wildlife.feasibility.ui.components.WildlifeLoadingState
import com.wildlife.feasibility.ui.theme.DisplayFontFamily
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import java.text.DateFormat
import java.util.Date

@Composable
fun ObservationsScreen(
    state: ObservationsUiState,
    onBack: (() -> Unit)?,
    onSync: () -> Unit,
    onOpenObservation: (String) -> Unit,
    title: String = "Observations",
    /** Pinned under the app bar, above the ledger: Collection's index strip goes here. */
    header: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
) {
    WildlifeScaffold(
        title = title,
        onBack = onBack,
        actions = {
            IconButton(onClick = onSync, enabled = state.account != null && !state.syncing) {
                Icon(Icons.Outlined.Refresh, "Sync observations")
            }
        },
        bottomBar = bottomBar,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // Outside the list's padding and above its scroll, so the strip keeps the same
            // full-bleed position it holds in Collection's other sections. It is drawn
            // before the loading branch, so switching section does not blank the strip.
            header()
            if (state.isLoading && state.publicObservations.isEmpty()) {
                WildlifeLoadingState(
                    label = "Opening your observation records…",
                    modifier = Modifier.weight(1f),
                )
                return@Column
            }
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(
                    top = WildlifeSpacing.Card,
                    start = WildlifeSpacing.Screen,
                    end = WildlifeSpacing.Screen,
                    bottom = WildlifeSpacing.Section,
                ),
                verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            ) {
                item {
                    Text(
                        text = "Your public iNaturalist observations. Wildlife never edits or deletes them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = WildlifeTheme.colors.mutedText,
                        modifier = Modifier.padding(bottom = WildlifeSpacing.Micro),
                    )
                }
                state.message?.let { message -> item { MessageBanner(message) } }
                if (state.account == null) {
                    item {
                        Text(
                            text = "Link iNaturalist to see your public observations here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item {
                    SectionHeader(
                        title = if (state.taxonFilter == null) "Public observations" else "This species",
                        count = state.publicObservations.size,
                        hint = if (state.taxonFilter == null) {
                            "Newest first"
                        } else {
                            "Your public iNaturalist sightings of this species"
                        },
                    )
                }
                if (state.publicObservations.isEmpty()) {
                    item {
                        Text(
                            text = "No stored public observations yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.publicObservations, key = { it.uuid }) { observation ->
                        PublicObservationRow(observation, onOpenObservation)
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicObservationRow(
    observation: PublicObservationUi,
    onOpenObservation: (String) -> Unit,
) {
    ObservationCard {
        IdentityRow(
            photoModel = observation.photoUrl,
            title = observation.label,
            meta = publicMeta(observation),
            confirmedBadge = observation.qualityGrade == "research",
            regionalContext = observation.regionalContext,
        ) {
            IconButton(onClick = { onOpenObservation(observation.uuid) }) {
                Icon(Icons.AutoMirrored.Outlined.OpenInNew, "Open public record", tint = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

/** The shared bordered, softly-rounded row container. */
@Composable
private fun ObservationCard(content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(11.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) {
        content()
    }
}

@Composable
private fun IdentityRow(
    photoModel: String?,
    title: String,
    meta: String,
    confirmedBadge: Boolean = false,
    regionalContext: RegionalContextUi? = null,
    trailing: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = Modifier.padding(WildlifeSpacing.Small),
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RowThumbnail(photoModel, confirmedBadge)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = DisplayFontFamily,
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium,
                color = WildlifeTheme.colors.mutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            regionalContext?.let { context ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Outlined.Public,
                        contentDescription = null,
                        tint = if (context.countsTowardRegion) WildlifeTheme.colors.oliveStrong else WildlifeTheme.colors.mutedText,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = context.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (context.countsTowardRegion) MaterialTheme.colorScheme.onSurfaceVariant else WildlifeTheme.colors.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        trailing()
    }
}

@Composable
private fun RowThumbnail(model: String?, confirmedBadge: Boolean) {
    val context = LocalContext.current
    Box {
        if (model != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(model)
                    .crossfade(true)
                    .setHeader("User-Agent", WildlifeNetworkIdentity.REFERENCE_MEDIA_USER_AGENT)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            )
        }
        if (confirmedBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(18.dp)
                    .background(WildlifeTheme.colors.confirmed, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Outlined.Biotech,
                    contentDescription = "Research grade",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(12.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, count: Int, hint: String) {
    Column(
        modifier = Modifier.padding(top = WildlifeSpacing.Card, bottom = WildlifeSpacing.Micro),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(WildlifeTheme.colors.oliveStrong, CircleShape),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = WildlifeTheme.colors.mutedText,
            )
        }
        Text(
            text = hint,
            style = MaterialTheme.typography.bodySmall,
            color = WildlifeTheme.colors.mutedText,
            modifier = Modifier.padding(start = 15.dp),
        )
    }
}

@Composable
private fun MessageBanner(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
            .padding(WildlifeSpacing.Card),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun publicMeta(observation: PublicObservationUi): String = buildList {
    add(dateMedium(observation.observedAtMs))
    add(qualityLabel(observation.qualityGrade))
    observation.place?.let { add(if (observation.location?.obscured == true) "$it area" else it) }
}.joinToString(" · ")

private fun dateMedium(ms: Long) = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ms))

private fun qualityLabel(quality: String) = if (quality == "research") "Research grade" else "Needs ID"

@Preview(showBackground = true, backgroundColor = 0xFF080B09, widthDp = 390, heightDp = 900)
@Composable
private fun ObservationsPreview() = WildlifeTheme {
    ObservationsScreen(
        state = ObservationsUiState(
            publicObservations = listOf(
                PublicObservationUi(
                    uuid = "u1",
                    taxonId = 42,
                    label = "European robin",
                    observedAtMs = 1_721_000_000_000,
                    qualityGrade = "research",
                    photoUrl = null,
                    location = null,
                    place = "Girona",
                ),
            ),
        ),
        onBack = {}, onSync = {}, onOpenObservation = {},
    )
}
