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

    fun changes() = preferences.changes()

    private companion object {
        const val KEY_THEME = "theme"
        const val KEY_LANGUAGE = "language"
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
