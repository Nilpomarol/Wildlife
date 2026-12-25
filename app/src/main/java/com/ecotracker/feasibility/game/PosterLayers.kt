package com.wildlife.feasibility.game

/** How many species found in a region fill in each layer of its landscape, in order. */
val POSTER_LAYER_SPECIES = listOf(1, 10, 25, 50, 100, 250)

/** The layers filled in so far, from 0 to 6. */
fun posterLayers(speciesFound: Int): Int = POSTER_LAYER_SPECIES.count { speciesFound >= it }

/** How many more species fill in the next layer, or null when the landscape is complete. */
fun speciesToNextLayer(speciesFound: Int): Int? =
    POSTER_LAYER_SPECIES.firstOrNull { speciesFound < it }?.minus(speciesFound)
