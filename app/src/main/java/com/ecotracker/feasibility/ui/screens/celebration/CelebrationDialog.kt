package com.wildlife.feasibility.ui.screens.celebration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.wildlife.feasibility.WildlifeNetworkIdentity
import com.wildlife.feasibility.data.Observation
import com.wildlife.feasibility.game.CelebratedSighting
import com.wildlife.feasibility.game.Celebration
import com.wildlife.feasibility.game.GameContent
import com.wildlife.feasibility.game.Progress
import com.wildlife.feasibility.game.RewardType
import com.wildlife.feasibility.game.calculateProgress
import com.wildlife.feasibility.ui.components.RecordLine
import com.wildlife.feasibility.ui.theme.ScientificNameStyle
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import java.text.NumberFormat

@Composable
fun CelebrationDialog(
    celebration: Celebration,
    onDismiss: () -> Unit,
    onOpenCollection: () -> Unit,
) {
    val visible = remember { MutableTransitionState(false).apply { targetState = true } }
    Dialog(onDismissRequest = onDismiss) {
        AnimatedVisibility(visible, enter = fadeIn() + scaleIn(initialScale = 0.92f)) {
            CelebrationCard(celebration, onDismiss, onOpenCollection)
        }
    }
}

@Composable
fun CelebrationCard(
    celebration: Celebration,
    onDismiss: () -> Unit,
    onOpenCollection: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, WildlifeTheme.colors.oliveStrong),
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(WildlifeSpacing.Screen),
            verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
        ) {
            when (celebration) {
                is Celebration.History -> HistoryContent(celebration)
                is Celebration.Sightings -> celebration.sightings.singleOrNull()
                    ?.let { SightingContent(it) }
                    ?: SightingsContent(celebration)
            }
            LevelLine(celebration.progress)
            Button(onClick = onOpenCollection, modifier = Modifier.fillMaxWidth()) {
                Text("See my collection")
            }
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text("Close") }
        }
    }
}

@Composable
private fun ColumnScope.HistoryContent(history: Celebration.History) {
    Title("Your wildlife so far")
    Message("Everything you had already shared on iNaturalist counts in Wildlife.")
    RecordLine("Observations", number(history.observationCount))
    RecordLine("Species", number(history.progress.speciesCount))
    XpTotal("${number(history.progress.xp)} XP")
}

@Composable
private fun ColumnScope.SightingContent(sighting: CelebratedSighting) {
    val observation = sighting.observation
    if (observation.photoUrl != null) {
        SightingPhoto(
            observation,
            Modifier.fillMaxWidth().height(200.dp).clip(MaterialTheme.shapes.medium),
        )
    }
    Title(if (sighting.isNew) "Your observation is now public" else "The community confirmed it")
    Text(observation.displayName, style = MaterialTheme.typography.titleLarge)
    if (observation.commonName != null && observation.scientificName != null) {
        Text(
            observation.scientificName,
            style = ScientificNameStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Message(
        when {
            !sighting.isNew -> "It is now Research Grade: people agree on what you saw, " +
                "which makes your record useful to science."
            sighting.isResearchGrade -> "It is already Research Grade: people agree on what you saw."
            else -> "Naturalists and scientists everywhere can now see what you found."
        },
    )
    if (sighting.rewards.isEmpty()) {
        Message(
            if (observation.captive) "Captive and cultivated species do not earn XP."
            else "You have already earned the XP for this species this week.",
        )
    } else {
        sighting.rewards.forEach { RecordLine(it.type.label, "+${number(it.xp)}") }
        XpTotal("+${number(sighting.xp)} XP")
    }
}

@Composable
private fun ColumnScope.SightingsContent(celebration: Celebration.Sightings) {
    val sightings = celebration.sightings
    Title(
        when {
            sightings.all(CelebratedSighting::isNew) -> "${sightings.size} observations are now public"
            sightings.none(CelebratedSighting::isNew) -> "The community confirmed ${sightings.size} sightings"
            else -> "Good news about ${sightings.size} sightings"
        },
    )
    sightings.take(MAX_ROWS).forEach { SightingRow(it) }
    if (sightings.size > MAX_ROWS) Message("And ${number(sightings.size - MAX_ROWS)} more")
    XpTotal("+${number(celebration.xp)} XP")
}

@Composable
private fun SightingRow(sighting: CelebratedSighting) {
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SightingPhoto(
            sighting.observation,
            Modifier
                .size(48.dp)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        )
        Column(Modifier.weight(1f)) {
            Text(
                sighting.observation.displayName,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                if (sighting.isNew) "Now public" else "Research Grade",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            "+${number(sighting.xp)}",
            style = MaterialTheme.typography.labelLarge,
            color = WildlifeTheme.colors.gold,
        )
    }
}

/** The user's own photo, described by the name printed next to it. */
@Composable
private fun SightingPhoto(observation: Observation, modifier: Modifier) {
    AsyncImage(
        model = ImageRequest.Builder(LocalContext.current)
            .data(observation.photoUrl)
            .setHeader("User-Agent", WildlifeNetworkIdentity.REFERENCE_MEDIA_USER_AGENT)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier,
    )
}

@Composable
private fun Title(text: String) = Text(
    text,
    style = MaterialTheme.typography.headlineLarge,
    modifier = Modifier.semantics { heading() },
)

@Composable
private fun Message(text: String) = Text(
    text,
    style = MaterialTheme.typography.bodyMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
)

@Composable
private fun ColumnScope.XpTotal(text: String) = Text(
    text,
    style = MaterialTheme.typography.headlineMedium,
    color = WildlifeTheme.colors.gold,
    modifier = Modifier.align(Alignment.End),
)

@Composable
private fun LevelLine(progress: Progress) = Message(
    progress.xpToNextLevel?.let {
        "Level: ${progress.level.displayName}. ${number(it)} XP to ${progress.nextLevel?.displayName}."
    } ?: "Level: ${progress.level.displayName}, the highest there is.",
)

private val RewardType.label: String
    get() = when (this) {
        RewardType.OBSERVATION -> "Observation"
        RewardType.NEW_SPECIES -> "New species"
        RewardType.RESEARCH_GRADE -> "Research Grade"
        RewardType.REGIONAL_DISCOVERY -> "Regional guide"
        RewardType.REGIONAL_RARITY -> "Rarity bonus"
        RewardType.REGIONAL_ICON -> "Regional Icon"
        RewardType.ESSENTIALS_COMPLETE -> "All Essentials"
        RewardType.ICONS_COMPLETE -> "All Icons"
    }

private val Observation.displayName: String
    get() = commonName ?: scientificName ?: "Not identified yet"

private fun number(value: Int): String = NumberFormat.getIntegerInstance().format(value)

private const val MAX_ROWS = 8

@Preview(widthDp = 340)
@Composable
private fun NewSightingPreview() {
    val robin = previewObservation(2, "European robin", "Erithacus rubecula")
    val progress = previewProgress(robin)
    CelebrationPreview(
        Celebration.Sightings(
            listOf(CelebratedSighting(robin, isNew = true, rewards = progress.rewards)),
            progress,
            news = emptyList(),
        ),
    )
}

@Preview(widthDp = 340)
@Composable
private fun HistoryPreview() = CelebrationPreview(
    Celebration.History(635, previewProgress(previewObservation(1, "Red fox", "Vulpes vulpes"))),
)

@Composable
private fun CelebrationPreview(celebration: Celebration) = WildlifeTheme {
    CelebrationCard(celebration, onDismiss = {}, onOpenCollection = {})
}

private fun previewProgress(observation: Observation) =
    calculateProgress(listOf(observation), GameContent(emptyList(), emptyMap(), emptyMap()))

private fun previewObservation(id: Long, commonName: String, scientificName: String) = Observation(
    id = id, uuid = "$id", observedOn = "2026-05-12", observedAtMs = null, createdAtMs = null,
    updatedAtMs = 0, qualityGrade = "needs_id", captive = false, latitude = null, longitude = null,
    obscured = false, placeIds = emptyList(), taxonId = id, speciesId = id, taxonRank = "species",
    scientificName = scientificName, commonName = commonName, iconicTaxon = null, photoUrl = null,
    photoLicence = null, photoAttribution = null,
)
