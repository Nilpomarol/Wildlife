package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.wildlife.feasibility.ui.theme.AlbumTheme

/**
 * One of the user's photos, or the drawing of its [group] when there is none or it is not on the
 * phone.
 *
 * @param silhouette of the species, when it is known, instead of the drawing of its group.
 * @param large asks for the size that fills a screen. If only the usual one is on the phone, it
 * shows that.
 */
@Composable
fun UserPhoto(
    url: String?,
    group: String,
    modifier: Modifier = Modifier,
    large: Boolean = false,
    description: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    silhouette: Silhouette? = null,
) {
    val colors = AlbumTheme.colors
    val sizes = remember(url, large) {
        listOfNotNull(url?.takeIf { large }?.replace("/medium.", "/large."), url).distinct()
    }
    var failed by remember(sizes) { mutableIntStateOf(0) }
    val photo = sizes.getOrNull(failed)
    Box(
        modifier.background(if (photo == null) colors.cardRule else colors.slot),
        contentAlignment = Alignment.Center,
    ) {
        if (photo == null) SpeciesSilhouette(silhouette, group, Modifier.fillMaxSize(0.82f), colors.onCard)
        else AsyncImage(photo, description, Modifier.fillMaxSize(), contentScale = contentScale, onError = { failed++ })
    }
}
