package com.agenda.clienti

import android.app.Application
import android.util.Log
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit

class App : Application() {
    companion object {
        private const val TAG = "App"
    }

    override fun onCreate() {
        super.onCreate()
        try {
            Log.d(TAG, "🚀 Avvio applicazione - pianificazione worker periodico")


        } catch (e: Exception) {
            Log.e(TAG, "❌ Errore durante l'inizializzazione dell'app", e)
        }
    }
}
