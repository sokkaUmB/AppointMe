package com.agenda.clienti

import android.app.Application
import android.util.Log
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class App : Application() {
    companion object {
        private const val TAG = "App"
    }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        try {
            Log.d(TAG, "🚀 Avvio applicazione - pianificazione worker periodico")

            // Seed una-tantum: precompila l'URL ICS di default se mai valorizzato.
            appScope.launch {
                SettingsPreferences(applicationContext).seedDefaultConfirmIcsBaseUrlIfNeeded()
            }
        } catch (e: Exception) {
            Log.e(TAG, "❌ Errore durante l'inizializzazione dell'app", e)
        }
    }
}
