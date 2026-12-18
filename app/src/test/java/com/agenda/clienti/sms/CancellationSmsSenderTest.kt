package com.agenda.clienti.sms

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CancellationSmsSenderTest {

    private val now = 1_759_000_000_000L

    @Test
    fun `promemoria inviato e appuntamento futuro - invia`() {
        assertTrue(CancellationSmsSender.shouldSendCancellation(true, now + 60_000, now))
    }

    @Test
    fun `appuntamento trascorso con promemoria inviato - non invia`() {
        assertFalse(CancellationSmsSender.shouldSendCancellation(true, now - 60_000, now))
    }

    @Test
    fun `appuntamento esattamente adesso - non invia`() {
        assertFalse(CancellationSmsSender.shouldSendCancellation(true, now, now))
    }

    @Test
    fun `promemoria mai inviato - non invia anche se futuro`() {
        assertFalse(CancellationSmsSender.shouldSendCancellation(false, now + 60_000, now))
    }

    @Test
    fun `buildCancellationMessage formatta giorno della settimana data completa e ora`() {
        // Venerdì 23 ottobre 2026 alle ore 09:00
        val cal = java.util.Calendar.getInstance().apply {
            set(2026, java.util.Calendar.OCTOBER, 23, 9, 0, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val appointment = com.agenda.clienti.domain.model.Appointment(
            title = "Taglio",
            clientName = "Mario Rossi",
            clientSmsName = "Mario",
            clientPhone = "3331234567",
            dataOra = cal.timeInMillis
        )

        val sender = CancellationSmsSender(org.mockito.kotlin.mock())
        val message = sender.buildCancellationMessage(appointment, cal.timeInMillis)

        org.junit.Assert.assertEquals(
            "Ciao Mario, l'appuntamento di VENERDÌ 23 ottobre alle ore 09:00 è stato annullato. Grazie",
            message
        )
    }
}