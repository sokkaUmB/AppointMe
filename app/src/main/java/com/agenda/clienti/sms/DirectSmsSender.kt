package com.agenda.clienti.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.ActivityCompat
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.AppointmentRepositoryImpl
import com.agenda.clienti.notifications.NotificationHelper

object DirectSmsSender {

    private const val TAG = "DirectSmsSender"

    suspend fun sendReminder(context: Context, appointmentId: String, forceSend: Boolean = false): Boolean {
        val notificationHelper = NotificationHelper(context)
        val repository = AppointmentRepositoryImpl(
            AppointmentDatabase.getInstance(context).appointmentDao()
        )

        val appointment = repository.getById(appointmentId)
        if (appointment == null) {
            Log.e(TAG, "Appuntamento non trovato: $appointmentId")
            return false
        }

        if (appointment.reminderSent && !forceSend) {
            Log.d(TAG, "Promemoria già inviato per ${appointment.clientName}, skip")
            return true
        }

        if (!appointment.isValidPhone()) {
            Log.w(TAG, "Numero di telefono non valido per ${appointment.clientName}")
            return false
        }

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.SEND_SMS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Permesso SEND_SMS non concesso")
            notificationHelper.showNotification(
                "⚠️ Permesso SMS negato",
                "Abilita SEND_SMS per inviare promemoria"
            )
            return false
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        val wakeLock = powerManager?.newWakeLock(
            android.os.PowerManager.PARTIAL_WAKE_LOCK,
            "AppointMe:DirectSmsWakeLock"
        )
        wakeLock?.acquire(30_000L)

        return try {
            val templateManager = TemplateManager(context)
            val template = templateManager.getTemplateById(appointment.templateId)
            val message = templateManager.substituteVariables(template, appointment)

            val smsManager = getSmsManager(context)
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
            Log.i(TAG, "✅ SMS inviato con successo per ${appointment.clientName}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "❌ Errore durante l'invio SMS diretto per ${appointment.clientName}", e)
            false
        } finally {
            if (wakeLock != null && wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }

    suspend fun sendEarlyReminder(context: Context, appointmentId: String, forceSend: Boolean = false): Boolean {
        val notificationHelper = NotificationHelper(context)
        val repository = AppointmentRepositoryImpl(
            AppointmentDatabase.getInstance(context).appointmentDao()
        )

        val appointment = repository.getById(appointmentId)
        if (appointment == null) {
            Log.e(TAG, "Appuntamento non trovato: $appointmentId")
            return false
        }

        if (appointment.earlyReminderSent && !forceSend) {
            Log.d(TAG, "Promemoria anticipato già inviato per ${appointment.clientName}, skip")
            return true
        }

        if (!appointment.isValidPhone()) {
            Log.w(TAG, "Numero di telefono non valido per ${appointment.clientName}")
            return false
        }

        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.SEND_SMS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Permesso SEND_SMS non concesso")
            notificationHelper.showNotification(
                "⚠️ Permesso SMS negato",
                "Abilita SEND_SMS per inviare promemoria anticipato"
            )
            return false
        }

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? android.os.PowerManager
        val wakeLock = powerManager?.newWakeLock(
            android.os.PowerManager.PARTIAL_WAKE_LOCK,
            "AppointMe:DirectSmsEarlyWakeLock"
        )
        wakeLock?.acquire(30_000L)

        return try {
            val templateManager = TemplateManager(context)
            // Utilizza Template #2 per il promemoria anticipato
            val template = templateManager.getTemplateById(2)
            val message = templateManager.substituteVariables(template, appointment)

            val smsManager = getSmsManager(context)
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(
                appointment.clientPhone,
                null,
                parts,
                null,
                null
            )

            repository.markEarlyReminderSentAt(appointment.id, System.currentTimeMillis())
            notificationHelper.showNotification(
                "SMS anticipato inviato",
                "Promemoria anticipato inviato a ${appointment.clientSmsName}"
            )
            Log.i(TAG, "✅ SMS anticipato inviato con successo per ${appointment.clientName}")
            true
        } catch (e: Exception) {
            Log.e(TAG, "❌ Errore durante l'invio SMS anticipato per ${appointment.clientName}", e)
            false
        } finally {
            if (wakeLock != null && wakeLock.isHeld) {
                wakeLock.release()
            }
        }
    }

    private fun getSmsManager(context: Context): SmsManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        } ?: throw IllegalStateException("SmsManager non disponibile sul dispositivo")
    }
}
