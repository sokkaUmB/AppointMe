package com.agenda.clienti

import android.app.Application
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.agenda.clienti.sms.PeriodicReminderWorker
import java.util.concurrent.TimeUnit

class App : Application() {
    companion object {
        private const val TAG = "App"
    }

    override fun onCreate() {
        super.onCreate()
        try {
            Log.d(TAG, "🚀 Avvio applicazione - pianificazione worker periodico")

            val periodicWorkRequest = PeriodicWorkRequestBuilder<PeriodicReminderWorker>(
                15, TimeUnit.MINUTES
            ).build()

            WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                PeriodicReminderWorker.WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicWorkRequest
            )

            Log.d(TAG, "✅ Worker periodico pianificato")
        } catch (e: Exception) {
            Log.e(TAG, "❌ Errore durante l'inizializzazione dell'app", e)
        }
    }
}
