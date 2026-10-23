package com.agenda.clienti.domain.model

import java.util.Calendar
import com.agenda.clienti.utils.PhoneUtils
import java.util.UUID

data class Appointment(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val clientName: String,         // Nome visuale per la rubrica
    val clientSmsName: String,      // Nome da usare per l'SMS
    val clientPhone: String,
    val dataOra: Long,
    val note: String? = null,
    val reminderMinutesBefore: Int = 1440,
    val templateId: Int = 1,
    val lastModified: Long = System.currentTimeMillis(),
    val reminderSent: Boolean = false,
    val reminderModeOverride: String? = null,
    val customFixedHour: Int? = null,
    val customFixedMinute: Int? = null,
    val confirmationSmsSent: Boolean = false,
    val reminderSentAt: Long? = null,
    val earlyReminderEnabled: Boolean = false,
    val earlyReminderDate: Long? = null,
    val earlyReminderSent: Boolean = false,
    val earlyReminderSentAt: Long? = null
) {
    fun computeDefaultEarlyReminderTime(now: Long = System.currentTimeMillis()): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = dataOra }
        cal.add(Calendar.DAY_OF_YEAR, -5)
        cal.set(Calendar.HOUR_OF_DAY, 10)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)

        if (cal.timeInMillis <= now) {
            val todayTenAm = Calendar.getInstance().apply {
                timeInMillis = now
                set(Calendar.HOUR_OF_DAY, 10)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis

            return when {
                todayTenAm > now && todayTenAm < dataOra -> todayTenAm
                now + 15 * 60 * 1000L < dataOra -> now + 15 * 60 * 1000L
                now < dataOra -> (now + dataOra) / 2
                else -> cal.timeInMillis
            }
        }
        return cal.timeInMillis
    }
    fun isValid(): Boolean {
        return title.isNotBlank() &&
                clientName.isNotBlank() &&
                clientSmsName.isNotBlank() &&
                dataOra > 0 &&
                isValidPhone()
    }

    fun isValidPhone(): Boolean {
        return PhoneUtils.isValidPhone(clientPhone)
    }

    fun getFormattedDate(): String {
        return android.text.format.DateFormat.format("dd/MM/yyyy HH:mm", dataOra).toString()
    }

    fun getReminderTime(): Long {
        return dataOra - (reminderMinutesBefore * 60 * 1000L)
    }

    fun getFixedTimeReminderTime(fixedHour: Int, fixedMinute: Int): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = dataOra }
        cal.add(Calendar.DAY_OF_YEAR, -1)
        cal.set(Calendar.HOUR_OF_DAY, fixedHour)
        cal.set(Calendar.MINUTE, fixedMinute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun isReminderDue(): Boolean {
        return !reminderSent && getReminderTime() <= System.currentTimeMillis()
    }
}
