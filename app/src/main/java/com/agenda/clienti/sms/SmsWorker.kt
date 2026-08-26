package com.agenda.clienti.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import androidx.core.app.ActivityCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.AppointmentRepositoryImpl
import com.agenda.clienti.notifications.NotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    companion object {
        const val KEY_APPOINTMENT_ID = "appointment_id"
        const val KEY_TEMPLATE = "template"
        private const val MAX_ATTEMPTS = 3
    }

    override suspend fun doWork(): Result {
        return withContext(Dispatchers.IO) {
            val attempt = runAttemptCount
            android.util.Log.d("SmsWorker", "Tentativo $attempt per l'invio SMS")

            try {
                val appointmentId = inputData.getString(KEY_APPOINTMENT_ID)
                val notificationHelper = NotificationHelper(applicationContext)
                
                if (appointmentId == null) {
                    android.util.Log.e("SmsWorker", "ID appuntamento mancante")
                    return@withContext Result.failure()
                }

                val context = applicationContext
                val repository = AppointmentRepositoryImpl(
                    AppointmentDatabase.getInstance(context).appointmentDao()
                )
                
                val appointment = repository.getById(appointmentId)
                
                if (appointment == null) {
                    android.util.Log.e("SmsWorker", "Appuntamento non trovato: $appointmentId")
                    return@withContext Result.success()
                }

                if (!appointment.isValidPhone()) {
                    android.util.Log.w("SmsWorker", "Numero di telefono non valido per ${appointment.clientName}")
                    return@withContext Result.success()
                }

                if (ActivityCompat.checkSelfPermission(
                        context,
                        Manifest.permission.SEND_SMS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    android.util.Log.w("SmsWorker", "Permesso SEND_SMS non concesso")
                    notificationHelper.showNotification(
                        "⚠️ Permesso SMS negato",
                        "Abilita SEND_SMS per inviare promemoria"
                    )
                    return@withContext Result.success()
                }

                // Usa TemplateManager per ottenere il template salvato nell'appuntamento
                val templateManager = TemplateManager(context)
                val template = templateManager.getTemplateById(appointment.templateId)

                // Sostituisce le variabili {smsName}, {day}, ecc.
                val message = templateManager.substituteVariables(template, appointment)

                val smsManager = getSmsManager()
                val parts = smsManager.divideMessage(message)
                smsManager.sendMultipartTextMessage(
                    appointment.clientPhone,
                    null,
                    parts,
                    null,
                    null
                )

                repository.markReminderSentAt(appointment.id, System.currentTimeMillis())
                
                notificationHelper.showSmsSentNotification(appointment.clientSmsName)
                
                android.util.Log.i("SmsWorker", "SMS inviato con successo per ${appointment.clientName} usando template #${appointment.templateId}")
                Result.success()

            } catch (e: Exception) {
                android.util.Log.e("SmsWorker", "Errore durante l'invio SMS", e)
                // Se abbiamo superato il numero massimo di tentativi (3), fallisci definitivamente
                if (attempt >= MAX_ATTEMPTS - 1) {
                    android.util.Log.e("SmsWorker", "Numero massimo di tentativi raggiunto ($attempt). SMS non inviato.")
                    Result.failure()
                } else {
                    Result.retry()
                }
            }
        }
    }

    private fun getSmsManager(): SmsManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            applicationContext.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        } ?: throw IllegalStateException("SmsManager non disponibile sul dispositivo")
    }
}
