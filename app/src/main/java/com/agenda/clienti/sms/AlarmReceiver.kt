package com.agenda.clienti.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.*
import java.util.concurrent.TimeUnit

class AlarmReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "AlarmReceiver"
        const val EXTRA_APPOINTMENT_ID = "appointment_id"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appointmentId = intent.getStringExtra(EXTRA_APPOINTMENT_ID)
        if (appointmentId == null) {
            android.util.Log.e(TAG, "Appointment ID mancante nell'intent")
            return
        }

        android.util.Log.d(TAG, "Alarm ricevuto per appointmentId: $appointmentId")

        // Costruisce il data per SmsWorker
        val inputData = Data.Builder()
            .putString(SmsWorker.KEY_APPOINTMENT_ID, appointmentId)
            .build()

        // Crea il WorkRequest con backoff esponenziale (30s, max 3 tentativi)
        val workRequest = OneTimeWorkRequestBuilder<SmsWorker>()
            .setInputData(inputData)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .addTag(SmsScheduler.WORK_TAG)
            .addTag("sms_work_$appointmentId")
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)

        android.util.Log.d(TAG, "Work pianificato per appointmentId: $appointmentId, workId: ${workRequest.id}")
    }
}