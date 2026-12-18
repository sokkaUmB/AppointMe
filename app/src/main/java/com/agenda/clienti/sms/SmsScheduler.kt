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
        val settings = SettingsPreferences(context)
        val globalFixedMode = settings.reminderMode.first()
        val globalFixedHour = settings.fixedHour.first()
        val globalFixedMinute = settings.fixedMinute.first()

        val baseTriggerTime = ReminderTimeLogic.resolveTriggerTime(
            appointment, globalFixedMode, globalFixedHour, globalFixedMinute
        )
        val now = System.currentTimeMillis()

        Log.d("SmsScheduler", "📅 scheduleReminder per ${appointment.clientName} (Template ID: ${appointment.templateId})")
        Log.d("SmsScheduler", "   baseTriggerTime: $baseTriggerTime")
        Log.d("SmsScheduler", "   now: $now")

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_APPOINTMENT_ID, appointment.id)
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            appointment.id.hashCode(),
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // ========== 1. PROGRAMMAZIONE SMS STANDARD ==========
        if (!appointment.reminderSent && baseTriggerTime > now) {
            // Calcola lo staggering: 60s per ogni appuntamento precedente nello stesso batch
            val allAppointments = repository.getAll().first()
            val staggerDelay = ReminderTimeLogic.computeStaggerDelayMillis(
                allAppointments, appointment.id, baseTriggerTime,
                globalFixedMode, globalFixedHour, globalFixedMinute
            )
            val finalTriggerTime = baseTriggerTime + staggerDelay

            Log.d("SmsScheduler", "   staggerDelay: $staggerDelay ms")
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

            val alarmClockInfo = AlarmManager.AlarmClockInfo(finalTriggerTime, showPendingIntent)
            try {
                alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
            } catch (e: SecurityException) {
                // Alcune ROM (es. MIUI 12) richiedono SCHEDULE_EXACT_ALARM anche per
                // setAlarmClock: fallback a allarme con finestra di 10 minuti
                Log.w("SmsScheduler", "setAlarmClock rifiutato, fallback a setWindow", e)
                alarmManager.setWindow(
                    AlarmManager.RTC_WAKEUP,
                    finalTriggerTime,
                    10 * 60_000L,
                    pendingIntent
                )
            }

            Log.d("SmsScheduler", "✅ SMS standard programmato per ${appointment.clientName} (stagger ${staggerDelay/1000}s)")
        } else {
            Log.d("SmsScheduler", "⏰ SMS standard non programmato (inviato=${appointment.reminderSent}, trigger=$baseTriggerTime <= now=$now)")
        }

        // ========== 2. PROGRAMMAZIONE PROMEMORIA ANTICIPATO (SE ABILITATO E NON ANCORA INVIATO) ==========
        if (appointment.earlyReminderEnabled && !appointment.earlyReminderSent) {
            val earlyTriggerTime = appointment.earlyReminderDate ?: appointment.computeDefaultEarlyReminderTime()
            if (earlyTriggerTime > now) {
                val earlyIntent = Intent(context, AlarmReceiver::class.java).apply {
                    putExtra(AlarmReceiver.EXTRA_APPOINTMENT_ID, appointment.id)
                    putExtra(AlarmReceiver.EXTRA_IS_EARLY_REMINDER, true)
                }
                val earlyPendingIntent = PendingIntent.getBroadcast(
                    context,
                    (appointment.id + "_early").hashCode(),
                    earlyIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                val earlyClockInfo = AlarmManager.AlarmClockInfo(earlyTriggerTime, showPendingIntent)
                try {
                    alarmManager.setAlarmClock(earlyClockInfo, earlyPendingIntent)
                    Log.d("SmsScheduler", "✅ SMS anticipato programmato per ${appointment.clientName} alle $earlyTriggerTime")
                } catch (e: SecurityException) {
                    Log.w("SmsScheduler", "setAlarmClock anticipato rifiutato, fallback a setWindow", e)
                    alarmManager.setWindow(
                        AlarmManager.RTC_WAKEUP,
                        earlyTriggerTime,
                        10 * 60_000L,
                        earlyPendingIntent
                    )
                }
            } else {
                Log.d("SmsScheduler", "⏰ Trigger time anticipato già passato ($earlyTriggerTime <= $now), skip")
            }
        }
    }

    fun cancelReminder(appointmentId: String) {
        // Cancella eventuali Work SMS già in coda per questo appuntamento
        WorkManager.getInstance(context).cancelAllWorkByTag("sms_work_$appointmentId")

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        // Cancella allarme standard
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_APPOINTMENT_ID, appointmentId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appointmentId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()

        // Cancella allarme anticipato
        val earlyIntent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_APPOINTMENT_ID, appointmentId)
            putExtra(AlarmReceiver.EXTRA_IS_EARLY_REMINDER, true)
        }
        val earlyPendingIntent = PendingIntent.getBroadcast(
            context,
            (appointmentId + "_early").hashCode(),
            earlyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(earlyPendingIntent)
        earlyPendingIntent.cancel()

        Log.d("SmsScheduler", "❌ Promemoria standard e anticipato cancellati per $appointmentId")
    }

    /**
     * Riprogramma gli allarmi SMS per tutti gli appuntamenti futuri
     * non ancora inviati. Ricalcola lo staggering completo.
     * Usato dopo la cancellazione o modifica di un appuntamento.
     */
    suspend fun rescheduleAllFuture() {
        val now = System.currentTimeMillis()
        val future = repository.getAll().first().filter {
            it.dataOra > now && (!it.reminderSent || (it.earlyReminderEnabled && !it.earlyReminderSent))
        }
        future.forEach { appointment ->
            try {
                cancelReminder(appointment.id)
                scheduleReminder(appointment)
            } catch (e: Exception) {
                Log.e("SmsScheduler", "Errore riprogrammazione SMS per ${appointment.clientName}", e)
            }
        }
        Log.d("SmsScheduler", "Riprogrammati SMS per ${future.size} appuntamenti futuri")
    }
}
