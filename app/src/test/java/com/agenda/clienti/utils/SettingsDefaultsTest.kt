package com.agenda.clienti.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class SettingsDefaultsTest {

    // ---------- DEFAULT_CONFIRM_ICS_BASE_URL ----------

    @Test
    fun `url ics di default - e' lo script Google di produzione`() {
        assertEquals(
            "https://script.google.com/macros/s/AKfycbyomQcRnillqGQ6FyqTrZz0IepDzeUU476dB8TQDkEu28ypdA9Mr4RTb3T8qRj_xWFwCQ/exec",
            SettingsPreferences.DEFAULT_CONFIRM_ICS_BASE_URL
        )
    }

    // ---------- shouldSeedDefaultConfirmIcsUrl ----------

    @Test
    fun `seed - true se chiave mai scritta e flag assente`() {
        assertTrue(
            SettingsPreferences.shouldSeedDefaultConfirmIcsUrl(stored = null, alreadySeeded = false)
        )
    }

    @Test
    fun `seed - true se valore salvato vuoto e flag assente`() {
        assertTrue(
            SettingsPreferences.shouldSeedDefaultConfirmIcsUrl(stored = "", alreadySeeded = false)
        )
    }

    @Test
    fun `seed - false se valore salvato non vuoto`() {
        assertFalse(
            SettingsPreferences.shouldSeedDefaultConfirmIcsUrl(
                stored = "https://example.com/script/exec", alreadySeeded = false
            )
        )
    }

    @Test
    fun `seed - false se gia' seedato anche se vuoto`() {
        assertFalse(
            SettingsPreferences.shouldSeedDefaultConfirmIcsUrl(stored = "", alreadySeeded = true)
        )
    }

    // ---------- Giorni non lavorativi ----------

    @Test
    fun `toIsoDate - formatta mese 0-based correttamente`() {
        assertEquals("2026-12-21", SettingsPreferences.toIsoDate(2026, 11, 21))
        assertEquals("2026-01-05", SettingsPreferences.toIsoDate(2026, 0, 5))
    }

    @Test
    fun `timestampToIsoDate - converte correttamente nella timezone indicata`() {
        val zone = ZoneId.of("Europe/Rome")
        val millis = LocalDate.of(2026, 12, 21).atTime(15, 30).atZone(zone).toInstant().toEpochMilli()
        assertEquals("2026-12-21", SettingsPreferences.timestampToIsoDate(millis, zone))
    }

    @Test
    fun `expandDateRange - singolo giorno`() {
        val day = LocalDate.of(2026, 12, 21)
        assertEquals(setOf("2026-12-21"), SettingsPreferences.expandDateRange(day, day))
    }

    @Test
    fun `expandDateRange - intervallo inclusivo`() {
        val start = LocalDate.of(2026, 12, 21)
        val end = LocalDate.of(2026, 12, 24)
        assertEquals(
            setOf("2026-12-21", "2026-12-22", "2026-12-23", "2026-12-24"),
            SettingsPreferences.expandDateRange(start, end)
        )
    }

    @Test
    fun `expandDateRange - fine precedente a inizio restituisce vuoto`() {
        val start = LocalDate.of(2026, 12, 24)
        val end = LocalDate.of(2026, 12, 21)
        assertTrue(SettingsPreferences.expandDateRange(start, end).isEmpty())
    }
}