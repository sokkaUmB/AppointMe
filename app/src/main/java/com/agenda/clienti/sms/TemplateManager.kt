package com.agenda.clienti.sms

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.agenda.clienti.domain.model.Appointment
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.*

val Context.dataStore by preferencesDataStore(name = "settings")

class TemplateManager(private val context: Context) {
    companion object {
        private val TEMPLATE_1 = stringPreferencesKey("template_1")
        private val TEMPLATE_2 = stringPreferencesKey("template_2")
        private val TEMPLATE_3 = stringPreferencesKey("template_3")
        private val TEMPLATE_4 = stringPreferencesKey("template_4")
        private val ACTIVE_TEMPLATE = intPreferencesKey("active_template")
        private val TEMPLATES_VERSION = intPreferencesKey("templates_version")
        const val CURRENT_TEMPLATES_VERSION = 3

        // ✅ Template di default
        val DEFAULT_TEMPLATES = listOf(
            "Ciao {smsName}, ti ricordo l'appuntamento di domani, {day} {dayNumber} {month} alle ore {time}. 😊",
            "Ciao {smsName}, ti chiedo conferma per l'appuntamento di {day} {dayNumber} {month} alle ore {time}. Aspetto tue notizie. Gloria😊",
            "Ciao {smsName}, conferma appuntamento per {day} {dayNumber} alle {time}",
            "Ricordo: {smsName} - {day} {dayNumber} alle {time}"
        )

        fun substituteVariables(template: String, appointment: Appointment): String {
            // Formatta la data in "SABATO 01" (giorno della settimana in MAIUSCOLO + giorno del mese)
            val cal = Calendar.getInstance().apply { timeInMillis = appointment.dataOra }
            
            // Giorno della settimana in italiano MAIUSCOLO
            val dayName = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.MONDAY -> "LUNEDÌ"
                Calendar.TUESDAY -> "MARTEDÌ"
                Calendar.WEDNESDAY -> "MERCOLEDÌ"
                Calendar.THURSDAY -> "GIOVEDÌ"
                Calendar.FRIDAY -> "VENERDÌ"
                Calendar.SATURDAY -> "SABATO"
                Calendar.SUNDAY -> "DOMENICA"
                else -> ""
            }
            
            // Numero del giorno (es. 01, 02, ...)
            val dayNumber = String.format("%02d", cal.get(Calendar.DAY_OF_MONTH))
            
            // Nome per SMS (senza uppercase, mantenendo il testo originale)
            val smsName = if (appointment.clientSmsName.isNotBlank()) {
                appointment.clientSmsName
            } else {
                appointment.clientName
            }
            
            // Data e ora formattate
            val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.ITALIAN)
            val timeFormat = SimpleDateFormat("HH:mm", Locale.ITALIAN)
            val monthFormat = SimpleDateFormat("MMMM", Locale.ITALIAN)
            val formattedDate = dateFormat.format(Date(appointment.dataOra))
            val formattedTime = timeFormat.format(Date(appointment.dataOra))
            val formattedMonth = monthFormat.format(Date(appointment.dataOra))
            
            return template
                .replace("{title}", appointment.title)
                .replace("{clientName}", appointment.clientName)
                .replace("{smsName}", smsName)
                .replace("{day}", dayName)
                .replace("{dayNumber}", dayNumber)
                .replace("{month}", formattedMonth)
                .replace("{date}", formattedDate)
                .replace("{time}", formattedTime)
                .replace("{clientPhone}", appointment.clientPhone)
        }
    }

    fun getTemplates(): Flow<Map<Int, String>> {
        return context.dataStore.data.map { preferences ->
            val version = preferences[TEMPLATES_VERSION] ?: 1
            val t1 = if (version < CURRENT_TEMPLATES_VERSION) DEFAULT_TEMPLATES[0] else (preferences[TEMPLATE_1] ?: DEFAULT_TEMPLATES[0])
            val t2 = if (version < CURRENT_TEMPLATES_VERSION) DEFAULT_TEMPLATES[1] else (preferences[TEMPLATE_2] ?: DEFAULT_TEMPLATES[1])
            mapOf(
                1 to t1,
                2 to t2,
                3 to (preferences[TEMPLATE_3] ?: DEFAULT_TEMPLATES[2]),
                4 to (preferences[TEMPLATE_4] ?: DEFAULT_TEMPLATES[3])
            )
        }
    }

    suspend fun checkAndUpgradeTemplates() {
        context.dataStore.edit { preferences ->
            val version = preferences[TEMPLATES_VERSION] ?: 1
            if (version < CURRENT_TEMPLATES_VERSION) {
                preferences[TEMPLATE_1] = DEFAULT_TEMPLATES[0]
                preferences[TEMPLATE_2] = DEFAULT_TEMPLATES[1]
                preferences[TEMPLATES_VERSION] = CURRENT_TEMPLATES_VERSION
            }
        }
    }

    suspend fun updateTemplate(index: Int, template: String) {
        val key = when (index) {
            1 -> TEMPLATE_1
            2 -> TEMPLATE_2
            3 -> TEMPLATE_3
            4 -> TEMPLATE_4
            else -> return
        }
        context.dataStore.edit { preferences ->
            preferences[key] = template
        }
    }

    suspend fun getActiveTemplate(): String {
        val activeIndex = context.dataStore.data.map { preferences ->
            preferences[ACTIVE_TEMPLATE] ?: 1
        }.first()
        return getTemplates().first()[activeIndex] ?: DEFAULT_TEMPLATES[0]
    }

    suspend fun getTemplateById(id: Int): String {
        return getTemplates().first()[id] ?: DEFAULT_TEMPLATES[0]
    }

    suspend fun setActiveTemplate(index: Int) {
        context.dataStore.edit { preferences ->
            preferences[ACTIVE_TEMPLATE] = index
        }
    }

    fun substituteVariables(template: String, appointment: Appointment): String {
        return Companion.substituteVariables(template, appointment)
    }
}
