package com.agenda.clienti.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.ActivityCompat
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.notifications.NotificationHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Invia subito l'SMS di cancellazione quando un appuntamento con promemoria
 * già inviato viene spostato. NON imposta flag nel database.
 */
class CancellationSmsSender(private val context: Context) {

    companion object {
        private const val TAG = "CancelSmsSender"

        /**
         * Decide se l'SMS di cancellazione va inviato: solo per appuntamenti
         * non ancora trascorsi e per cui il promemoria era stato inviato.
         */
        internal fun shouldSendCancellation(reminderSent: Boolean, appointmentTime: Long, now: Long): Boolean =
            reminderSent && appointmentTime > now
    }

    sealed class SendResult {
        object Success : SendResult()
        data class Error(val reason: String) : SendResult()
    }

    suspend fun send(appointment: Appointment, oldDataOra: Long, forceSend: Boolean = false): SendResult {
        if (!forceSend && !shouldSendCancellation(appointment.reminderSent, oldDataOra, System.currentTimeMillis())) {
            Log.i(TAG, "SMS cancellazione non inviato: appuntamento trascorso o promemoria mai inviato")
            return SendResult.Error("Appuntamento trascorso: SMS non inviato")
        }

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

        val message = buildCancellationMessage(appointment, oldDataOra)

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
            Log.e(TAG, "Errore invio SMS di cancellazione", e)
            return SendResult.Error("Invio fallito: ${e.message ?: "errore sconosciuto"}")
        }

        NotificationHelper(context).showSmsSentNotification(appointment.clientSmsName)
        Log.i(TAG, "SMS di cancellazione inviato a ${appointment.clientName}")
        return SendResult.Success
    }

    internal fun buildCancellationMessage(appointment: Appointment, oldDataOra: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = oldDataOra }

        val dayName = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> "LUNEDÌ"
            Calendar.TUESDAY -> "MARTEDÌ"
            Calendar.WEDNESDAY -> "MERCOLEDÌ"
            Calendar.THURSDAY -> "GIOVEDÌ"
            Calendar.FRIDAY -> "VENERDÌ"
            Calendar.SATURDAY -> "SABATO"
            Calendar.SUNDAY -> "DOMENICA"
            else -> ""
        }

        val dateDayMonthFormat = SimpleDateFormat("d MMMM", Locale.ITALIAN)
        val formattedDayMonth = dateDayMonthFormat.format(Date(oldDataOra))

        val timeFormat = SimpleDateFormat("HH:mm", Locale.ITALIAN)
        val formattedTime = timeFormat.format(Date(oldDataOra))

        val smsName = if (appointment.clientSmsName.isNotBlank()) {
            appointment.clientSmsName
        } else {
            appointment.clientName
        }

        return "Ciao $smsName, l'appuntamento di $dayName $formattedDayMonth alle ore $formattedTime è stato annullato. Grazie"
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
