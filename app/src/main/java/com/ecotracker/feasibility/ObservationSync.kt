package com.wildlife.feasibility

import android.content.Context
import com.wildlife.feasibility.data.WildlifeRepository

object ObservationSync {
    /** Updates the local copy of the user's observations. Screens follow the change themselves. */
    suspend fun run(context: Context) {
        val result = WildlifeRepository.get(context).sync() ?: return
        if (result.added > 0) {
            ShareStore(context).clear()
            MapSaver.schedule(context)
        }
    }
}
