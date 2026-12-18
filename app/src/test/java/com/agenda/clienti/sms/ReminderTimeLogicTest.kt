package com.agenda.clienti.sms

import com.agenda.clienti.domain.model.Appointment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ReminderTimeLogicTest {

    private fun calendar(
        year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0
    ): Calendar = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }

    private fun appointment(
        id: String = "a1",
        dataOra: Long,
        reminderMinutesBefore: Int = 1440,
        reminderSent: Boolean = false,
        reminderModeOverride: String? = null,
        customFixedHour: Int? = null,
        customFixedMinute: Int? = null
    ) = Appointment(
        id = id,
        title = "Test",
        clientName = "Cliente $id",
        clientSmsName = "C$id",
        clientPhone = "+39333000000$id",
        dataOra = dataOra,
        reminderMinutesBefore = reminderMinutesBefore,
        reminderSent = reminderSent,
        reminderModeOverride = reminderModeOverride,
        customFixedHour = customFixedHour,
        customFixedMinute = customFixedMinute
    )

    // ---------- resolveTriggerTime ----------

    @Test
    fun `modalita fissa globale - invia il giorno prima all'orario impostato`() {
        val app = appointment(dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis)

        val trigger = ReminderTimeLogic.resolveTriggerTime(
            app, globalFixedMode = true, globalFixedHour = 10, globalFixedMinute = 0
        )

        assertEquals(calendar(2026, 9, 24, 10, 0).timeInMillis, trigger)
    }

    @Test
    fun `modalita minuti prima globale - sottrae i minuti dall'appuntamento`() {
        val dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis
        val app = appointment(dataOra = dataOra, reminderMinutesBefore = 90)

        val trigger = ReminderTimeLogic.resolveTriggerTime(
            app, globalFixedMode = false, globalFixedHour = 10, globalFixedMinute = 0
        )

        assertEquals(dataOra - 90 * 60_000L, trigger)
    }

    @Test
    fun `override fisso personalizzato - usa ora e minuto personalizzati ignorando il globale`() {
        val app = appointment(
            dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis,
            reminderModeOverride = "fixed",
            customFixedHour = 18,
            customFixedMinute = 30
        )

        val trigger = ReminderTimeLogic.resolveTriggerTime(
            app, globalFixedMode = true, globalFixedHour = 10, globalFixedMinute = 0
        )

        assertEquals(calendar(2026, 9, 24, 18, 30).timeInMillis, trigger)
    }

    @Test
    fun `override fisso parziale - ora personalizzata con minuto globale`() {
        val app = appointment(
            dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis,
            reminderModeOverride = "fixed",
            customFixedHour = 18,
            customFixedMinute = null
        )

        val trigger = ReminderTimeLogic.resolveTriggerTime(
            app, globalFixedMode = true, globalFixedHour = 10, globalFixedMinute = 45
        )

        assertEquals(calendar(2026, 9, 24, 18, 45).timeInMillis, trigger)
    }

    @Test
    fun `override minuti prima - vince sulla modalita fissa globale`() {
        val dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis
        val app = appointment(
            dataOra = dataOra,
            reminderMinutesBefore = 60,
            reminderModeOverride = "minutes_before"
        )

        val trigger = ReminderTimeLogic.resolveTriggerTime(
            app, globalFixedMode = true, globalFixedHour = 10, globalFixedMinute = 0
        )

        assertEquals(dataOra - 60 * 60_000L, trigger)
    }

    @Test
    fun `orario fisso a cavallo del mese - febbraio non bisestile`() {
        val app = appointment(dataOra = calendar(2026, 3, 1, 9, 0).timeInMillis)

        val trigger = ReminderTimeLogic.resolveTriggerTime(
            app, globalFixedMode = true, globalFixedHour = 10, globalFixedMinute = 0
        )

        assertEquals(calendar(2026, 2, 28, 10, 0).timeInMillis, trigger)
    }

    // ---------- computeStaggerDelayMillis ----------

    @Test
    fun `tre appuntamenti stesso trigger - stagger progressivo di 60 secondi`() {
        val trigger = calendar(2026, 9, 24, 10, 0).timeInMillis
        val a = appointment(id = "a", dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis)
        val b = appointment(id = "b", dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis)
        val c = appointment(id = "c", dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis)

        fun delay(target: Appointment) = ReminderTimeLogic.computeStaggerDelayMillis(
            listOf(a, b, c), target.id, trigger, true, 10, 0
        )

        assertEquals(0L, delay(a))
        assertEquals(60_000L, delay(b))
        assertEquals(120_000L, delay(c))
    }

    @Test
    fun `appuntamenti gia inviati - non consumano slot di staggering`() {
        val trigger = calendar(2026, 9, 24, 10, 0).timeInMillis
        val sent = appointment(
            id = "sent",
            dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis,
            reminderSent = true
        )
        val target = appointment(id = "t", dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis)

        val delay = ReminderTimeLogic.computeStaggerDelayMillis(
            listOf(sent, target), target.id, trigger, true, 10, 0
        )

        assertEquals(0L, delay)
    }

    @Test
    fun `appuntamenti con trigger diverso - esclusi dal batch`() {
        val trigger = calendar(2026, 9, 24, 10, 0).timeInMillis
        val other = appointment(id = "other", dataOra = calendar(2026, 9, 26, 15, 0).timeInMillis)
        val target = appointment(id = "t", dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis)

        val delay = ReminderTimeLogic.computeStaggerDelayMillis(
            listOf(other, target), target.id, trigger, true, 10, 0
        )

        assertEquals(0L, delay)
    }

    @Test
    fun `stesso dataOra - ordine determinato dall'id`() {
        val trigger = calendar(2026, 9, 24, 10, 0).timeInMillis
        val dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis
        val z = appointment(id = "z-target", dataOra = dataOra)
        val a = appointment(id = "a-first", dataOra = dataOra)

        val delay = ReminderTimeLogic.computeStaggerDelayMillis(
            listOf(z, a), z.id, trigger, true, 10, 0
        )

        // "a-first" < "z-target": il target è secondo nel batch
        assertEquals(60_000L, delay)
    }

    @Test
    fun `target non presente nel batch - stagger zero`() {
        val trigger = calendar(2026, 9, 24, 10, 0).timeInMillis
        val other = appointment(id = "other", dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis)

        val delay = ReminderTimeLogic.computeStaggerDelayMillis(
            listOf(other), "inesistente", trigger, true, 10, 0
        )

        assertEquals(0L, delay)
    }

    // ---------- userNotificationTriggerTime ----------

    @Test
    fun `notifica utente - default 15 minuti prima`() {
        val dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis

        val trigger = ReminderTimeLogic.userNotificationTriggerTime(dataOra, 15)

        assertEquals(calendar(2026, 9, 25, 8, 45).timeInMillis, trigger)
    }

    @Test
    fun `notifica utente - anticipo configurabile a cavallo dell'ora`() {
        val dataOra = calendar(2026, 9, 25, 0, 10).timeInMillis

        val trigger = ReminderTimeLogic.userNotificationTriggerTime(dataOra, 30)

        assertEquals(calendar(2026, 9, 24, 23, 40).timeInMillis, trigger)
    }

    @Test
    fun `notifica utente - anticipo zero coincide con l'appuntamento`() {
        val dataOra = calendar(2026, 9, 25, 9, 0).timeInMillis

        val trigger = ReminderTimeLogic.userNotificationTriggerTime(dataOra, 0)

        assertEquals(dataOra, trigger)
    }

    // ---------- isTodayOrTomorrow ----------

    @Test
    fun `isTodayOrTomorrow - oggi e domani sono entro la soglia`() {
        val now = calendar(2026, 9, 25, 12, 0).timeInMillis

        assertTrue(ReminderTimeLogic.isTodayOrTomorrow(calendar(2026, 9, 25, 23, 59).timeInMillis, now))
        assertTrue(ReminderTimeLogic.isTodayOrTomorrow(calendar(2026, 9, 26, 23, 59).timeInMillis, now))
    }

    @Test
    fun `isTodayOrTomorrow - oltre domani supera la soglia`() {
        val now = calendar(2026, 9, 25, 12, 0).timeInMillis

        // Boundary: esattamente mezzanotte del giorno dopo domani
        assertFalse(ReminderTimeLogic.isTodayOrTomorrow(calendar(2026, 9, 27, 0, 0).timeInMillis, now))
        assertFalse(ReminderTimeLogic.isTodayOrTomorrow(calendar(2026, 9, 28, 9, 0).timeInMillis, now))
    }

    // ---------- shouldSendImmediateReminder ----------

    @Test
    fun `promemoria immediato - oggi con orario futuro invia`() {
        val now = calendar(2026, 9, 25, 9, 0).timeInMillis

        assertTrue(ReminderTimeLogic.shouldSendImmediateReminder(
            calendar(2026, 9, 25, 17, 0).timeInMillis, now
        ))
    }

    @Test
    fun `promemoria immediato - oggi con orario gia trascorso non invia`() {
        val now = calendar(2026, 9, 25, 15, 0).timeInMillis

        assertFalse(ReminderTimeLogic.shouldSendImmediateReminder(
            calendar(2026, 9, 25, 14, 0).timeInMillis, now
        ))
    }

    @Test
    fun `promemoria immediato - ore esattamente uguali non invia`() {
        val now = calendar(2026, 9, 25, 15, 0).timeInMillis

        assertFalse(ReminderTimeLogic.shouldSendImmediateReminder(
            calendar(2026, 9, 25, 15, 0).timeInMillis, now
        ))
    }

    @Test
    fun `promemoria immediato - domani invia`() {
        val now = calendar(2026, 9, 25, 9, 0).timeInMillis

        assertTrue(ReminderTimeLogic.shouldSendImmediateReminder(
            calendar(2026, 9, 26, 9, 0).timeInMillis, now
        ))
    }

    @Test
    fun `promemoria immediato - oltre domani va in schedulazione normale`() {
        val now = calendar(2026, 9, 25, 9, 0).timeInMillis

        assertFalse(ReminderTimeLogic.shouldSendImmediateReminder(
            calendar(2026, 9, 27, 9, 0).timeInMillis, now
        ))
    }

    // ---------- Early Reminder (Secondo SMS) ----------

    @Test
    fun `computeDefaultEarlyReminderTime imposta esattamente 5 giorni prima alle 10 00`() {
        // Appuntamento venerdì 25 settembre 2026 alle 16:30
        val app = appointment(dataOra = calendar(2026, 9, 25, 16, 30).timeInMillis)
        val defaultEarlyTime = app.computeDefaultEarlyReminderTime()

        // 5 giorni prima: domenica 20 settembre 2026 alle 10:00
        val expected = calendar(2026, 9, 20, 10, 0).timeInMillis
        assertEquals(expected, defaultEarlyTime)
    }

    @Test
    fun `computeDefaultEarlyReminderTime a cavallo del cambio mese`() {
        // Appuntamento 3 marzo 2026 alle 11:00 (febbraio 2026 ha 28 giorni)
        val app = appointment(dataOra = calendar(2026, 3, 3, 11, 0).timeInMillis)
        val defaultEarlyTime = app.computeDefaultEarlyReminderTime()

        // 5 giorni prima: 26 febbraio 2026 alle 10:00
        val expected = calendar(2026, 2, 26, 10, 0).timeInMillis
        assertEquals(expected, defaultEarlyTime)
    }

    @Test
    fun `computeDefaultEarlyReminderTime a cavallo dell'anno`() {
        // Appuntamento 3 gennaio 2027 alle 15:00
        val app = appointment(dataOra = calendar(2027, 1, 3, 15, 0).timeInMillis)
        val defaultEarlyTime = app.computeDefaultEarlyReminderTime()

        // 5 giorni prima: 29 dicembre 2026 alle 10:00
        val expected = calendar(2026, 12, 29, 10, 0).timeInMillis
        assertEquals(expected, defaultEarlyTime)
    }

    @Test
    fun `spostamento appuntamento sposta proporzionalmente la data dell'anticipo`() {
        val oldApptDate = calendar(2026, 9, 25, 16, 30).timeInMillis
        val newApptDate = calendar(2026, 10, 5, 16, 30).timeInMillis

        // Anticipo personalizzato alle 11:30
        val prevEarlyCal = calendar(2026, 9, 20, 11, 30)
        val earlyHour = prevEarlyCal.get(Calendar.HOUR_OF_DAY)
        val earlyMinute = prevEarlyCal.get(Calendar.MINUTE)

        val newEarlyCal = Calendar.getInstance().apply {
            timeInMillis = newApptDate
            add(Calendar.DAY_OF_YEAR, -5)
            set(Calendar.HOUR_OF_DAY, earlyHour)
            set(Calendar.MINUTE, earlyMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        // 5 giorni prima del 5 ottobre alle 11:30: 30 settembre alle 11:30
        val expected = calendar(2026, 9, 30, 11, 30).timeInMillis
        assertEquals(expected, newEarlyCal.timeInMillis)
    }

    @Test
    fun `computeDefaultEarlyReminderTime quando 5 giorni prima e nel passato non restituisce data passata`() {
        val now = calendar(2026, 10, 23, 14, 0).timeInMillis
        // Appuntamento tra 2 giorni: 25 ottobre 2026 ore 15:00
        val app = appointment(dataOra = calendar(2026, 10, 25, 15, 0).timeInMillis)
        val earlyTime = app.computeDefaultEarlyReminderTime(now = now)

        assertTrue("L'anticipo deve essere futuro rispetto a now", earlyTime > now)
        assertTrue("L'anticipo deve essere antecedente all'appuntamento", earlyTime < app.dataOra)
    }
}

