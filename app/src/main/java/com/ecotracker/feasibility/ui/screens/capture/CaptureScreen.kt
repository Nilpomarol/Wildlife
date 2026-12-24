package com.wildlife.feasibility.ui.screens.capture

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wildlife.feasibility.ui.components.FieldGuidePage
import com.wildlife.feasibility.ui.components.WildlifeScaffold
import com.wildlife.feasibility.ui.theme.WildlifeSpacing
import com.wildlife.feasibility.ui.theme.WildlifeTheme
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

data class SharedPhotoUi(val uri: String, val takenAt: LocalDateTime?, val hasLocation: Boolean)

data class CaptureUiState(
    val photos: List<SharedPhotoUi> = emptyList(),
    val accountLinked: Boolean = true,
    val message: String? = null,
    val notInstalled: Boolean = false,
)

/** One step between the phone's gallery and iNaturalist's own form. */
@Composable
fun CaptureScreen(
    state: CaptureUiState,
    onBack: () -> Unit,
    onChoosePhotos: () -> Unit,
    onRemovePhoto: (String) -> Unit,
    onShare: () -> Unit,
    onLinkAccount: () -> Unit,
    onInstallINaturalist: () -> Unit,
    onUseWebsite: () -> Unit,
    onDismissNotInstalled: () -> Unit,
) {
    WildlifeScaffold(title = "Share a sighting", onBack = onBack) { innerPadding ->
        FieldGuidePage {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = WildlifeSpacing.Screen),
                verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Screen),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = WildlifeSpacing.Screen),
                    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Small),
                ) {
                    Text(
                        text = "Choose photos of one animal or plant, taken with your phone's " +
                            "camera. iNaturalist opens with them and helps you identify it.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    state.message?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        )
                    }
                }

                if (state.photos.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = WildlifeSpacing.Screen),
                        horizontalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
                    ) {
                        items(state.photos, key = SharedPhotoUi::uri) { photo ->
                            PhotoTile(photo, onRemove = { onRemovePhoto(photo.uri) })
                        }
                    }
                }

                Column(
                    modifier = Modifier.padding(horizontal = WildlifeSpacing.Screen),
                    verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Card),
                ) {
                    if (state.photos.isEmpty()) {
                        Button(onClick = onChoosePhotos, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Outlined.PhotoLibrary, contentDescription = null)
                            Text("Choose photos", Modifier.padding(start = WildlifeSpacing.Small))
                        }
                    } else {
                        ReadyToShare(state.photos, onShare, onChoosePhotos)
                    }
                    if (!state.accountLinked) {
                        Text(
                            text = "Link your iNaturalist account so Wildlife can add this sighting " +
                                "to your collection.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedButton(onClick = onLinkAccount, modifier = Modifier.fillMaxWidth()) {
                            Text("Link iNaturalist")
                        }
                    }
                }
            }
        }
    }

    if (state.notInstalled) {
        AlertDialog(
            onDismissRequest = onDismissNotInstalled,
            title = { Text("iNaturalist is not installed") },
            text = {
                Text(
                    "Observations are created in the free iNaturalist app. You can also use its " +
                        "website, where you will need to choose the photos again.",
                )
            },
            confirmButton = {
                TextButton(onClick = onInstallINaturalist) { Text("Get the app") }
            },
            dismissButton = {
                TextButton(onClick = onUseWebsite) { Text("Use the website") }
            },
        )
    }
}

@Composable
private fun ReadyToShare(
    photos: List<SharedPhotoUi>,
    onShare: () -> Unit,
    onChoosePhotos: () -> Unit,
) {
    // iNaturalist takes the date and place from any of the photos, so one is enough.
    val missing = listOfNotNull(
        "date".takeIf { photos.all { it.takenAt == null } },
        "location".takeIf { photos.none(SharedPhotoUi::hasLocation) },
    )
    if (missing.isNotEmpty()) {
        Text(
            text = "No ${missing.joinToString(" or ")} saved in " +
                (if (photos.size == 1) "this photo" else "these photos") +
                ". Add it in iNaturalist before you submit.",
            style = MaterialTheme.typography.bodyMedium,
            color = WildlifeTheme.colors.gold,
        )
    }
    Button(onClick = onShare, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null)
        Text("Continue in iNaturalist", Modifier.padding(start = WildlifeSpacing.Small))
    }
    OutlinedButton(onClick = onChoosePhotos, modifier = Modifier.fillMaxWidth()) {
        Text("Add photos")
    }
    Text(
        text = "Submit it there, then come back. Wildlife celebrates it as soon as it is public.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun PhotoTile(photo: SharedPhotoUi, onRemove: () -> Unit) {
    Column(
        modifier = Modifier.width(PhotoTileSize),
        verticalArrangement = Arrangement.spacedBy(WildlifeSpacing.Micro),
    ) {
        Box(
            Modifier
                .size(PhotoTileSize)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            AsyncImage(
                model = photo.uri,
                contentDescription = "Chosen photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            IconButton(onClick = onRemove, modifier = Modifier.align(Alignment.TopEnd)) {
                Icon(
                    Icons.Outlined.Close,
                    contentDescription = "Remove photo",
                    tint = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.72f), CircleShape)
                        .padding(WildlifeSpacing.Micro),
                )
            }
        }
        Text(
            text = photo.takenAt?.format(photoDate) ?: "No date",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = if (photo.hasLocation) "Location saved" else "No location",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private val PhotoTileSize = 168.dp
private val photoDate = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun CaptureEmptyPreview() = CapturePreview(CaptureUiState(accountLinked = false))

@Preview(widthDp = 390, heightDp = 780)
@Composable
private fun CapturePhotosPreview() = CapturePreview(
    CaptureUiState(
        photos = listOf(
            SharedPhotoUi("one", LocalDateTime.of(2026, 5, 12, 9, 30), hasLocation = false),
            SharedPhotoUi("two", null, hasLocation = false),
        ),
    ),
)

@Composable
private fun CapturePreview(state: CaptureUiState) = WildlifeTheme {
    CaptureScreen(
        state = state,
        onBack = {}, onChoosePhotos = {}, onRemovePhoto = {}, onShare = {}, onLinkAccount = {},
        onInstallINaturalist = {}, onUseWebsite = {}, onDismissNotInstalled = {},
    )
}
