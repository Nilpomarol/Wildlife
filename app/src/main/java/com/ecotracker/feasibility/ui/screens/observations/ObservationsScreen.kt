package com.wildlife.feasibility.ui.screens.observations

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.components.FieldGuidePage
import com.wildlife.feasibility.ui.components.RecordHead
import com.wildlife.feasibility.ui.components.RecordTally
import com.wildlife.feasibility.ui.components.ObservationRecordLine
import com.wildlife.feasibility.ui.components.SectionRule
import com.wildlife.feasibility.ui.components.WildlifeScaffold
import com.wildlife.feasibility.ui.components.WildlifeLoadingState
import com.wildlife.feasibility.ui.theme.FieldStampStyle
import com.wildlife.feasibility.ui.theme.WildlifeOutlineSubtle
import com.wildlife.feasibility.ui.theme.WildlifeSurface
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import java.text.DateFormat
import java.util.Date

/**
 * Observations: the ledger of everything the user has made public on iNaturalist.
 *
 * iNaturalist owns every record here. The page only reads it, and opens the public record.
 */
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
    // Semantic accents are read in composable scope; the LazyListScope builder below is not.
    val colors = WildlifeTheme.colors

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
        FieldGuidePage {
            Column(Modifier.fillMaxSize().padding(padding)) {
                // Outside the list's padding and above its scroll, so the strip keeps the
                // same full-bleed position it holds in Collection's other sections. Drawn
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
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = PaddingValues(
                        top = WildlifeSpacing.Card,
                        start = WildlifeSpacing.Screen,
                        end = WildlifeSpacing.Screen,
                        bottom = WildlifeSpacing.Section,
                    ),
                    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
                ) {
                    if (state.publicObservations.isNotEmpty()) item("ledger-head") {
                        val confirmed = state.publicObservations.count { it.qualityGrade == "research" }
                        val waiting = state.publicObservations.count { it.qualityGrade == "needs_id" }
                        RecordHead(
                            tallies = listOf(
                                RecordTally.of(state.publicObservations.size, "Public", colors.parchmentDim),
                                RecordTally.of(confirmed, "Research Grade", colors.confirmed),
                                RecordTally.of(waiting, "Needs ID", colors.gold),
                            ),
                            note = "Wildlife never edits or deletes an iNaturalist record",
                        )
                    }
                    state.message?.let { message -> item("message") { MessageBanner(message) } }
                    if (state.account == null) {
                        item("unlinked") {
                            Note(
                                "Link iNaturalist to see your public observations here.",
                            )
                        }
                    }

                    item("rule-public") {
                        Rule(
                            if (state.taxonFilter == null) "Public history" else "This species",
                            colors.parchmentFaint,
                        )
                    }
                    if (state.publicObservations.isEmpty()) {
                        item("public-empty") {
                            Note(
                                if (state.taxonFilter == null) {
                                    "No stored public observations yet."
                                } else {
                                    "No public sightings of this species yet."
                                },
                            )
                        }
                    } else {
                        items(state.publicObservations, key = { it.uuid }) { observation ->
                            PublicRecordLine(observation, onOpenObservation)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicRecordLine(
    observation: PublicObservationUi,
    onOpenObservation: (String) -> Unit,
) {
    val colors = WildlifeTheme.colors
    ObservationRecordLine(
        photoModel = observation.photoUrl,
        title = observation.label,
        titleIsSpecies = observation.taxonId != null,
        meta = publicMeta(observation),
        markLabel = if (observation.qualityGrade == "research") "Research" else null,
        markTint = colors.confirmed,
        contextLabel = observation.regionalContext?.label,
        contextTint = observation.regionalContext?.let {
            if (it.countsTowardRegion) colors.oliveStrong else colors.parchmentFaint
        },
        onClick = { onOpenObservation(observation.uuid) },
    )
}

@Composable
private fun Rule(label: String, accent: Color) {
    Column {
        Spacer(Modifier.height(WildlifeSpacing.Card))
        SectionRule(label, accent)
        Spacer(Modifier.height(WildlifeSpacing.Micro))
    }
}

/** A stamped aside: guidance and empty states, in the page's record voice. */
@Composable
private fun Note(text: String) {
    Text(
        text.uppercase(),
        style = FieldStampStyle,
        color = WildlifeTheme.colors.parchmentDim,
        modifier = Modifier.padding(horizontal = WildlifeSpacing.Micro),
    )
}

@Composable
private fun MessageBanner(message: String) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .background(WildlifeSurface.copy(alpha = 0.90f))
            .border(1.dp, WildlifeOutlineSubtle, RoundedCornerShape(9.dp))
            .padding(WildlifeSpacing.Card),
    ) {
        Text(
            message.uppercase(),
            style = FieldStampStyle,
            color = WildlifeTheme.colors.parchmentDim,
        )
    }
}

private fun publicMeta(observation: PublicObservationUi): String = buildList {
    add(dateMedium(observation.observedAtMs))
    observation.place?.let { add(if (observation.location?.obscured == true) "$it area" else it) }
}.joinToString(" · ")

private fun dateMedium(ms: Long?) = if (ms == null) "Date unknown" else DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(ms))

@Preview(showBackground = true, backgroundColor = 0xFF0E1209, widthDp = 390, heightDp = 1000)
@Composable
private fun ObservationsPreview() = WildlifeTheme {
    ObservationsScreen(
        state = previewState(),
        onBack = {}, onSync = {}, onOpenObservation = {},
    )
}

@Preview(
    name = "Large font",
    showBackground = true,
    backgroundColor = 0xFF0E1209,
    widthDp = 390,
    heightDp = 1000,
    fontScale = 1.5f,
)
@Composable
private fun ObservationsLargeFontPreview() = WildlifeTheme {
    ObservationsScreen(
        state = previewState(),
        onBack = {}, onSync = {}, onOpenObservation = {},
    )
}

@Preview(name = "Empty", showBackground = true, backgroundColor = 0xFF0E1209, widthDp = 390)
@Composable
private fun ObservationsEmptyPreview() = WildlifeTheme {
    ObservationsScreen(
        state = ObservationsUiState(),
        onBack = {}, onSync = {}, onOpenObservation = {},
    )
}

private fun previewState() = ObservationsUiState(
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
)
