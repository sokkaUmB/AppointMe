package com.agenda.clienti.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.*
import com.agenda.clienti.sms.PeriodicReminderWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class BootReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "BootReceiver"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        Log.d(TAG, "📱 BootReceiver ricevuto: ${intent?.action}")
        
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "🚀 Avvio automatico all'avvio del sistema - pianificazione worker periodici")
            
            val pendingResult = goAsync()
            
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val periodicWorkRequest = PeriodicWorkRequestBuilder<PeriodicReminderWorker>(
                        15, TimeUnit.MINUTES
                    ).build()
                    
                    WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                        PeriodicReminderWorker.WORK_NAME,
                        ExistingPeriodicWorkPolicy.KEEP,
                        periodicWorkRequest
                    )
                    
                    Log.d(TAG, "✅ Worker promemoria pianificato")
                } catch (e: Exception) {
                    Log.e(TAG, "❌ Errore in BootReceiver", e)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
