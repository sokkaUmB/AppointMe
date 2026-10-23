package com.agenda.clienti.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "AlarmReceiver"
        const val EXTRA_APPOINTMENT_ID = "appointment_id"
        const val EXTRA_IS_EARLY_REMINDER = "is_early_reminder"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appointmentId = intent.getStringExtra(EXTRA_APPOINTMENT_ID)
        if (appointmentId == null) {
            Log.e(TAG, "Appointment ID mancante nell'intent")
            return
        }
        val isEarlyReminder = intent.getBooleanExtra(EXTRA_IS_EARLY_REMINDER, false)

        Log.d(TAG, "⏰ Alarm svegliato per appointmentId: $appointmentId (earlyReminder: $isEarlyReminder)")

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val success = if (isEarlyReminder) {
                    DirectSmsSender.sendEarlyReminder(context, appointmentId)
                } else {
                    DirectSmsSender.sendReminder(context, appointmentId)
                }
                if (!success) {
                    Log.w(TAG, "Invio diretto non riuscito per $appointmentId (early=$isEarlyReminder)")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Eccezione durante l'invio diretto in AlarmReceiver", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}