package com.agenda.clienti.sms

import com.agenda.clienti.domain.model.Appointment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.URLDecoder
import java.util.Calendar
import java.util.Locale

class CalendarLinksTest {

    private fun appointment(smsName: String = "Mario"): Appointment = Appointment(
        id = "test-1",
        title = "Taglio",
        clientName = "Mario Rossi",
        clientSmsName = smsName,
        clientPhone = "+393330000000",
        dataOra = calendar(2026, 9, 26, 15, 30).timeInMillis
    )

    private fun calendar(year: Int, month: Int, day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }

    // ---------- googleCalendarLink ----------

    @Test
    fun `link google - contiene action template e date corrette`() {
        val link = CalendarLinks.googleCalendarLink(appointment(), 8, 30)

        assertTrue(link.startsWith("https://calendar.google.com/calendar/render?"))
        assertTrue(link.contains("action=TEMPLATE"))
        assertTrue(link.contains("dates=20260926T153000%2F20260926T163000"))
    }

    @Test
    fun `link google - titolo e dettagli sono url-encoded`() {
        val link = CalendarLinks.googleCalendarLink(appointment(), 8, 30)

        val textParam = link.substringAfter("text=").substringBefore("&")
        assertEquals("Taglio", URLDecoder.decode(textParam, "UTF-8"))
        val detailsParam = link.substringAfter("details=")
        val details = URLDecoder.decode(detailsParam, "UTF-8")
        assertTrue(details.contains("promemoria alle 08:30"))
    }

    @Test
    fun `link google - spazi codificati come percent20`() {
        val link = CalendarLinks.googleCalendarLink(appointment(), 8, 30)

        assertFalse(link.contains("%2B"))
        val detailsParam = link.substringAfter("details=")
        assertFalse(detailsParam.contains("+"))
    }

    // ---------- icsScriptUrl ----------

    @Test
    fun `url ics - costruito da base url con parametri`() {
        val url = CalendarLinks.icsScriptUrl(
            "https://script.google.com/macros/s/ABC123/exec",
            appointment(), 8, 30
        )

        assertTrue(url.startsWith("https://script.google.com/macros/s/ABC123/exec?"))
        assertTrue(url.contains("start=20260926T153000"))
        assertTrue(url.contains("end=20260926T163000"))
        assertTrue(url.contains("reminder=08%3A30"))
    }

    @Test
    fun `url ics - base vuota restituisce stringa vuota`() {
        val url = CalendarLinks.icsScriptUrl("", appointment(), 8, 30)

        assertEquals("", url)
    }

    @Test
    fun `url ics - trailing slash del base url normalizzato`() {
        val url = CalendarLinks.icsScriptUrl(
            "https://script.google.com/macros/s/ABC123/exec/",
            appointment(), 8, 30
        )

        assertFalse(url.contains("exec//?"))
        assertTrue(url.contains("exec?title="))
    }

    // ---------- buildConfirmationMessage ----------

    @Test
    fun `messaggio - contiene frase richiesta nome data ora e link`() {
        val google = CalendarLinks.googleCalendarLink(appointment(), 8, 30)
        val ics = CalendarLinks.icsScriptUrl("https://script.example/exec", appointment(), 8, 30)

        val message = CalendarLinks.buildConfirmationMessage(appointment(), google, ics, 8, 30)

        assertTrue(message.startsWith("Ciao Mario, aggiungi l'appuntamento sul tuo calendario:"))
        assertTrue(message.contains("alle 15:30"))
        assertTrue(message.contains("Android/Google: $google"))
        assertTrue(message.contains("iPhone: $ics"))
        assertTrue(message.contains("promemoria alle 08:30"))
    }

    @Test
    fun `messaggio - senza link ics la riga iphone e omessa`() {
        val google = CalendarLinks.googleCalendarLink(appointment(), 8, 30)

        val message = CalendarLinks.buildConfirmationMessage(appointment(), google, "", 8, 30)

        assertFalse(message.contains("iPhone:"))
        assertTrue(message.contains("Android/Google: $google"))
    }

    @Test
    fun `messaggio - smsName vuoto usa il nome completo`() {
        val client = appointment(smsName = "")

        val message = CalendarLinks.buildConfirmationMessage(
            client, "https://g", "https://i", 8, 30
        )

        assertTrue(message.startsWith("Ciao Mario Rossi,"))
    }

    @Test
    fun `formato giorno in italiano`() {
        Locale.setDefault(Locale.ITALIAN)
        val message = CalendarLinks.buildConfirmationMessage(
            appointment(), "https://g", "", 8, 30
        )

        assertTrue(message.contains("26 settembre"))
    }
}
