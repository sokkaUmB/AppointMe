package com.agenda.clienti.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import com.agenda.clienti.MainActivity
import com.agenda.clienti.R
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.first

class NotificationHelper(private val context: Context) {

    companion object {
        private const val CHANNEL_ID = "agenda_clienti_channel"
        private const val CHANNEL_NAME = "AppointMe"
        private const val CHANNEL_DESCRIPTION = "Notifiche per appuntamenti e promemoria"
        private const val NOTIFICATION_ID = 1001

        // Canale dedicato ai promemoria rivolti all'utente dell'app
        const val USER_REMINDER_CHANNEL_ID = "user_appointment_reminder"
        private const val USER_REMINDER_CHANNEL_NAME = "Promemoria appuntamenti"
        private const val USER_REMINDER_CHANNEL_DESCRIPTION =
            "Avvisi qualche minuto prima dei tuoi appuntamenti"

        // Valore sentinella per il suono silenzioso
        const val SOUND_SILENT = "silent"
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = CHANNEL_DESCRIPTION
                enableVibration(true)
                enableLights(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Crea (o ricrea) il canale dei promemoria utente con il suono correntemente
     * configurato nelle impostazioni. I canali su Android 8+ hanno suono immutabile:
     * cambiare suono richiede delete + recreate.
     */
    suspend fun ensureUserReminderChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val settings = SettingsPreferences(context)
        val soundSetting = settings.userNotifSoundUri.first()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channel = NotificationChannel(
            USER_REMINDER_CHANNEL_ID,
            USER_REMINDER_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = USER_REMINDER_CHANNEL_DESCRIPTION
            enableVibration(true)
            enableLights(true)

            when (soundSetting) {
                null -> setSound(
                    android.provider.Settings.System.DEFAULT_NOTIFICATION_URI,
                    notificationAudioAttributes()
                )
                SOUND_SILENT -> setSound(null, null)
                else -> setSound(Uri.parse(soundSetting), notificationAudioAttributes())
            }
        }

        // Ricrea il canale solo se il suono è cambiato, per non perdere
        // eventuali personalizzazioni dell'utente nelle impostazioni di sistema
        val existing = manager.getNotificationChannel(USER_REMINDER_CHANNEL_ID)
        if (existing == null) {
            manager.createNotificationChannel(channel)
        } else if (existing.sound != channel.sound) {
            manager.deleteNotificationChannel(USER_REMINDER_CHANNEL_ID)
            manager.createNotificationChannel(channel)
        }
    }

    private fun notificationAudioAttributes(): AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_NOTIFICATION)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    fun showNotification(title: String, message: String) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVibrate(longArrayOf(0, 500, 200, 500))
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(System.currentTimeMillis().toInt(), notification)
    }

    fun showSmsSentNotification(clientName: String) {
        showNotification(
            "📨 SMS Inviato",
            "Promemoria inviato a $clientName"
        )
    }

    fun showReminderNotification(appointmentTitle: String, clientName: String, time: String) {
        showNotification(
            "⏰ Promemoria Appuntamento",
            "Appuntamento \"$appointmentTitle\" con $clientName alle $time"
        )
    }

    /**
     * Notifica locale all'utente dell'app: appuntamento in arrivo tra poco.
     * Usa il canale dedicato con il suono scelto nelle impostazioni.
     */
    fun showUpcomingAppointmentNotification(
        appointmentId: String,
        appointmentTitle: String,
        clientName: String,
        formattedTime: String,
        whenText: String
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            (System.currentTimeMillis() and 0x7FFFFFFF).toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, USER_REMINDER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("⏰ Appuntamento $whenText")
            .setContentText("\"$appointmentTitle\" con $clientName alle $formattedTime")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("\"$appointmentTitle\" con $clientName alle $formattedTime"))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(("user_reminder_$appointmentId").hashCode(), notification)
    }
}
