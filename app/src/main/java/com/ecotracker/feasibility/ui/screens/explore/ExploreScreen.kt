package com.wildlife.feasibility.ui.screens.explore

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.NearbySpecies
import com.wildlife.feasibility.ui.components.SpeciesGrid
import com.wildlife.feasibility.ui.components.SpeciesCardModel
import com.wildlife.feasibility.ui.components.SpeciesCardPhotoKind
import com.wildlife.feasibility.ui.components.JournalTab
import com.wildlife.feasibility.ui.components.WildlifeScaffold
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.WildlifeTheme

/**
 * What has been seen near the user, in the previous look until step 7. The species guide that was
 * here is now Collection.
 */
@Composable
fun ExploreScreen(
    state: ExploreUiState,
    onOpenTaxon: (Long) -> Unit,
    onDiscoverNearby: () -> Unit,
    bottomBar: @Composable () -> Unit = {},
) {
    WildlifeScaffold(title = "Near me", onBack = null, bottomBar = bottomBar) { innerPadding ->
        NearbyDiscoveryContent(
            state = state.nearby,
            onDiscover = onDiscoverNearby,
            onOpenTaxon = onOpenTaxon,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
private fun NearbyDiscoveryContent(
    state: NearbyDiscoveryState,
    onDiscover: () -> Unit,
    onOpenTaxon: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var artwork by rememberSaveable { mutableStateOf(NearbyArtwork.SILHOUETTES) }
    SpeciesGrid(
        entries = state.species,
        key = NearbySpecies::taxonId,
        model = { it.nearbyCard(artwork) },
        onClick = { onOpenTaxon(it.taxonId) },
        modifier = modifier.fillMaxSize(),
        header = {
            Column(verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small)) {
                NearbyDiscoveryHeader(state = state, onDiscover = onDiscover)
                NearbyArtworkSelector(selected = artwork, onSelected = { artwork = it })
                if (state.loading) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
                state.errorMessage?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (state.requested && !state.loading && state.errorMessage == null) {
                    if (state.species.isEmpty()) {
                        Text(
                            text = "No species from the selected regional guide appeared in the returned research-grade reports for this area and calendar month.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = "${state.species.size} reported species",
                            style = MaterialTheme.typography.titleMedium,
                            color = WildlifeTheme.colors.parchment,
                        )
                        Text(
                            text = "Ordered by iNaturalist reporting frequency. This is not rarity or a prediction that a species will be present.",
                            style = MaterialTheme.typography.labelMedium,
                            color = WildlifeTheme.colors.mutedText,
                        )
                    }
                }
            }
        },
    )
}

@Composable
private fun NearbyDiscoveryHeader(
    state: NearbyDiscoveryState,
    onDiscover: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(WildlifeSpacing.Small),
            verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "What has been seen nearby?",
                        style = MaterialTheme.typography.titleSmall,
                        color = WildlifeTheme.colors.parchment,
                    )
                    Text(
                        text = "${state.radiusKm} km this month · location used once, never tracked.",
                        style = MaterialTheme.typography.labelMedium,
                        color = WildlifeTheme.colors.mutedText,
                    )
                }
                Button(
                    onClick = onDiscover,
                    enabled = !state.loading,
                    modifier = Modifier.padding(start = WildlifeSpacing.Small),
                ) {
                    Text(if (state.loading) "Checking…" else "Check")
                }
            }
        }
    }
}

private enum class NearbyArtwork {
    SILHOUETTES,
    REFERENCE_PHOTOS,
}

@Composable
private fun NearbyArtworkSelector(
    selected: NearbyArtwork,
    onSelected: (NearbyArtwork) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup()
            .semantics { contentDescription = "Nearby artwork" },
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
    ) {
        NearbyArtwork.entries.forEach { artwork ->
            JournalTab(
                label = when (artwork) {
                    NearbyArtwork.SILHOUETTES -> "Silhouettes"
                    NearbyArtwork.REFERENCE_PHOTOS -> "Reference photos"
                },
                selected = artwork == selected,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .selectable(
                        selected = artwork == selected,
                        onClick = { onSelected(artwork) },
                        role = Role.RadioButton,
                    ),
            )
        }
    }
}

/** Reference photos use the wider credited-image policy, with the compact credit on the plate. */
private fun NearbySpecies.nearbyCard(artwork: NearbyArtwork): SpeciesCardModel {
    val referencePhoto = if (artwork == NearbyArtwork.REFERENCE_PHOTOS) tilePhotoUrl() else null
    return SpeciesCardModel(
        key = "nearby:$taxonId",
        label = commonName ?: scientificName,
        supportingText = scientificName,
        photoUrl = referencePhoto,
        photoKind = referencePhoto?.let { SpeciesCardPhotoKind.REFERENCE },
        photoAttribution = if (referencePhoto != null) tileAttribution() else null,
        silhouetteUrl = silhouetteUrl,
        silhouetteMatchRank = silhouetteMatchRank,
        fallbackSilhouetteGroup = taxonGroup,
        supportingTextItalic = true,
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF080B09, widthDp = 390, heightDp = 720)
@Composable
private fun NearbyErrorPreview() {
    WildlifeTheme {
        NearbyDiscoveryContent(
            state = NearbyDiscoveryState(
                requested = true,
                errorMessage = "Location is unavailable. Try again with device location enabled.",
            ),
            onDiscover = {},
            onOpenTaxon = {},
        )
    }
}
