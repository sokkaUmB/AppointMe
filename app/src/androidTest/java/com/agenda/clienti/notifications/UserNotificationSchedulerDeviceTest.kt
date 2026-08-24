package com.agenda.clienti.notifications

import android.app.AlarmManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.sms.ReminderTimeLogic
import com.agenda.clienti.utils.SettingsPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

/**
 * Test di regressione su dispositivo reale: verifica che la programmazione
 * della notifica all'utente via setAlarmClock funzioni senza permessi
 * exact-alarm e che la cancellazione rimuova l'allarme.
 *
 * Imposta esplicitamente le impostazioni che usa (e le ripristina) per essere
 * indipendente dai valori reali configurati dall'utente sul dispositivo.
 * Non scrive nel database appuntamenti.
 */
@RunWith(AndroidJUnit4::class)
class UserNotificationSchedulerDeviceTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext
    private val settings = SettingsPreferences(context)

    private var originalEnabled = true
    private var originalMinutes = 15

    @Before
    fun saveAndForceSettings() {
        runBlocking {
            // NOTA: .first() e non i getter suspend di SettingsPreferences:
            // quei getter usano collect() sul flusso data di DataStore, che non termina
            originalEnabled = settings.userNotifEnabled.first()
            originalMinutes = settings.userNotifMinutesBefore.first()
            settings.setUserNotifEnabled(true)
            settings.setUserNotifMinutesBefore(15)
        }
    }

    @After
    fun restoreSettings() {
        runBlocking {
            settings.setUserNotifEnabled(originalEnabled)
            settings.setUserNotifMinutesBefore(originalMinutes)
        }
    }

    private fun futureAppointment(id: String, daysAhead: Int, minutesBefore: Int): Appointment {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysAhead)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return Appointment(
            id = id,
            title = "Test notifica device",
            clientName = "DeviceTest",
            clientSmsName = "DT",
            clientPhone = "+393300000000",
            dataOra = cal.timeInMillis
        )
    }

    @Test
    fun scheduleFor_registra_allarme_notifica_senza_permessi_exact() {
        val scheduler = UserNotificationScheduler(context)
        val appointment = futureAppointment("device-notif-reg", daysAhead = 30, minutesBefore = 15)
        val expectedTrigger = ReminderTimeLogic.userNotificationTriggerTime(
            appointment.dataOra, 15
        )

        // Se il sistema rifiutasse l'alarm, qui scatta SecurityException e il test fallisce
        runBlocking { scheduler.scheduleFor(appointment) }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val next = alarmManager.nextAlarmClock

        assertNotNull("Nessun alarm clock presente nel sistema dopo scheduleFor", next)
        assertTrue(
            "next alarm clock (${next?.triggerTime}) oltre il trigger atteso ($expectedTrigger): " +
                "l'allarme notifica non è stato registrato",
            next!!.triggerTime <= expectedTrigger
        )

        scheduler.cancelFor(appointment.id)
    }

    @Test
    fun cancelFor_rimuove_allarme_notifica() {
        val scheduler = UserNotificationScheduler(context)
        val appointment = futureAppointment("device-notif-cancel", daysAhead = 40, minutesBefore = 15)
        val expectedTrigger = ReminderTimeLogic.userNotificationTriggerTime(
            appointment.dataOra, 15
        )

        runBlocking { scheduler.scheduleFor(appointment) }
        scheduler.cancelFor(appointment.id)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val next = alarmManager.nextAlarmClock
        assertTrue(
            "L'allarme notifica è ancora registrato dopo cancelFor",
            next == null || next.triggerTime != expectedTrigger
        )
    }

    @Test
    fun canale_notifica_esiste_e_notifica_viene_postata() {
        val helper = NotificationHelper(context)
        runBlocking { helper.ensureUserReminderChannel() }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as android.app.NotificationManager
        assertNotNull(
            "Canale ${NotificationHelper.USER_REMINDER_CHANNEL_ID} non creato",
            notificationManager.getNotificationChannel(NotificationHelper.USER_REMINDER_CHANNEL_ID)
        )

        // Posta una notifica reale: non deve lanciare eccezioni
        helper.showUpcomingAppointmentNotification(
            appointmentId = "device-notif-post",
            appointmentTitle = "Test post notifica",
            clientName = "DeviceTest",
            formattedTime = "01/01/2030 09:00",
            whenText = "tra 15 min"
        )

        // Cleanup: rimuove la notifica di prova
        notificationManager.cancel("user_reminder_device-notif-post".hashCode())
    }
}
