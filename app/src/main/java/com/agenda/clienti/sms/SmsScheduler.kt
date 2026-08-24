package com.agenda.clienti.sms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.WorkManager
import com.agenda.clienti.MainActivity
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.AppointmentRepositoryImpl
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.domain.repository.AppointmentRepository
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.first

class SmsScheduler(private val context: Context) {

    companion object {
        const val WORK_TAG = "sms_reminder"
    }

    private val repository: AppointmentRepository = AppointmentRepositoryImpl(
        AppointmentDatabase.getInstance(context).appointmentDao()
    )

    suspend fun scheduleReminder(appointment: Appointment) {
        val baseTriggerTime = calculateTriggerTime(appointment)
        val now = System.currentTimeMillis()

        Log.d("SmsScheduler", "📅 scheduleReminder per ${appointment.clientName} (Template ID: ${appointment.templateId})")
        Log.d("SmsScheduler", "   baseTriggerTime: $baseTriggerTime")
        Log.d("SmsScheduler", "   now: $now")

        if (baseTriggerTime <= now) {
            Log.d("SmsScheduler", "⏰ Trigger time già passato, non programmo SMS")
            return
        }

        // Calcola lo staggering: 60s per ogni appuntamento precedente nello stesso batch
        val allAppointments = repository.getAll().first()
        val allWithSameTrigger = allAppointments.filter { other ->
            !other.reminderSent && calculateTriggerTime(other) == baseTriggerTime
        }.sortedWith(compareBy({ it.dataOra }, { it.id }))

        val index = allWithSameTrigger.indexOfFirst { it.id == appointment.id }
        val staggerDelay = if (index >= 0) index * 60_000L else 0L
        val finalTriggerTime = baseTriggerTime + staggerDelay

        Log.d("SmsScheduler", "   index: $index, staggerDelay: $staggerDelay ms")
        Log.d("SmsScheduler", "   finalTriggerTime: $finalTriggerTime (${(finalTriggerTime - now) / 60000} minuti)")

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_APPOINTMENT_ID, appointment.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appointment.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_APPOINTMENT_ID", appointment.id)
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            appointment.id.hashCode(),
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarmClockInfo = AlarmManager.AlarmClockInfo(finalTriggerTime, showPendingIntent)
        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)

        Log.d("SmsScheduler", "✅ SMS programmato con AlarmManager per ${appointment.clientName} (stagger ${staggerDelay/1000}s)")
    }

    fun cancelReminder(appointmentId: String) {
        // Cancella eventuali Work SMS già in coda per questo appuntamento
        WorkManager.getInstance(context).cancelAllWorkByTag("sms_work_$appointmentId")

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_APPOINTMENT_ID, appointmentId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appointmentId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        Log.d("SmsScheduler", "❌ Promemoria cancellato per $appointmentId")
    }

    private suspend fun calculateTriggerTime(appointment: Appointment): Long {
        val settings = SettingsPreferences(context)

        return when (appointment.reminderModeOverride) {
            "fixed" -> {
                val hour = appointment.customFixedHour ?: settings.fixedHour.first()
                val minute = appointment.customFixedMinute ?: settings.fixedMinute.first()
                Log.d("SmsScheduler", "   Modalità: ORARIO FISSO PERSONALIZZATO ($hour:$minute del giorno prima)")
                appointment.getFixedTimeReminderTime(hour, minute)
            }
            "minutes_before" -> {
                Log.d("SmsScheduler", "   Modalità: MINUTI PRIMA PERSONALIZZATI (${appointment.reminderMinutesBefore} min)")
                appointment.getReminderTime()
            }
            else -> {
                // Nessun override: usa le impostazioni globali dell'app
                val isFixedTimeMode = settings.reminderMode.first()
                if (isFixedTimeMode) {
                    val hour = settings.fixedHour.first()
                    val minute = settings.fixedMinute.first()
                    Log.d("SmsScheduler", "   Modalità: ORARIO FISSO GLOBALE ($hour:$minute del giorno prima)")
                    appointment.getFixedTimeReminderTime(hour, minute)
                } else {
                    Log.d("SmsScheduler", "   Modalità: MINUTI PRIMA GLOBALI (${appointment.reminderMinutesBefore} min)")
                    appointment.getReminderTime()
                }
            }
        }
    }
}
