package com.agenda.clienti.utils

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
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
        // Flag per il seed una-tantum dell'URL ICS di default
        private val CONFIRM_ICS_SEEDED = booleanPreferencesKey("confirm_ics_seeded")

        // SMS automatici allo spostamento di un appuntamento già promemoriaizzato
        private val AUTO_MOVE_SMS_ENABLED = booleanPreferencesKey("auto_move_sms_enabled")

        /**
         * URL di default dell'Apps Script che genera l'ICS al volo.
         * Vale solo se la chiave non è mai stata scritta (o in un seed una-tantum):
         * qualsiasi valore salvato dall'utente (anche "") ha priorità.
         */
        const val DEFAULT_CONFIRM_ICS_BASE_URL =
            "https://script.google.com/macros/s/AKfycbyomQcRnillqGQ6FyqTrZz0IepDzeUU476dB8TQDkEu28ypdA9Mr4RTb3T8qRj_xWFwCQ/exec"

        /**
         * Decisione pura per il seed una-tantum dell'URL ICS di default.
         * Restituisce true solo se il flag di seed non è ancora stato impostato
         * e il valore salvato è assente o vuoto.
         */
        fun shouldSeedDefaultConfirmIcsUrl(stored: String?, alreadySeeded: Boolean): Boolean =
            !alreadySeeded && stored.isNullOrBlank()

        // Servizio nel titolo dell'evento calendario ("Appuntamento <servizio> alle ore HH:mm")
        private val CONFIRM_EVENT_SERVICE = stringPreferencesKey("confirm_event_service")

        // Date specifiche impostate come giorni non lavorativi (formato ISO YYYY-MM-DD)
        private val NON_WORKING_DAYS = stringSetPreferencesKey("non_working_days")

        fun toIsoDate(year: Int, monthZeroBased: Int, day: Int): String =
            LocalDate.of(year, monthZeroBased + 1, day).toString()

        fun timestampToIsoDate(
            timestampMillis: Long,
            zoneId: ZoneId = ZoneId.systemDefault()
        ): String = Instant.ofEpochMilli(timestampMillis).atZone(zoneId).toLocalDate().toString()

        fun expandDateRange(start: LocalDate, end: LocalDate): Set<String> {
            if (end.isBefore(start)) return emptySet()
            val result = linkedSetOf<String>()
            var current = start
            while (!current.isAfter(end)) {
                result.add(current.toString())
                current = current.plusDays(1)
            }
            return result
        }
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
        preferences[CONFIRM_ICS_BASE_URL] ?: DEFAULT_CONFIRM_ICS_BASE_URL
    }

    val confirmEventService: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[CONFIRM_EVENT_SERVICE] ?: "mani"
    }

    /**
     * SMS automatici allo spostamento: quando un appuntamento che ha già ricevuto
     * il suo promemoria viene spostato, invia l'SMS di annullamento e ri-gestisce
     * il promemoria (immediato se oggi/domani). Default: abilitato.
     */
    val autoMoveSmsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[AUTO_MOVE_SMS_ENABLED] ?: true
    }

    val nonWorkingDays: Flow<Set<String>> = context.settingsDataStore.data.map { preferences ->
        preferences[NON_WORKING_DAYS] ?: emptySet()
    }

    // Funzioni per aggiornare le preferenze
    suspend fun setReminderMode(mode: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[REMINDER_MODE] = mode
        }
    }

    suspend fun setFixedTime(hour: Int, minute: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[FIXED_HOUR] = hour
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

    suspend fun setConfirmEventService(service: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[CONFIRM_EVENT_SERVICE] = service.trim()
        }
    }

    suspend fun setAutoMoveSmsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[AUTO_MOVE_SMS_ENABLED] = enabled
        }
    }

    suspend fun setNonWorkingDay(dateIso: String, isNonWorking: Boolean) {
        context.settingsDataStore.edit { preferences ->
            val current = preferences[NON_WORKING_DAYS]?.toMutableSet() ?: mutableSetOf()
            if (isNonWorking) {
                current.add(dateIso)
            } else {
                current.remove(dateIso)
            }
            preferences[NON_WORKING_DAYS] = current
        }
    }

    suspend fun addNonWorkingDays(datesIso: Collection<String>) {
        if (datesIso.isEmpty()) return
        context.settingsDataStore.edit { preferences ->
            val current = preferences[NON_WORKING_DAYS]?.toMutableSet() ?: mutableSetOf()
            current.addAll(datesIso)
            preferences[NON_WORKING_DAYS] = current
        }
    }

    suspend fun removeNonWorkingDays(datesIso: Collection<String>) {
        if (datesIso.isEmpty()) return
        context.settingsDataStore.edit { preferences ->
            val current = preferences[NON_WORKING_DAYS]?.toMutableSet() ?: mutableSetOf()
            current.removeAll(datesIso.toSet())
            preferences[NON_WORKING_DAYS] = current
        }
    }

    /**
     * Contatore fallimenti backup. Usato da BackupWorker nei percorsi di errore:
     * usa .first() (il flusso data di DataStore non completa mai, un collect
     * bloccherebbe il worker per sempre).
     */
    suspend fun getBackupFailureCount(): Int {
        return context.settingsDataStore.data
            .map { preferences -> preferences[BACKUP_FAILURE_COUNT] ?: 0 }
            .first()
    }

    /**
     * Seed una-tantum: al primo avvio dopo un install/aggiornamento scrive
     * DEFAULT_CONFIRM_ICS_BASE_URL se il valore salvato è assente o vuoto.
     * Imposta sempre il flag CONFIRM_ICS_SEEDED: un successivo svuotamento
     * dell'utente non verrà mai risovrascritto.
     */
    suspend fun seedDefaultConfirmIcsBaseUrlIfNeeded() {
        val (stored, seeded) = context.settingsDataStore.data.first().run {
            this[CONFIRM_ICS_BASE_URL] to (this[CONFIRM_ICS_SEEDED] ?: false)
        }
        if (!seeded) {
            context.settingsDataStore.edit { preferences ->
                if (shouldSeedDefaultConfirmIcsUrl(stored, seeded)) {
                    preferences[CONFIRM_ICS_BASE_URL] = DEFAULT_CONFIRM_ICS_BASE_URL
                }
                preferences[CONFIRM_ICS_SEEDED] = true
            }
        }
    }
}
