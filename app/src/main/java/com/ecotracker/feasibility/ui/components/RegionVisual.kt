package com.wildlife.feasibility.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forest
import androidx.compose.material.icons.filled.Landscape
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Waves
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.wildlife.feasibility.ui.theme.CaribbeanTurquoise
import com.wildlife.feasibility.ui.theme.EastAfricaOchre
import com.wildlife.feasibility.ui.theme.MediterraneanTerracotta
import com.wildlife.feasibility.ui.theme.WildlifeOliveStrong

/** Icon and accent used to give each installed region a stable, recognisable identity. */
data class RegionVisual(val icon: ImageVector, val accent: Color)

fun regionVisual(regionKey: String): RegionVisual = when (regionKey) {
    "mediterranean_europe" -> RegionVisual(Icons.Filled.Forest, MediterraneanTerracotta)
    "east_africa" -> RegionVisual(Icons.Filled.Landscape, EastAfricaOchre)
    "caribbean" -> RegionVisual(Icons.Filled.Waves, CaribbeanTurquoise)
    else -> RegionVisual(Icons.Filled.Public, WildlifeOliveStrong)
}
