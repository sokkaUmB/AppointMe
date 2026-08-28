package com.agenda.clienti.sms

import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.utils.SettingsPreferences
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
        val link = CalendarLinks.googleCalendarLink(appointment(), "mani")

        assertTrue(link.startsWith("https://calendar.google.com/calendar/render?"))
        assertTrue(link.contains("action=TEMPLATE"))
        assertTrue(link.contains("dates=20260926T153000%2F20260926T163000"))
    }

    @Test
    fun `link google - titolo evento con servizio e ora reale`() {
        val link = CalendarLinks.googleCalendarLink(appointment(), "mani")

        val textParam = link.substringAfter("text=").substringBefore("&")
        assertEquals("Appuntamento mani alle ore 15:30", URLDecoder.decode(textParam, "UTF-8"))
    }

    @Test
    fun `link google - servizio personalizzato nel titolo`() {
        val link = CalendarLinks.googleCalendarLink(appointment(), "pedicure")

        val textParam = link.substringAfter("text=").substringBefore("&")
        assertEquals("Appuntamento pedicure alle ore 15:30", URLDecoder.decode(textParam, "UTF-8"))
    }

    @Test
    fun `link google - servizio vuoto titolo senza doppio spazio`() {
        val link = CalendarLinks.googleCalendarLink(appointment(), "  ")

        val textParam = link.substringAfter("text=").substringBefore("&")
        assertEquals("Appuntamento alle ore 15:30", URLDecoder.decode(textParam, "UTF-8"))
    }

    @Test
    fun `link google - descrizione promemoria per appuntamento`() {
        val link = CalendarLinks.googleCalendarLink(appointment(), "mani")

        val detailsParam = link.substringAfter("details=")
        val details = URLDecoder.decode(detailsParam, "UTF-8")
        assertEquals("Promemoria per appuntamento mani alle ore 15:30", details)
    }

    @Test
    fun `link google - spazi codificati come percent20`() {
        val link = CalendarLinks.googleCalendarLink(appointment(), "mani")

        assertFalse(link.contains("%2B"))
        val detailsParam = link.substringAfter("details=")
        assertFalse(detailsParam.contains("+"))
    }

    // ---------- icsScriptUrl ----------

    @Test
    fun `url ics - costruito da base url con parametri`() {
        val url = CalendarLinks.icsScriptUrl(
            "https://script.google.com/macros/s/ABC123/exec",
            appointment(), 8, 30, "mani"
        )

        assertTrue(url.startsWith("https://script.google.com/macros/s/ABC123/exec?"))
        assertTrue(url.contains("start=20260926T153000"))
        assertTrue(url.contains("end=20260926T163000"))
        assertTrue(url.contains("reminder=08%3A30"))
        val titleParam = url.substringAfter("title=").substringBefore("&")
        assertEquals("Appuntamento mani alle ore 15:30", URLDecoder.decode(titleParam, "UTF-8"))
        val descParam = url.substringAfter("description=")
        assertEquals(
            "Promemoria per appuntamento mani alle ore 15:30",
            URLDecoder.decode(descParam, "UTF-8")
        )
    }

    @Test
    fun `url ics - base vuota restituisce stringa vuota`() {
        val url = CalendarLinks.icsScriptUrl("", appointment(), 8, 30, "mani")

        assertEquals("", url)
    }

    @Test
    fun `url ics - trailing slash del base url normalizzato`() {
        val url = CalendarLinks.icsScriptUrl(
            "https://script.google.com/macros/s/ABC123/exec/",
            appointment(), 8, 30, "mani"
        )

        assertFalse(url.contains("exec//?"))
        assertTrue(url.contains("exec?title="))
    }

    @Test
    fun `url ics - default precompilato genera link valido e non vuoto`() {
        val default = SettingsPreferences.DEFAULT_CONFIRM_ICS_BASE_URL

        val url = CalendarLinks.icsScriptUrl(default, appointment(), 8, 30, "mani")

        assertTrue(url.startsWith("$default?"))
        assertTrue(url.contains("start=20260926T153000"))
        assertTrue(url.contains("reminder=08%3A30"))
        assertEquals(
            "Appuntamento mani alle ore 15:30",
            URLDecoder.decode(url.substringAfter("title=").substringBefore("&"), "UTF-8")
        )
    }

    // ---------- buildConfirmationMessage ----------

    @Test
    fun `messaggio - contiene frase richiesta nome data ora e link`() {
        val google = CalendarLinks.googleCalendarLink(appointment(), "mani")
        val ics = CalendarLinks.icsScriptUrl("https://script.example/exec", appointment(), 8, 30, "mani")

        val message = CalendarLinks.buildConfirmationMessage(appointment(), google, ics)

        assertTrue(message.startsWith("Ciao Mario, aggiungi l'appuntamento sul tuo calendario:"))
        assertTrue(message.contains("alle 15:30"))
        assertTrue(message.contains("Android/Google: $google"))
        assertTrue(message.contains("iPhone: $ics"))
        assertTrue(message.endsWith("Riceverai un promemoria il giorno stesso"))
        assertFalse(message.contains("alle 08:30"))
    }

    @Test
    fun `messaggio - senza link ics la riga iphone e omessa`() {
        val google = CalendarLinks.googleCalendarLink(appointment(), "mani")

        val message = CalendarLinks.buildConfirmationMessage(appointment(), google, "")

        assertFalse(message.contains("iPhone:"))
        assertTrue(message.contains("Android/Google: $google"))
    }

    @Test
    fun `messaggio - smsName vuoto usa il nome completo`() {
        val client = appointment(smsName = "")

        val message = CalendarLinks.buildConfirmationMessage(
            client, "https://g", "https://i"
        )

        assertTrue(message.startsWith("Ciao Mario Rossi,"))
    }

    @Test
    fun `formato giorno in italiano`() {
        Locale.setDefault(Locale.ITALIAN)
        val message = CalendarLinks.buildConfirmationMessage(
            appointment(), "https://g", ""
        )

        assertTrue(message.contains("26 settembre"))
    }
}
