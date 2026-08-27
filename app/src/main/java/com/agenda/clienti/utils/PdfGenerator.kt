package com.agenda.clienti.utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.agenda.clienti.domain.model.Appointment
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PdfGenerator {

    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 40f
    private const val INDENT = 24f
    private const val LINE_HEIGHT = 16f
    private val DAY_COLOR = Color.rgb(0, 0, 139)

    /**
     * Risultato della generazione: la [uri] condivisibile/apribile (via FileProvider)
     * e il [file] fisico temporaneo usato per la copia in "Salva".
     */
    data class PdfResult(val uri: Uri, val file: File)

    /**
     * Genera un PDF A4 con l'elenco degli appuntamenti del mese indicato.
     * Ordina per data/ora crescente e include, per ogni appuntamento:
     * data, ora, nome cliente (rubrica) e note (se presenti).
     *
     * @return il [PdfResult] con uri e file temporaneo, oppure `null` se non ci
     *         sono appuntamenti o in caso di errore.
     */
    fun generateMonthAppointments(
        context: Context,
        appointments: List<Appointment>,
        year: Int,
        month: Int
    ): PdfResult? {
        if (appointments.isEmpty()) return null

        val sorted = appointments.sortedBy { it.dataOra }
        val document = PdfDocument()

        try {
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
            var page = document.startPage(pageInfo)
            var canvas = page.canvas

            val yearY = drawHeader(canvas, year, month)

            var y = yearY + 8f
            val contentPaint = createContentPaint()
            var lastDay = Long.MIN_VALUE

            for (appointment in sorted) {
                val thisDay = dayKey(appointment.dataOra)

                val time = SimpleDateFormat("HH:mm", Locale.ITALIAN)
                    .format(Date(appointment.dataOra))
                val note = appointment.note?.trim()?.takeIf { it.isNotEmpty() }
                val title = buildString {
                    append(appointment.clientName)
                    append(", ore ")
                    append(time)
                    if (note != null) {
                        append(" - ")
                        append(note)
                    }
                }

                val titleLines = wrapText(title, contentPaint, PAGE_WIDTH - 2 * MARGIN.toInt() - INDENT.toInt())
                val newDay = thisDay != lastDay
                val dateLines = if (newDay) {
                    wrapText(
                        dateLine(appointment.dataOra),
                        contentPaint,
                        PAGE_WIDTH - 2 * MARGIN.toInt()
                    )
                } else {
                    emptyList()
                }

                val blockHeight = (dateLines.size + titleLines.size) * LINE_HEIGHT + 6f

                if (y + blockHeight > PAGE_HEIGHT - MARGIN) {
                    document.finishPage(page)
                    page = document.startPage(pageInfo)
                    canvas = page.canvas
                    y = drawHeader(canvas, year, month) + 8f
                    lastDay = Long.MIN_VALUE
                }

                if (thisDay != lastDay) {
                    for (line in dateLines) {
                        drawStyledLine(canvas, line, contentPaint, true, y, MARGIN, DAY_COLOR)
                        y += LINE_HEIGHT
                    }
                    lastDay = thisDay
                }

                for (line in titleLines) {
                    drawStyledLine(canvas, line, contentPaint, false, y, MARGIN + INDENT)
                    y += LINE_HEIGHT
                }
                y += 6f
            }

            document.finishPage(page)

            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: File(context.filesDir, "documents")
            if (!dir.exists()) dir.mkdirs()
            val monthName = monthName(year, month)
            val file = File(dir, "Appuntamenti_${monthName}_$year.pdf")

            document.writeTo(FileOutputStream(file))

            return PdfResult(
                uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.provider",
                    file
                ),
                file = file
            )
        } catch (e: Exception) {
            android.util.Log.e("PdfGenerator", "Errore generazione PDF", e)
            return null
        } finally {
            document.close()
        }
    }

    /**
     * Disegna l'header (titolo + mese/anno). Ritorna la coordinata Y sotto l'header.
     */
    private fun drawHeader(canvas: Canvas, year: Int, month: Int): Float {
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.RED
            textSize = 26f
            isFakeBoldText = true
        }
        val dividerPaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 2f
        }

        val cal = Calendar.getInstance().apply {
            set(year, month, 1)
        }
        val monthLabel = SimpleDateFormat("MMMM yyyy", Locale.ITALIAN)
            .format(cal.time)
            .replaceFirstChar { it.titlecase(Locale.ITALIAN) }

        canvas.drawText(monthLabel, MARGIN, 60f, headerPaint)
        canvas.drawLine(MARGIN, 96f, PAGE_WIDTH - MARGIN, 96f, dividerPaint)
        return 100f
    }

    private fun createContentPaint(): Paint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 14f
        }

    private fun drawStyledLine(
        canvas: Canvas,
        text: String,
        base: Paint,
        bold: Boolean,
        y: Float,
        x: Float,
        color: Int? = null
    ) {
        val paint = Paint(base).apply {
            isFakeBoldText = bold
            this.color = color ?: if (bold) Color.BLACK else base.color
        }
        canvas.drawText(text, x, y, paint)
    }

    private fun dateLine(dataOra: Long): String =
        SimpleDateFormat("EEEE d", Locale.ITALIAN)
            .format(Date(dataOra))
            .replaceFirstChar { it.titlecase(Locale.ITALIAN) }

    /**
     * Chiave di un giorno = timestamp della mezzanotte locale, per raggruppare
     * gli appuntamenti dello stesso giorno.
     */
    private fun dayKey(dataOra: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = dataOra }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun monthName(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply { set(year, month, 1) }
        return SimpleDateFormat("MMMM", Locale.ITALIAN).format(cal.time)
            .replaceFirstChar { it.titlecase(Locale.ITALIAN) }
    }

    /**
     * Spezza il testo in righe che rientrano nella larghezza disponibile.
     * Rispetta gli a-capo esistenti ([text] può contenere più righe), normalizza
     * gli spazi multipli/tab e spezza per caratteri una singola parola più lunga
     * di [maxWidth] per evitare che sfori il bordo della pagina.
     */
    private fun wrapText(text: String, paint: Paint, maxWidth: Int): List<String> {
        val lines = mutableListOf<String>()
        for (paragraph in text.split("\n")) {
            wrapParagraph(paragraph.trim(), paint, maxWidth, lines)
        }
        return lines
    }

    private fun wrapParagraph(paragraph: String, paint: Paint, maxWidth: Int, lines: MutableList<String>) {
        if (paragraph.isEmpty()) return
        if (paint.measureText(paragraph) <= maxWidth) {
            appendWord(lines, paragraph, paint, maxWidth)
            return
        }
        for (word in paragraph.split("\\s+".toRegex())) {
            if (word.isEmpty()) continue
            if (paint.measureText(word) <= maxWidth) {
                appendWord(lines, word, paint, maxWidth)
            } else {
                var current = ""
                for (ch in word) {
                    if (paint.measureText(current + ch) <= maxWidth) {
                        current += ch
                    } else {
                        if (current.isNotEmpty()) lines.add(current)
                        current = ch.toString()
                    }
                }
                if (current.isNotEmpty()) lines.add(current)
            }
        }
    }

    private fun appendWord(lines: MutableList<String>, word: String, paint: Paint, maxWidth: Int) {
        if (lines.isEmpty()) {
            lines.add(word)
            return
        }
        val last = lines.last()
        val candidate = "$last $word"
        if (paint.measureText(candidate) <= maxWidth) {
            lines[lines.size - 1] = candidate
        } else {
            lines.add(word)
        }
    }
}
