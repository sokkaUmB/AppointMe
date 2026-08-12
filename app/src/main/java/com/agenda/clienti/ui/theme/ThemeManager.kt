package com.agenda.clienti.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ThemeManager(private val context: Context? = null) {
    private val settingsPreferences = context?.let { SettingsPreferences(it) }

    var themeMode by mutableStateOf("auto")
        private set

    init {
        themeMode = "auto"
    }

    fun applyTheme(mode: String) {
        themeMode = mode
    }

    fun toggleTheme() {
        val new = when (themeMode) {
            "auto" -> "light"
            "light" -> "dark"
            else -> "auto"
        }
        themeMode = new
        settingsPreferences?.let { prefs ->
            CoroutineScope(Dispatchers.IO).launch {
                prefs.setThemeMode(new)
            }
        }
    }

    fun updateTheme(mode: String) {
        themeMode = mode
        settingsPreferences?.let { prefs ->
            CoroutineScope(Dispatchers.IO).launch {
                prefs.setThemeMode(mode)
            }
        }
    }
}

val LocalThemeManager = staticCompositionLocalOf { ThemeManager() }
