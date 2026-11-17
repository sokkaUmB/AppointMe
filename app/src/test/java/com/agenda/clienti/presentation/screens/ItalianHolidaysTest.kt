package com.agenda.clienti.presentation.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ItalianHolidaysTest {

    @Test
    fun `4 ottobre e' festivo sia nel 2026 che nel 2027 e 2028`() {
        // month 9 = Ottobre in Java Calendar
        assertTrue("4 Ottobre 2026 deve essere festivo", isItalianHoliday(4, 9, 2026))
        assertTrue("4 Ottobre 2027 (Lunedi') deve essere festivo", isItalianHoliday(4, 9, 2027))
        assertTrue("4 Ottobre 2028 (Martedi') deve essere festivo", isItalianHoliday(4, 9, 2028))
    }

    @Test
    fun `giorni feriali adiacenti a ottobre non sono festivi`() {
        assertFalse("3 Ottobre non e' festivo", isItalianHoliday(3, 9, 2027))
        assertFalse("5 Ottobre non e' festivo", isItalianHoliday(5, 9, 2027))
    }

    @Test
    fun `principali festivita fisse nazionali riconosciute`() {
        assertTrue("1 Gennaio", isItalianHoliday(1, 0, 2027))
        assertTrue("6 Gennaio", isItalianHoliday(6, 0, 2027))
        assertTrue("25 Aprile", isItalianHoliday(25, 3, 2027))
        assertTrue("1 Maggio", isItalianHoliday(1, 4, 2027))
        assertTrue("2 Giugno", isItalianHoliday(2, 5, 2027))
        assertTrue("15 Agosto", isItalianHoliday(15, 7, 2027))
        assertTrue("4 Ottobre", isItalianHoliday(4, 9, 2027))
        assertTrue("1 Novembre", isItalianHoliday(1, 10, 2027))
        assertTrue("8 Dicembre", isItalianHoliday(8, 11, 2027))
        assertTrue("25 Dicembre", isItalianHoliday(25, 11, 2027))
        assertTrue("26 Dicembre", isItalianHoliday(26, 11, 2027))
    }
}
