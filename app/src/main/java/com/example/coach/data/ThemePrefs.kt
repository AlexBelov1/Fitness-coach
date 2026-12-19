package com.example.coach.data

import android.content.Context

object ThemePrefs {
    private const val PREFS_NAME = "app_prefs"
    private const val KEY = "theme_mode"

    const val MODE_SYSTEM = "system"
    const val MODE_LIGHT = "light"
    const val MODE_DARK = "dark"

    fun getMode(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY, MODE_SYSTEM) ?: MODE_SYSTEM
    }

    fun setMode(context: Context, mode: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY, mode).apply()
    }
}
