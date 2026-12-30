package com.wildlife.feasibility

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** The last species opened from the search, the newest first. Only on the device. */
class RecentSearchStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences("recent_search", Context.MODE_PRIVATE)

    val taxa: Flow<List<Long>> = preferences.changes().map { read() }

    fun opened(taxonId: Long) =
        preferences.edit().putString(KEY_TAXA, (listOf(taxonId) + (read() - taxonId)).take(KEPT).joinToString(",")).apply()

    fun clear() = preferences.edit().clear().commit()

    private fun read() = preferences.getString(KEY_TAXA, null).orEmpty().split(",").mapNotNull(String::toLongOrNull)

    private companion object {
        const val KEY_TAXA = "taxa"
        const val KEPT = 6
    }
}
