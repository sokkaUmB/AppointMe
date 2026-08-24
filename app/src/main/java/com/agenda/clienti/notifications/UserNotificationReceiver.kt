package com.agenda.clienti.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.AppointmentRepositoryImpl
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Riceve l'allarme a T-N minuti dall'appuntamento e posta la notifica
 * locale all'utente dell'app.
 */
class UserNotificationReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "UserNotifReceiver"
        const val EXTRA_APPOINTMENT_ID = "user_notif_appointment_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appointmentId = intent.getStringExtra(EXTRA_APPOINTMENT_ID)
        if (appointmentId == null) {
            Log.e(TAG, "Appointment ID mancante nell'intent")
            return
        }

        Log.d(TAG, "Allarma notifica ricevuto per $appointmentId")

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val repository = AppointmentRepositoryImpl(
                    AppointmentDatabase.getInstance(context).appointmentDao()
                )
                val appointment = repository.getById(appointmentId)

                if (appointment == null) {
                    Log.d(TAG, "Appuntamento $appointmentId non esiste più, skip notifica")
                    return@launch
                }

                val minutesLeft = (appointment.dataOra - System.currentTimeMillis()) / 60_000
                val whenText = if (minutesLeft > 0) "tra $minutesLeft min" else "ora"

                // Il canale deve esistere prima di postare: su Android 8+ una notifica
                // con canale inesistente viene scartata silenziosamente
                val helper = NotificationHelper(context)
                helper.ensureUserReminderChannel()
                helper.showUpcomingAppointmentNotification(
                    appointmentId = appointment.id,
                    appointmentTitle = appointment.title,
                    clientName = appointment.clientName,
                    formattedTime = appointment.getFormattedDate(),
                    whenText = whenText
                )
                Log.d(TAG, "🔔 Notifica mostrata per ${appointment.clientName} ($whenText)")
            } catch (e: Exception) {
                Log.e(TAG, "Errore invio notifica per $appointmentId", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
