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
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.notifications.NotificationHelper

/**
 * Invia subito l'SMS di conferma con i link calendario e registra
 * l'invio nel database (confirmationSmsSent).
 */
class ConfirmationSmsSender(private val context: Context) {

    companion object {
        private const val TAG = "ConfirmSmsSender"
    }

    sealed class SendResult {
        object Success : SendResult()
        data class Error(val reason: String) : SendResult()
    }

    suspend fun send(appointment: Appointment, message: String): SendResult {
        if (ActivityCompat.checkSelfPermission(
                context, Manifest.permission.SEND_SMS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.w(TAG, "Permesso SEND_SMS non concesso")
            return SendResult.Error("Permesso SMS non concesso")
        }

        if (!appointment.isValidPhone()) {
            Log.w(TAG, "Numero di telefono non valido per ${appointment.clientName}")
            return SendResult.Error("Numero di telefono non valido")
        }

        try {
            val smsManager = getSmsManager()
            val parts = smsManager.divideMessage(message)
            smsManager.sendMultipartTextMessage(
                appointment.clientPhone,
                null,
                parts,
                null,
                null
            )
        } catch (e: Exception) {
            Log.e(TAG, "Errore invio SMS di conferma", e)
            return SendResult.Error("Invio fallito: ${e.message ?: "errore sconosciuto"}")
        }

        try {
            val repository = AppointmentRepositoryImpl(
                AppointmentDatabase.getInstance(context).appointmentDao()
            )
            repository.markConfirmationSent(appointment.id)
        } catch (e: Exception) {
            // L'SMS è partito: il flag non aggiornato è solo un problema cosmetico
            Log.e(TAG, "SMS inviato ma flag non aggiornato", e)
        }

        NotificationHelper(context).showSmsSentNotification(appointment.clientSmsName)
        Log.i(TAG, "SMS di conferma inviato a ${appointment.clientName}")
        return SendResult.Success
    }

    private fun getSmsManager(): SmsManager {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(SmsManager::class.java)
        } else {
            @Suppress("DEPRECATION")
            SmsManager.getDefault()
        } ?: throw IllegalStateException("SmsManager non disponibile sul dispositivo")
    }
}
