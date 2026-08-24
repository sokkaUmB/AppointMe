package com.agenda.clienti.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

class SettingsPreferences(private val context: Context) {

    companion object {
        // Chiavi per le preferenze
        private val REMINDER_MODE = booleanPreferencesKey("reminder_mode") // true = orario fisso, false = prima dell'appuntamento
        private val FIXED_HOUR = intPreferencesKey("fixed_hour") // ora in formato 0-23
        private val FIXED_MINUTE = intPreferencesKey("fixed_minute") // minuti in formato 0-59
        private val DARK_THEME = booleanPreferencesKey("dark_theme")
        private val THEME_MODE = stringPreferencesKey("theme_mode") // "auto", "light", "dark"
        private val BACKUP_ENABLED = booleanPreferencesKey("backup_enabled")
        private val BACKUP_FAILURE_COUNT = intPreferencesKey("backup_failure_count")
        private val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")

        // Notifica all'utente N minuti prima dell'appuntamento
        private val USER_NOTIF_ENABLED = booleanPreferencesKey("user_notif_enabled")
        private val USER_NOTIF_MINUTES_BEFORE = intPreferencesKey("user_notif_minutes_before")
        // null = suono notifiche di sistema, "silent" = muto, altrimenti URI del suono
        private val USER_NOTIF_SOUND_URI = stringPreferencesKey("user_notif_sound_uri")

        // SMS di conferma immediata con link calendario
        private val CONFIRM_SMS_ENABLED = booleanPreferencesKey("confirm_sms_enabled")
        private val CONFIRM_REMINDER_HOUR = intPreferencesKey("confirm_reminder_hour")
        private val CONFIRM_REMINDER_MINUTE = intPreferencesKey("confirm_reminder_minute")
        private val CONFIRM_ICS_BASE_URL = stringPreferencesKey("confirm_ics_base_url")
    }

    // Flow per osservare la modalità di invio
    val reminderMode: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[REMINDER_MODE] ?: true // Default: "Orario fisso"
    }

    // Flow per osservare l'ora fissa
    val fixedHour: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[FIXED_HOUR] ?: 10 // Default: 10:00
    }

    // Flow per osservare i minuti fissi
    val fixedMinute: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[FIXED_MINUTE] ?: 0 // Default: 00 minuti
    }

    val darkTheme: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        when (preferences[THEME_MODE]) {
            "dark" -> true
            "light" -> false
            else -> preferences[DARK_THEME] ?: false
        }
    }

    val themeMode: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[THEME_MODE] ?: "auto"
    }

    val backupEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[BACKUP_ENABLED] ?: false
    }

    val backupFailureCount: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[BACKUP_FAILURE_COUNT] ?: 0
    }

    val onboardingCompleted: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[ONBOARDING_COMPLETED] ?: false
    }

    val defaultReminderMinutes: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[DEFAULT_REMINDER_MINUTES] ?: 1440
    }

    val userNotifEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[USER_NOTIF_ENABLED] ?: true
    }

    val userNotifMinutesBefore: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[USER_NOTIF_MINUTES_BEFORE] ?: 15
    }

    val userNotifSoundUri: Flow<String?> = context.settingsDataStore.data.map { preferences ->
        preferences[USER_NOTIF_SOUND_URI]
    }

    val confirmSmsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[CONFIRM_SMS_ENABLED] ?: false
    }

    val confirmReminderHour: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[CONFIRM_REMINDER_HOUR] ?: 8
    }

    val confirmReminderMinute: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        preferences[CONFIRM_REMINDER_MINUTE] ?: 30
    }

    val confirmIcsBaseUrl: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[CONFIRM_ICS_BASE_URL] ?: ""
    }

    // Funzioni per aggiornare le preferenze
    suspend fun setReminderMode(mode: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[REMINDER_MODE] = mode
        }
    }

    suspend fun setFixedHour(hour: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[FIXED_HOUR] = hour
        }
    }

    suspend fun setFixedMinute(minute: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[FIXED_MINUTE] = minute
        }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[DARK_THEME] = enabled
        }
    }

    suspend fun setThemeMode(mode: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[THEME_MODE] = mode
        }
    }

    suspend fun setBackupEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[BACKUP_ENABLED] = enabled
        }
    }

    suspend fun setBackupFailureCount(count: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[BACKUP_FAILURE_COUNT] = count
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun getOnboardingCompleted(): Boolean {
        return context.settingsDataStore.data.map { preferences ->
            preferences[ONBOARDING_COMPLETED] ?: false
        }.let { flow ->
            var value = false
            flow.collect { value = it }
            value
        }
    }

    suspend fun getDefaultReminderMinutes(): Int {
        return context.settingsDataStore.data.map { preferences ->
            preferences[DEFAULT_REMINDER_MINUTES] ?: 1440
        }.let { flow ->
            var value = 1440
            flow.collect { value = it }
            value
        }
    }

    suspend fun setDefaultReminderMinutes(minutes: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[DEFAULT_REMINDER_MINUTES] = minutes
        }
    }

    suspend fun setUserNotifEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[USER_NOTIF_ENABLED] = enabled
        }
    }

    suspend fun setUserNotifMinutesBefore(minutes: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[USER_NOTIF_MINUTES_BEFORE] = minutes
        }
    }

    suspend fun setUserNotifSoundUri(soundUri: String?) {
        context.settingsDataStore.edit { preferences ->
            if (soundUri == null) {
                preferences.remove(USER_NOTIF_SOUND_URI)
            } else {
                preferences[USER_NOTIF_SOUND_URI] = soundUri
            }
        }
    }

    suspend fun getUserNotifEnabled(): Boolean {
        return context.settingsDataStore.data.map { preferences ->
            preferences[USER_NOTIF_ENABLED] ?: true
        }.let { flow ->
            var value = true
            flow.collect { value = it }
            value
        }
    }

    suspend fun getUserNotifMinutesBefore(): Int {
        return context.settingsDataStore.data.map { preferences ->
            preferences[USER_NOTIF_MINUTES_BEFORE] ?: 15
        }.let { flow ->
            var value = 15
            flow.collect { value = it }
            value
        }
    }

    suspend fun getUserNotifSoundUri(): String? {
        return context.settingsDataStore.data.map { preferences ->
            preferences[USER_NOTIF_SOUND_URI]
        }.let { flow ->
            var value: String? = null
            flow.collect { value = it }
            value
        }
    }

    suspend fun setConfirmSmsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[CONFIRM_SMS_ENABLED] = enabled
        }
    }

    suspend fun setConfirmReminderTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[CONFIRM_REMINDER_HOUR] = hour
            preferences[CONFIRM_REMINDER_MINUTE] = minute
        }
    }

    suspend fun setConfirmIcsBaseUrl(url: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[CONFIRM_ICS_BASE_URL] = url.trim()
        }
    }

    suspend fun getConfirmSmsEnabled(): Boolean {
        return context.settingsDataStore.data.map { preferences ->
            preferences[CONFIRM_SMS_ENABLED] ?: false
        }.let { flow ->
            var value = false
            flow.collect { value = it }
            value
        }
    }

    suspend fun getConfirmIcsBaseUrl(): String {
        return context.settingsDataStore.data.map { preferences ->
            preferences[CONFIRM_ICS_BASE_URL] ?: ""
        }.let { flow ->
            var value = ""
            flow.collect { value = it }
            value
        }
    }

    // Funzione per ottenere i valori correnti (senza Flow)
    suspend fun getReminderMode(): Boolean {
        return context.settingsDataStore.data.map { preferences ->
            preferences[REMINDER_MODE] ?: true
        }.let { flow ->
            var value = true
            flow.collect { value = it }
            value
        }
    }

    suspend fun getFixedHour(): Int {
        return context.settingsDataStore.data.map { preferences ->
            preferences[FIXED_HOUR] ?: 10
        }.let { flow ->
            var value = 10
            flow.collect { value = it }
            value
        }
    }

    suspend fun getFixedMinute(): Int {
        return context.settingsDataStore.data.map { preferences ->
            preferences[FIXED_MINUTE] ?: 0
        }.let { flow ->
            var value = 0
            flow.collect { value = it }
            value
        }
    }

    suspend fun getDarkTheme(): Boolean {
        return context.settingsDataStore.data.map { preferences ->
            when (preferences[THEME_MODE]) {
                "dark" -> true
                "light" -> false
                else -> preferences[DARK_THEME] ?: false
            }
        }.let { flow ->
            var value = false
            flow.collect { value = it }
            value
        }
    }

    suspend fun getThemeMode(): String {
        return context.settingsDataStore.data.map { preferences ->
            preferences[THEME_MODE] ?: "auto"
        }.let { flow ->
            var value = "auto"
            flow.collect { value = it }
            value
        }
    }

    suspend fun getBackupEnabled(): Boolean {
        return context.settingsDataStore.data.map { preferences ->
            preferences[BACKUP_ENABLED] ?: false
        }.let { flow ->
            var value = false
            flow.collect { value = it }
            value
        }
    }

    suspend fun getBackupFailureCount(): Int {
        return context.settingsDataStore.data.map { preferences ->
            preferences[BACKUP_FAILURE_COUNT] ?: 0
        }.let { flow ->
            var value = 0
            flow.collect { value = it }
            value
        }
    }
}
