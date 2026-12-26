package com.wildlife.feasibility.ui.album

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import com.wildlife.feasibility.ui.theme.AlbumShapes
import com.wildlife.feasibility.ui.theme.AlbumTheme
import com.wildlife.feasibility.ui.theme.WildlifeSpacing

/**
 * The part of the world with some [areas], and a [note] about how exact it is.
 *
 * @param wide true when iNaturalist publishes only a wide area, drawn as a circle.
 */
@Composable
fun AreaMap(areas: List<GeoPoint>, description: String, note: String, modifier: Modifier = Modifier, wide: Boolean = false) {
    val width = LocalConfiguration.current.screenWidthDp - 2 * WildlifeSpacing.Screen.value
    LandMap(
        MapWindow.around(areas, width / MAP_HEIGHT),
        description,
        modifier
            .padding(horizontal = WildlifeSpacing.Screen)
            .fillMaxWidth()
            .height(MAP_HEIGHT.dp)
            .clip(AlbumShapes.Panel),
        points = if (wide) emptyList() else areas,
        zones = if (wide) areas else emptyList(),
    )
    Text(
        note,
        Modifier.padding(horizontal = WildlifeSpacing.Screen, vertical = WildlifeSpacing.Small),
        style = AlbumTheme.type.small,
        color = AlbumTheme.colors.inkSoft,
    )
}

private const val MAP_HEIGHT = 200f
