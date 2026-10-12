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
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appointmentId = intent.getStringExtra(EXTRA_APPOINTMENT_ID)
        if (appointmentId == null) {
            Log.e(TAG, "Appointment ID mancante nell'intent")
            return
        }

        Log.d(TAG, "⏰ Alarm svegliato per appointmentId: $appointmentId")

        val pendingResult = goAsync()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        scope.launch {
            try {
                val success = DirectSmsSender.sendReminder(context, appointmentId)
                if (!success) {
                    Log.w(TAG, "Invio diretto non riuscito per $appointmentId")
                }
            } catch (e: Exception) {
                Log.e(TAG, "Eccezione durante l'invio diretto in AlarmReceiver", e)
            } finally {
                pendingResult.finish()
            }
        }
    }
}