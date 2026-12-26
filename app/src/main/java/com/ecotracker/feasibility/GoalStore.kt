package com.wildlife.feasibility

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** What the user wants to complete: one series of a region, or its Essentials when [seriesKey] is null. */
data class ChosenGoal(val regionKey: String, val seriesKey: String?)

/** Keeps the goal on the device. Null until the user chooses one. */
class GoalStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("goal", Context.MODE_PRIVATE)

    val chosen: Flow<ChosenGoal?> = preferences.changes().map {
        preferences.getString(KEY_REGION, null)?.let { ChosenGoal(it, preferences.getString(KEY_SERIES, null)) }
    }

    fun choose(goal: ChosenGoal) =
        preferences.edit().putString(KEY_REGION, goal.regionKey).putString(KEY_SERIES, goal.seriesKey).apply()

    fun clear() = preferences.edit().clear().commit()

    private companion object {
        const val KEY_REGION = "region_key"
        const val KEY_SERIES = "series_key"
    }
}
