package com.agenda.clienti.sms

import com.agenda.clienti.domain.model.Appointment
import java.util.Calendar

/**
 * Logica pura (nessuna dipendenza Android) per il calcolo del tempo di trigger
 * del promemoria SMS e dello staggering tra appuntamenti con lo stesso orario.
 */
object ReminderTimeLogic {

    const val STAGGER_STEP_MILLIS = 60_000L

    /**
     * Risolve l'orario di invio del promemoria per un appuntamento.
     *
     * @param globalFixedMode true se l'app è in modalità orario fisso globale
     * @param globalFixedHour ora fissa globale (usata se non c'è override completo)
     * @param globalFixedMinute minuto fisso globale
     */
    fun resolveTriggerTime(
        appointment: Appointment,
        globalFixedMode: Boolean,
        globalFixedHour: Int,
        globalFixedMinute: Int
    ): Long {
        return when (appointment.reminderModeOverride) {
            "fixed" -> {
                val hour = appointment.customFixedHour ?: globalFixedHour
                val minute = appointment.customFixedMinute ?: globalFixedMinute
                appointment.getFixedTimeReminderTime(hour, minute)
            }
            "minutes_before" -> appointment.getReminderTime()
            else -> {
                if (globalFixedMode) {
                    appointment.getFixedTimeReminderTime(globalFixedHour, globalFixedMinute)
                } else {
                    appointment.getReminderTime()
                }
            }
        }
    }

    /**
     * Calcola il ritardo di staggering (in ms) per l'appuntamento [targetId]:
     * 60s per ogni appuntamento precedente nello stesso batch, dove il batch è
     * l'insieme degli appuntamenti non ancora inviati con lo stesso trigger time,
     * ordinati per dataOra e poi per id.
     *
     * @param baseTriggerTime trigger time di riferimento (già risolto per targetId)
     */
    fun computeStaggerDelayMillis(
        allAppointments: List<Appointment>,
        targetId: String,
        baseTriggerTime: Long,
        globalFixedMode: Boolean,
        globalFixedHour: Int,
        globalFixedMinute: Int
    ): Long {
        val batch = allAppointments
            .filter { other ->
                !other.reminderSent && resolveTriggerTime(
                    other, globalFixedMode, globalFixedHour, globalFixedMinute
                ) == baseTriggerTime
            }
            .sortedWith(compareBy({ it.dataOra }, { it.id }))

        val index = batch.indexOfFirst { it.id == targetId }
        return if (index >= 0) index * STAGGER_STEP_MILLIS else 0L
    }

    /**
     * Orario di trigger della notifica all'utente: [minutesBefore] minuti prima
     * dell'appuntamento. Indipendente dalla logica SMS (modalità fissa/override).
     */
    fun userNotificationTriggerTime(appointmentDataOra: Long, minutesBefore: Int): Long {
        return appointmentDataOra - minutesBefore * 60_000L
    }

    /**
     * True se [dataOra] cade oggi o domani rispetto a [now]
     * (boundary: mezzanotte del giorno dopo domani).
     */
    fun isTodayOrTomorrow(dataOra: Long, now: Long): Boolean {
        val tomorrowEnd = Calendar.getInstance().apply {
            timeInMillis = now
            add(Calendar.DAY_OF_YEAR, 2)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return dataOra < tomorrowEnd.timeInMillis
    }

    /**
     * Il promemoria immediato va inviato solo per appuntamenti di oggi o domani
     * il cui orario non è ancora trascorso rispetto a [now].
     */
    fun shouldSendImmediateReminder(dataOra: Long, now: Long): Boolean =
        isTodayOrTomorrow(dataOra, now) && dataOra > now
}
