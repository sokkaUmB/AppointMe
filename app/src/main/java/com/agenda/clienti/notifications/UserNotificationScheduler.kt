package com.agenda.clienti.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.agenda.clienti.MainActivity
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.AppointmentRepositoryImpl
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.domain.repository.AppointmentRepository
import com.agenda.clienti.sms.ReminderTimeLogic
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.first

/**
 * Programma la notifica locale all'utente dell'app N minuti prima
 * dell'appuntamento, usando setAlarmClock (esente dai permessi
 * SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM, come gli SMS).
 */
class UserNotificationScheduler(private val context: Context) {

    companion object {
        private const val TAG = "UserNotifScheduler"

        // Offset per distinguere i requestCode dagli allarmi SMS
        private const val REQUEST_CODE_OFFSET = 1_000_000
        const val EXTRA_APPOINTMENT_ID = "user_notif_appointment_id"
    }

    private val repository: AppointmentRepository = AppointmentRepositoryImpl(
        AppointmentDatabase.getInstance(context).appointmentDao()
    )

    suspend fun scheduleFor(appointment: Appointment) {
        val settings = SettingsPreferences(context)
        val enabled = settings.userNotifEnabled.first()
        val minutesBefore = settings.userNotifMinutesBefore.first()
        scheduleFor(appointment, enabled, minutesBefore)
    }

    private suspend fun scheduleFor(appointment: Appointment, enabled: Boolean, minutesBefore: Int) {
        if (!enabled) {
            Log.d(TAG, "Notifiche utente disabilitate, skip per ${appointment.clientName}")
            return
        }

        val triggerTime = ReminderTimeLogic.userNotificationTriggerTime(
            appointment.dataOra, minutesBefore
        )
        val now = System.currentTimeMillis()

        if (triggerTime <= now) {
            Log.d(TAG, "Trigger già passato per ${appointment.clientName}, skip")
            return
        }

        val intent = Intent(context, UserNotificationReceiver::class.java).apply {
            putExtra(UserNotificationReceiver.EXTRA_APPOINTMENT_ID, appointment.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(appointment.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_APPOINTMENT_ID, appointment.id)
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            requestCodeFor(appointment.id),
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent)
        try {
            alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)
        } catch (e: SecurityException) {
            // Alcune ROM (es. MIUI 12) richiedono SCHEDULE_EXACT_ALARM anche per
            // setAlarmClock: fallback a allarme con finestra di 10 minuti
            Log.w(TAG, "setAlarmClock rifiutato, fallback a setWindow", e)
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                triggerTime,
                10 * 60_000L,
                pendingIntent
            )
        }

        Log.d(TAG, "🔔 Notifica programmata per ${appointment.clientName} " +
            "(${minutesBefore} min prima, trigger=$triggerTime)")
    }

    fun cancelFor(appointmentId: String) {
        val intent = Intent(context, UserNotificationReceiver::class.java).apply {
            putExtra(UserNotificationReceiver.EXTRA_APPOINTMENT_ID, appointmentId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCodeFor(appointmentId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        Log.d(TAG, "🔕 Notifica cancellata per $appointmentId")
    }

    /**
     * Riprogramma le notifiche per tutti gli appuntamenti futuri.
     * Usato al boot e quando la funzione viene riabilitata.
     */
    suspend fun rescheduleAllFuture() {
        val settings = SettingsPreferences(context)
        val enabled = settings.userNotifEnabled.first()
        val minutesBefore = settings.userNotifMinutesBefore.first()
        val now = System.currentTimeMillis()

        val future = repository.getAll().first().filter { it.dataOra > now }
        future.forEach { appointment ->
            try {
                scheduleFor(appointment, enabled, minutesBefore)
            } catch (e: Exception) {
                Log.e(TAG, "Errore riprogrammazione notifica per ${appointment.clientName}", e)
            }
        }
        Log.d(TAG, "Riprogrammate notifiche per ${future.size} appuntamenti futuri (enabled=$enabled)")
    }

    /** Cancella le notifiche di tutti gli appuntamenti futuri (toggle OFF). */
    suspend fun cancelAllFuture() {
        val now = System.currentTimeMillis()
        val future = repository.getAll().first().filter { it.dataOra > now }
        future.forEach { cancelFor(it.id) }
        Log.d(TAG, "Cancellate notifiche per ${future.size} appuntamenti futuri")
    }

    private fun requestCodeFor(appointmentId: String): Int =
        appointmentId.hashCode() + REQUEST_CODE_OFFSET
}
