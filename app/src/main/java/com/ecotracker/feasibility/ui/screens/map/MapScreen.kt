package com.wildlife.feasibility.ui.screens.map

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.wildlife.feasibility.ui.components.WildlifeScaffold

/** The user's map in the previous look, on a page of its own until step 6 replaces it. */
@Composable
fun MapScreen(
    accountLinked: Boolean,
    map: PersonalObservationMap,
    regionalProgress: List<RegionalMapProgress>,
    onOpenObservation: (String) -> Unit,
    onMapVisibilityChanged: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    WildlifeScaffold(title = "My map", onBack = onBack) { innerPadding ->
        PersonalMapContent(
            accountLinked = accountLinked,
            map = map,
            regionalProgress = regionalProgress,
            onOpenObservation = onOpenObservation,
            onMapVisibilityChanged = onMapVisibilityChanged,
            modifier = Modifier.fillMaxSize().padding(innerPadding),
        )
    }
}
