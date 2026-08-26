package com.agenda.clienti.sms

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.SmsManager
import android.util.Log
import androidx.core.app.ActivityCompat
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.repository.AppointmentRepositoryImpl
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.notifications.NotificationHelper
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.resume

/**
 * Invia subito l'SMS di conferma con i link calendario e registra
 * l'invio nel database solo se la radio ha confermato l'invio (sentIntent).
 */
class ConfirmationSmsSender(private val context: Context) {

    companion object {
        private const val TAG = "ConfirmSmsSender"
        private const val SMS_ACTION = "com.agenda.clienti.SMS_SENT"
        private const val EXTRA_PART_INDEX = "partIndex"
        private const val SEND_TIMEOUT_MS = 15_000L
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

        val smsManager = try {
            getSmsManager()
        } catch (e: Exception) {
            return SendResult.Error("SmsManager non disponibile")
        }

        val parts = smsManager.divideMessage(message)
        val sendResult = awaitSmsDelivery(smsManager, parts, appointment)

        if (sendResult is SendResult.Success) {
            try {
                val repository = AppointmentRepositoryImpl(
                    AppointmentDatabase.getInstance(context).appointmentDao()
                )
                repository.markConfirmationSent(appointment.id)
            } catch (e: Exception) {
                Log.e(TAG, "SMS inviato ma flag non aggiornato", e)
            }
            NotificationHelper(context).showSmsSentNotification(appointment.clientSmsName)
            Log.i(TAG, "SMS di conferma inviato a ${appointment.clientName}")
        } else {
            Log.w(TAG, "Invio SMS non confermato per ${appointment.clientName}: $sendResult")
        }

        return sendResult
    }

    private suspend fun awaitSmsDelivery(
        smsManager: SmsManager,
        parts: ArrayList<String>,
        appointment: Appointment
    ): SendResult {
        val partCount = parts.size
        val succeeded = AtomicInteger(0)
        val baseRequestCode = (appointment.id.hashCode() and 0x7FFFFFFF)

        return withTimeoutOrNull(SEND_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val receiver = object : BroadcastReceiver() {
                    override fun onReceive(ctx: Context, intent: Intent) {
                        val partIndex = intent.getIntExtra(EXTRA_PART_INDEX, -1)
                        if (partIndex < 0 || partIndex >= partCount) return

                        if (resultCode == Activity.RESULT_OK) {
                            succeeded.incrementAndGet()
                        }

                        if (succeeded.get() == partCount && cont.isActive) {
                            try {
                                context.unregisterReceiver(this)
                            } catch (_: Exception) {}
                            cont.resume(SendResult.Success)
                        }
                    }
                }

                val filter = IntentFilter(SMS_ACTION)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
                } else {
                    context.registerReceiver(receiver, filter)
                }

                val sentIntents = parts.indices.map { i ->
                    val intent = Intent(SMS_ACTION).putExtra(EXTRA_PART_INDEX, i)
                    PendingIntent.getBroadcast(
                        context,
                        baseRequestCode + i,
                        intent,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                }

                try {
                    smsManager.sendMultipartTextMessage(
                        appointment.clientPhone,
                        null,
                        parts,
                        ArrayList(sentIntents),
                        null
                    )
                } catch (e: Exception) {
                    try {
                        context.unregisterReceiver(receiver)
                    } catch (_: Exception) {}
                    if (cont.isActive) {
                        cont.resume(SendResult.Error("Invio fallito: ${e.message ?: "errore sconosciuto"}"))
                    }
                }

                cont.invokeOnCancellation {
                    try {
                        context.unregisterReceiver(receiver)
                    } catch (_: Exception) {}
                }
            }
        } ?: SendResult.Error("Timeout: invio non confermato dalla radio")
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
