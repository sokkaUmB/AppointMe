package com.agenda.clienti.sms

import com.agenda.clienti.domain.model.Appointment
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Genera i link per aggiungere l'appuntamento al calendario del cliente
 * e il testo fisso dell'SMS di conferma.
 *
 * - Link Google Calendar: apre l'app/web con l'evento precompilato
 *   (il promemoria specifico non è forzabile: vale il default del cliente).
 * - Link ICS (Apps Script): restituisce un file iCalendar con VALARM
 *   all'ora configurata; iOS/Apple Calendar lo rispetta.
 *
 * Gli orari sono "floating" (senza fuso orario esplicito): l'evento cade
 * nell'ora locale del destinatario.
 */
object CalendarLinks {

    private const val GOOGLE_TEMPLATE_URL = "https://calendar.google.com/calendar/render"
    private const val DEFAULT_DURATION_HOURS = 1

    private val dateTimeFormat = SimpleDateFormat("yyyyMMdd'T'HHmmss", Locale.ITALIAN)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.ITALIAN)

    fun googleCalendarLink(
        appointment: Appointment,
        reminderHour: Int,
        reminderMinute: Int,
        serviceLabel: String
    ): String {
        val params = mapOf(
            "action" to "TEMPLATE",
            "text" to eventTitle(appointment, serviceLabel),
            "dates" to "${dateTimeFormat.format(Date(appointment.dataOra))}/" +
                dateTimeFormat.format(Date(endsAt(appointment.dataOra))),
            "details" to eventDetails(appointment, reminderHour, reminderMinute)
        )
        return "$GOOGLE_TEMPLATE_URL?${encodeParams(params)}"
    }

    /**
     * URL dell'Apps Script che genera l'ICS al volo. [baseUrl] è l'URL di
     * deployment configurato nelle impostazioni (vuoto = link omesso).
     */
    fun icsScriptUrl(
        baseUrl: String,
        appointment: Appointment,
        reminderHour: Int,
        reminderMinute: Int,
        serviceLabel: String
    ): String {
        val base = baseUrl.trim().trimEnd('/')
        if (base.isEmpty()) return ""

        val params = mapOf(
            "title" to eventTitle(appointment, serviceLabel),
            "start" to dateTimeFormat.format(Date(appointment.dataOra)),
            "end" to dateTimeFormat.format(Date(endsAt(appointment.dataOra))),
            "reminder" to String.format(Locale.ITALIAN, "%02d:%02d", reminderHour, reminderMinute),
            "description" to eventDetails(appointment, reminderHour, reminderMinute)
        )
        val separator = if (base.contains("?")) "&" else "?"
        return "$base$separator${encodeParams(params)}"
    }

    fun buildConfirmationMessage(
        appointment: Appointment,
        googleLink: String,
        icsLink: String,
        reminderHour: Int,
        reminderMinute: Int
    ): String {
        val dayFormat = SimpleDateFormat("EEEE d MMMM", Locale.ITALIAN)
        val timeFormat = SimpleDateFormat("HH:mm", Locale.ITALIAN)
        val reminderTime = String.format(Locale.ITALIAN, "%02d:%02d", reminderHour, reminderMinute)

        return buildString {
            append("Ciao ${appointment.clientSmsName.ifBlank { appointment.clientName }}, ")
            append("aggiungi l'appuntamento sul tuo calendario:\n")
            append("\uD83D\uDCC5 ${dayFormat.format(Date(appointment.dataOra))} ")
            append("alle ${timeFormat.format(Date(appointment.dataOra))}\n")
            append("Android/Google: $googleLink\n")
            if (icsLink.isNotBlank()) {
                append("iPhone: $icsLink\n")
            }
            append("Riceverai un promemoria alle $reminderTime del giorno stesso")
        }
    }

    /**
     * Titolo dell'evento nel calendario del cliente:
     * "Appuntamento <servizio> alle ore HH:mm" (HH:mm = ora reale
     * dell'appuntamento). Con servizio vuoto: "Appuntamento alle ore HH:mm".
     */
    private fun eventTitle(appointment: Appointment, serviceLabel: String): String {
        val time = timeFormat.format(Date(appointment.dataOra))
        val service = serviceLabel.trim()
        return if (service.isBlank()) {
            "Appuntamento alle ore $time"
        } else {
            "Appuntamento $service alle ore $time"
        }
    }

    private fun eventDetails(appointment: Appointment, reminderHour: Int, reminderMinute: Int): String {
        val reminderTime = String.format(Locale.ITALIAN, "%02d:%02d", reminderHour, reminderMinute)
        return "Promemoria: imposta il promemoria alle $reminderTime del giorno stesso " +
            "se il tuo calendario usa orari diversi"
    }

    private fun endsAt(dataOra: Long): Long = dataOra + DEFAULT_DURATION_HOURS * 60 * 60 * 1000L

    private fun encodeParams(params: Map<String, String>): String =
        params.entries.joinToString("&") { (key, value) ->
            "$key=${encode(value)}"
        }

    private fun encode(value: String): String =
        URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}
