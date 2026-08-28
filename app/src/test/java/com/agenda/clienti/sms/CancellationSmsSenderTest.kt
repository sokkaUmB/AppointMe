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
}