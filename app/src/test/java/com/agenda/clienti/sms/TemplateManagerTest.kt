package com.agenda.clienti.sms

import com.agenda.clienti.domain.model.Appointment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class TemplateManagerTest {

    private fun calendar(
        year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0
    ): Calendar = Calendar.getInstance().apply {
        clear()
        set(year, month - 1, day, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }

    @Test
    fun `substituteVariables Template 1 formatta correttamente data ora mese e mantiene emoji`() {
        // Lunedì 26 Ottobre 2026 alle 09:00 (esempio utente)
        val dataOra = calendar(2026, 10, 26, 9, 0).timeInMillis
        val appointment = Appointment(
            id = "test-1",
            title = "Taglio",
            clientName = "Mario Rossi",
            clientSmsName = "Mario",
            clientPhone = "+393331234567",
            dataOra = dataOra
        )

        val template = TemplateManager.DEFAULT_TEMPLATES[0]
        val result = TemplateManager.substituteVariables(template, appointment)

        assertEquals(
            "Ciao Mario, ti ricordo l'appuntamento di domani, LUNEDÌ 26 ottobre alle ore 09:00. 😊",
            result
        )
    }

    @Test
    fun `substituteVariables Template 2 formatta correttamente data ora mese e mantiene emoji`() {
        // Lunedì 26 Ottobre 2026 alle 09:00 (esempio utente)
        val dataOra = calendar(2026, 10, 26, 9, 0).timeInMillis
        val appointment = Appointment(
            id = "test-2",
            title = "Piega",
            clientName = "Anna Bianchi",
            clientSmsName = "Anna",
            clientPhone = "+393339876543",
            dataOra = dataOra
        )

        val template = TemplateManager.DEFAULT_TEMPLATES[1]
        val result = TemplateManager.substituteVariables(template, appointment)

        assertEquals(
            "Ciao Anna, ti chiedo conferma per l'appuntamento di LUNEDÌ 26 ottobre alle ore 09:00. Aspetto tue notizie. Gloria😊",
            result
        )
    }

    @Test
    fun `substituteVariables fallback su clientName se clientSmsName e vuoto`() {
        val dataOra = calendar(2026, 9, 28, 15, 30).timeInMillis
        val appointment = Appointment(
            id = "test-3",
            title = "Taglio",
            clientName = "Luca Verdi",
            clientSmsName = "",
            clientPhone = "+393331234567",
            dataOra = dataOra
        )

        val template = TemplateManager.DEFAULT_TEMPLATES[0]
        val result = TemplateManager.substituteVariables(template, appointment)

        assertTrue(result.startsWith("Ciao Luca Verdi, ti ricordo"))
        assertTrue(result.contains("settembre"))
        assertTrue(result.endsWith(". 😊"))
    }
}
