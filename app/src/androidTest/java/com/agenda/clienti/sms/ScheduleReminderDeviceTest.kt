package com.agenda.clienti.sms

import android.app.AlarmManager
import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.agenda.clienti.domain.model.Appointment
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Calendar

/**
 * Test di regressione su dispositivo reale: verifica che la programmazione
 * del promemoria via setAlarmClock funzioni senza permessi exact-alarm
 * (SCHEDULE_EXACT_ALARM / USE_EXACT_ALARM non dichiarati nel manifest).
 *
 * Non scrive nel database: scheduleReminder legge solo l'elenco appuntamenti
 * per lo staggering, poi registra e cancella l'allarme di sistema.
 */
@RunWith(AndroidJUnit4::class)
class ScheduleReminderDeviceTest {

    private val context: Context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun futureAppointment(id: String, daysAhead: Int): Appointment {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, daysAhead)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return Appointment(
            id = id,
            title = "Test regressione device",
            clientName = "DeviceTest",
            clientSmsName = "DT",
            clientPhone = "+393300000000",
            dataOra = cal.timeInMillis,
            reminderMinutesBefore = 60
        )
    }

    @Test
    fun scheduleReminder_registra_allarme_senza_permessi_exact() {
        val scheduler = SmsScheduler(context)
        val appointment = futureAppointment("device-test-reg", daysAhead = 30)
        val expectedTrigger = appointment.getReminderTime()

        // Se il sistema rifiutasse l'alarm, qui scatta SecurityException e il test fallisce
        runBlocking { scheduler.scheduleReminder(appointment) }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val next = alarmManager.nextAlarmClock

        assertNotNull("Nessun alarm clock presente nel sistema dopo scheduleReminder", next)
        // Il prossimo alarm clock di sistema deve essere il nostro o uno precedente
        // di un'altra app: in nessun caso oltre il nostro trigger atteso.
        assertTrue(
            "next alarm clock (${next?.triggerTime}) oltre il trigger atteso ($expectedTrigger): " +
                "l'allarme non è stato registrato",
            next!!.triggerTime <= expectedTrigger
        )

        scheduler.cancelReminder(appointment.id)
    }

    @Test
    fun cancelReminder_rimuove_allarme_registrato() {
        val scheduler = SmsScheduler(context)
        val appointment = futureAppointment("device-test-cancel", daysAhead = 40)
        val expectedTrigger = appointment.getReminderTime()

        runBlocking { scheduler.scheduleReminder(appointment) }
        scheduler.cancelReminder(appointment.id)

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val next = alarmManager.nextAlarmClock
        assertTrue(
            "L'allarme è ancora registrato dopo cancelReminder",
            next == null || next.triggerTime != expectedTrigger
        )
    }
}
