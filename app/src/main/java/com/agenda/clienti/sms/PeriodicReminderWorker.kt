package com.agenda.clienti.sms

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

class PeriodicReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val WORK_NAME = "periodic_reminder_worker"
    }

    override suspend fun doWork(): Result {
        try {
            android.util.Log.d("PeriodicReminderWorker", "🔁 Esecuzione worker periodico per controllo promemoria")
            val smsScheduler = SmsScheduler(applicationContext)
            smsScheduler.checkAndSendReminders()
            android.util.Log.d("PeriodicReminderWorker", "✅ Worker periodico completato")
            return Result.success()
        } catch (e: Exception) {
            android.util.Log.e("PeriodicReminderWorker", "❌ Errore durante l'esecuzione del worker periodico", e)
            return Result.retry()
        }
    }
}