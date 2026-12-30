package com.wildlife.feasibility

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

enum class ThemeChoice { SYSTEM, LIGHT, DARK }

/** The look and the language of the app. They say nothing about the user, so deleting the data keeps them. */
class AppSettings(context: Context) {
    private val preferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var theme: ThemeChoice
        get() = preferences.getString(KEY_THEME, null).let { name -> ThemeChoice.entries.firstOrNull { it.name == name } }
            ?: ThemeChoice.SYSTEM
        set(value) = preferences.edit().putString(KEY_THEME, value.name).apply()

    /** Its tag, such as `ca`. Null to follow the phone. */
    var language: String?
        get() = preferences.getString(KEY_LANGUAGE, null)
        set(value) = preferences.edit().putString(KEY_LANGUAGE, value).apply()

    /** How many cards of species there are in a row. */
    var columns: Int
        get() = preferences.getInt(KEY_ANIMAL_COLUMNS, 3)
        set(value) = preferences.edit().putInt(KEY_ANIMAL_COLUMNS, value).apply()

    /** Whether the map of a species shows only what other people have seen in the past year. */
    var pastYear: Boolean
        get() = preferences.getBoolean(KEY_PAST_YEAR, false)
        set(value) = preferences.edit().putBoolean(KEY_PAST_YEAR, value).apply()

    /** Whether the home begins with the map of the regions, and not with an animal. */
    var homeMap: Boolean
        get() = preferences.getBoolean(KEY_HOME_MAP, true)
        set(value) = preferences.edit().putBoolean(KEY_HOME_MAP, value).apply()

    fun changes() = preferences.changes()

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_LANGUAGE = "language"
        const val KEY_ANIMAL_COLUMNS = "animal_columns"
        const val KEY_PAST_YEAR = "map_past_year"
        const val KEY_HOME_MAP = "home_map"
    }
}

/** With the theme and the language the user chose in Settings, instead of the ones of the phone. */
fun Context.withAppSettings(): Context {
    val settings = AppSettings(this)
    val chosen = Configuration()
    when (settings.theme) {
        ThemeChoice.SYSTEM -> Unit
        ThemeChoice.LIGHT -> chosen.uiMode = Configuration.UI_MODE_NIGHT_NO
        ThemeChoice.DARK -> chosen.uiMode = Configuration.UI_MODE_NIGHT_YES
    }
    settings.language?.let { chosen.setLocale(Locale.forLanguageTag(it)) }
    return createConfigurationContext(chosen)
}
