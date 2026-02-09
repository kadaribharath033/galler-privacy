package com.example.privacygallary.util

import android.content.Context
import android.content.SharedPreferences
import com.example.privacygallary.R

object ThemeHelper {

    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_THEME = "key_theme"

    enum class ThemeMode {
        SYSTEM,
        CYBERPUNK,
        MINIMALIST,
        DARK_OLED,
        NEUMORPHISM
    }

    fun saveTheme(context: Context, themeMode: ThemeMode) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME, themeMode.name).apply()
    }

    fun getTheme(context: Context): ThemeMode {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val themeName = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)
        return try {
            ThemeMode.valueOf(themeName ?: ThemeMode.SYSTEM.name)
        } catch (e: IllegalArgumentException) {
            ThemeMode.SYSTEM
        }
    }

    fun applyTheme(context: Context) {
        when (getTheme(context)) {
            ThemeMode.SYSTEM -> context.setTheme(R.style.Theme_PrivacyGallary)
            ThemeMode.CYBERPUNK -> context.setTheme(R.style.Theme_PrivacyGallery_Cyberpunk)
            ThemeMode.MINIMALIST -> context.setTheme(R.style.Theme_PrivacyGallery_Minimalist)
            ThemeMode.DARK_OLED -> context.setTheme(R.style.Theme_PrivacyGallery_DarkOLED)
            ThemeMode.NEUMORPHISM -> context.setTheme(R.style.Theme_PrivacyGallery_Neumorphism)
        }
    }
}
