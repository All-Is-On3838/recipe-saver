package com.recipiesaver.data.preferences

import android.content.Context
import android.content.SharedPreferences

enum class ThemeMode(val value: String) {
    LIGHT("light"),
    DARK("dark"),
    SYSTEM("system");

    companion object {
        fun fromValue(value: String?) = entries.find { it.value == value } ?: SYSTEM
    }
}

class ThemePreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getThemeMode(): ThemeMode = ThemeMode.fromValue(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.value))

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.value).apply()
    }

    companion object {
        private const val PREFS_NAME = "recipe_saver_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}
