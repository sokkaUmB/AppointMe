package com.agenda.clienti.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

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
}