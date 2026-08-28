package com.agenda.clienti.sms

import com.agenda.clienti.sms.MoveSmsLogic.MoveSmsAction.CancelAndRebook
import com.agenda.clienti.sms.MoveSmsLogic.MoveSmsAction.None
import com.agenda.clienti.sms.MoveSmsLogic.MoveSmsAction.RebookOnly
import com.agenda.clienti.sms.MoveSmsLogic.MoveSmsAction.ScheduleNormal
import org.junit.Assert.assertEquals
import org.junit.Test

class MoveSmsLogicTest {

    @Test
    fun `promemoria inviato e data cambiata con sms automatici attivi - annulla e riprogramma`() {
        assertEquals(
            CancelAndRebook,
            MoveSmsLogic.decide(reminderSent = true, dateChanged = true, autoMoveSmsEnabled = true)
        )
    }

    @Test
    fun `promemoria inviato e data cambiata con sms automatici disattivati - solo riprogrammazione`() {
        assertEquals(
            RebookOnly,
            MoveSmsLogic.decide(reminderSent = true, dateChanged = true, autoMoveSmsEnabled = false)
        )
    }

    @Test
    fun `promemoria mai inviato - programmazione normale`() {
        assertEquals(
            ScheduleNormal,
            MoveSmsLogic.decide(reminderSent = false, dateChanged = true, autoMoveSmsEnabled = true)
        )
    }

    @Test
    fun `promemoria mai inviato e data invariata - programmazione normale`() {
        assertEquals(
            ScheduleNormal,
            MoveSmsLogic.decide(reminderSent = false, dateChanged = false, autoMoveSmsEnabled = true)
        )
    }

    @Test
    fun `promemoria gia inviato e data invariata - nessuna azione`() {
        assertEquals(
            None,
            MoveSmsLogic.decide(reminderSent = true, dateChanged = false, autoMoveSmsEnabled = true)
        )
    }
}