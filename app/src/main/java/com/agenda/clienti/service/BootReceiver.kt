package com.agenda.clienti.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.AppointmentRepositoryImpl
import com.agenda.clienti.notifications.UserNotificationScheduler
import com.agenda.clienti.sms.SmsScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        Log.d(TAG, "📱 BootReceiver ricevuto: ${intent?.action}")

        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "🚀 Riavvio del sistema: riprogrammazione promemoria SMS")

            val pendingResult = goAsync()
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

            scope.launch {
                try {
                    val db = AppointmentDatabase.getInstance(context)
                    val repository = AppointmentRepositoryImpl(db.appointmentDao())
                    val smsScheduler = SmsScheduler(context)
                    val userNotificationScheduler = UserNotificationScheduler(context)
                    val now = System.currentTimeMillis()

                    val futureAppointments = repository.getAll().first()
                        .filter { !it.reminderSent && it.dataOra > now }

                    Log.d(TAG, "📋 Trovati ${futureAppointments.size} appuntamenti futuri da riprogrammare")

                    futureAppointments.forEach { appointment ->
                        try {
                            smsScheduler.scheduleReminder(appointment)
                        } catch (e: Exception) {
                            Log.e(TAG, "Errore programmazione reminder per ${appointment.clientName}", e)
                        }
                    }

                    // Notifiche utente: indipendenti dal flag reminderSent
                    userNotificationScheduler.rescheduleAllFuture()

                    Log.d(TAG, "✅ Riprogrammazione promemoria completata")
                } catch (e: Exception) {
                    Log.e(TAG, "Errore durante la riprogrammazione dei promemoria al boot", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
