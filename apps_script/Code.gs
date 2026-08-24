/**
 * AppointMe — generatore ICS per l'SMS di conferma appuntamento.
 *
 * Riceve i parametri dell'appuntamento nell'URL e restituisce un file
 * iCalendar (.ics) con un promemoria (VALARM) all'orario richiesto del
 * giorno stesso. NON memorizza alcun dato: tutto viaggia nei parametri.
 *
 * Parametri attesi (GET):
 *   title       titolo evento (già URL-encoded dal chiamante)
 *   start       inizio, formato floating locale: 20260926T153000
 *   end         fine,     stesso formato
 *   reminder    orario promemoria HH:MM (es. 08:30)
 *   description descrizione evento (opzionale)
 */

function doGet(e) {
  var p = (e && e.parameter) ? e.parameter : {};
  var title = p.title || 'Appuntamento';
  var start = p.start || '';
  var end = p.end || '';
  var reminder = p.reminder || '08:30';
  var description = p.description || '';

  if (!/^\d{8}T\d{6}$/.test(start)) {
    return ContentService.createTextOutput('Parametro start mancante o non valido')
      .setMimeType(ContentService.MimeType.TEXT);
  }
  if (!/^\d{8}T\d{6}$/.test(end)) {
    end = start;
  }

  var lines = [
    'BEGIN:VCALENDAR',
    'VERSION:2.0',
    'PRODID:-//AppointMe//Conferma Appuntamento//IT',
    'CALSCALE:GREGORIAN',
    'METHOD:PUBLISH',
    'BEGIN:VEVENT',
    'UID:' + Utilities.getUuid(),
    'DTSTAMP:' + formatUtc(new Date()),
    'DTSTART:' + start,
    'DTEND:' + end,
    'SUMMARY:' + escapeIcs(title),
    'DESCRIPTION:' + escapeIcs(description),
    'BEGIN:VALARM',
    'ACTION:DISPLAY',
    reminderTrigger(start, reminder),
    'DESCRIPTION:Promemoria appuntamento',
    'END:VALARM',
    'END:VEVENT',
    'END:VCALENDAR'
  ];

  var ics = lines.join('\r\n');

  return ContentService.createTextOutput(ics)
    .setMimeType(ContentService.MimeType.TEXT_CALENDAR);
}

/**
 * Il trigger del promemoria è RELATIVO all'inizio dell'evento (default RFC 5545):
 * 8:30 del giorno stesso = differenza tra l'orario richiesto e l'orario di inizio.
 * Così tutto resta in ora "floating" locale, senza conversioni di fuso.
 */
function reminderTrigger(startStr, reminderStr) {
  var hh = parseInt(startStr.substring(9, 11), 10);
  var mm = parseInt(startStr.substring(11, 13), 10);
  var parts = String(reminderStr).split(':');
  var rh = parseInt(parts[0], 10) || 0;
  var rm = parseInt(parts[1], 10) || 0;

  var diff = (rh * 60 + rm) - (hh * 60 + mm);
  var sign = diff < 0 ? '-' : '';
  var abs = Math.abs(diff);
  var hours = Math.floor(abs / 60);
  var mins = abs % 60;
  var dur = 'PT' + (hours ? hours + 'H' : '') + ((mins || !hours) ? mins + 'M' : '');
  if (dur === 'PT') dur = 'PT0M';
  return 'TRIGGER:' + sign + dur;
}

function formatUtc(d) {
  return d.getUTCFullYear() + pad(d.getUTCMonth() + 1) + pad(d.getUTCDate()) + 'T' +
    pad(d.getUTCHours()) + pad(d.getUTCMinutes()) + pad(d.getUTCSeconds()) + 'Z';
}

function pad(n) {
  return (n < 10 ? '0' : '') + n;
}

function escapeIcs(s) {
  return String(s)
    .replace(/\\/g, '\\\\')
    .replace(/;/g, '\\;')
    .replace(/,/g, '\\,')
    .replace(/\r?\n/g, '\\n');
}
