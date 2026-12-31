package com.example.security

import android.content.Context
import com.example.ui.theme.ThemeMode

/**
 * Synchronous SharedPreferences persistence for the selected ThemeMode
 * so Light / Dark / Night applies on the very first frame (zero flash).
 */
class ThemePreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadThemeMode(): ThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.LIGHT.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.LIGHT
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    private companion object {
        const val PREFS_NAME = "reelcraft_admin_prefs"
        const val KEY_THEME_MODE = "theme_mode"
    }
}
