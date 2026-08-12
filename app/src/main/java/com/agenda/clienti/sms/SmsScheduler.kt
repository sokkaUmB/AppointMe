package com.agenda.clienti.sms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import com.agenda.clienti.MainActivity
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.model.AppointmentEntity
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.first

class SmsScheduler(private val context: Context) {

    companion object {
        const val WORK_TAG = "sms_reminder"
    }

    suspend fun scheduleReminder(appointment: Appointment) {
        val triggerTime = calculateTriggerTime(appointment)
        val now = System.currentTimeMillis()

        Log.d("SmsScheduler", "📅 scheduleReminder per ${appointment.clientName} (Template ID: ${appointment.templateId})")
        Log.d("SmsScheduler", "   triggerTime: $triggerTime")
        Log.d("SmsScheduler", "   now: $now")

        if (triggerTime <= now) {
            Log.d("SmsScheduler", "⏰ Trigger time già passato, non programmo SMS")
            return
        }

        val delayMillis = triggerTime - now
        Log.d("SmsScheduler", "   delayMillis: $delayMillis (${delayMillis / 60000} minuti)")

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_APPOINTMENT_ID, appointment.id)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appointment.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("OPEN_APPOINTMENT_ID", appointment.id)
        }
        val showPendingIntent = PendingIntent.getActivity(
            context,
            appointment.id.hashCode(),
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerTime, showPendingIntent)
        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent)

        Log.d("SmsScheduler", "✅ SMS programmato con AlarmManager per ${appointment.clientName}")
    }

    fun cancelReminder(appointmentId: String) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            putExtra(AlarmReceiver.EXTRA_APPOINTMENT_ID, appointmentId)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            appointmentId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
        Log.d("SmsScheduler", "❌ Promemoria cancellato per $appointmentId")
    }

    private suspend fun calculateTriggerTime(appointment: Appointment): Long {
        val settings = SettingsPreferences(context)
        val isFixedTimeMode = settings.reminderMode.first()
        return if (isFixedTimeMode) {
            val hour = settings.fixedHour.first()
            val minute = settings.fixedMinute.first()
            Log.d("SmsScheduler", "   Modalità: ORARIO FIRMO ($hour:$minute del giorno prima)")
            appointment.getFixedTimeReminderTime(hour, minute)
        } else {
            Log.d("SmsScheduler", "   Modalità: MINUTI PRIMA (${appointment.reminderMinutesBefore} min)")
            appointment.getReminderTime()
        }
    }

    suspend fun checkAndSendReminders() {
        try {
            Log.d("SmsScheduler", "🔍 checkAndSendReminders: controllo promemoria scaduti")
            
            val database = AppointmentDatabase.getInstance(context)
            val appointments = database.appointmentDao().getAll().first()
            
            val now = System.currentTimeMillis()
            var sentCount = 0
            
            for (appointmentEntity in appointments) {
                val appointment = appointmentEntity.toDomain()
                val reminderTime = calculateTriggerTime(appointment)
                if (!appointment.reminderSent && reminderTime <= now) {
                    Log.d("SmsScheduler", "📤 Invio promemoria per ${appointment.clientName}")
                    
                    val templateManager = TemplateManager(context)
                    val templateText = templateManager.getTemplateById(appointment.templateId)
                    
                    val smsText = templateText
                        .replace("{smsName}", appointment.clientSmsName)
                        .replace("{clientName}", appointment.clientName)
                        .replace("{title}", appointment.title)
                        .replace("{clientPhone}", appointment.clientPhone)
                        .replace("{date}", android.text.format.DateFormat.format("dd/MM/yyyy", appointment.dataOra).toString())
                        .replace("{time}", android.text.format.DateFormat.format("HH:mm", appointment.dataOra).toString())
                        .replace("{day}", java.text.SimpleDateFormat("EEEE", java.util.Locale.ITALIAN).format(java.util.Date(appointment.dataOra)))
                    
                    try {
                        val smsManager = android.telephony.SmsManager.getDefault()
                        val phoneNumber = appointment.clientPhone
                        smsManager.sendTextMessage(phoneNumber, null, smsText, null, null)
                        
                        val updatedAppointment = appointment.copy(reminderSent = true, lastModified = System.currentTimeMillis())
                        database.appointmentDao().update(AppointmentEntity.fromDomain(updatedAppointment))
                        sentCount++
                        
                        Log.d("SmsScheduler", "✅ SMS inviato a ${appointment.clientName} ($phoneNumber)")
                    } catch (e: Exception) {
                        Log.e("SmsScheduler", "❌ Errore invio SMS a ${appointment.clientName}", e)
                    }
                }
            }
            
            Log.d("SmsScheduler", "✅ checkAndSendReminders completato: $sentCount SMS inviati")
        } catch (e: Exception) {
            Log.e("SmsScheduler", "❌ Errore in checkAndSendReminders", e)
        }
    }
}
