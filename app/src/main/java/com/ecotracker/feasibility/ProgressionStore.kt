package com.wildlife.feasibility

import android.content.Context

/** What the user chose for the profile. It stays on the phone. */
class ProgressionStore(context: Context) {
    private val preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    /** Null until the user writes one. */
    fun name(userId: Long): String? = preferences.getString("$KEY_NAME_PREFIX$userId", null)

    fun chooseName(userId: Long, name: String) {
        preferences.edit().putString("$KEY_NAME_PREFIX$userId", name.trim().ifEmpty { null }).apply()
    }

    fun changes() = preferences.changes()

    fun clear(): Boolean = preferences.edit().clear().commit()

    companion object {
        internal const val PREFERENCES = "wildlife_progression"
        private const val KEY_NAME_PREFIX = "name_"
    }
}
