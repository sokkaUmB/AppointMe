package com.agenda.clienti.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneUtilsTest {

    @Test
    fun `10 cifre nazionali valido`() {
        assertTrue(PhoneUtils.isValidPhone("3331234567"))
    }

    @Test
    fun `9 cifre nazionali valido`() {
        assertTrue(PhoneUtils.isValidPhone("333123456"))
    }

    @Test
    fun `con +39 e 10 cifre valido`() {
        assertTrue(PhoneUtils.isValidPhone("+393331234567"))
    }

    @Test
    fun `con +39 e 9 cifre valido`() {
        assertTrue(PhoneUtils.isValidPhone("+39333123456"))
    }

    @Test
    fun `con spazi valido`() {
        assertTrue(PhoneUtils.isValidPhone("333 123 4567"))
    }

    @Test
    fun `8 cifre troppo corto`() {
        assertFalse(PhoneUtils.isValidPhone("33312345"))
    }

    @Test
    fun `11 cifre troppo lungo`() {
        assertFalse(PhoneUtils.isValidPhone("33312345678"))
    }

    @Test
    fun `con +39 ma solo 8 cifre dopo il prefisso`() {
        assertFalse(PhoneUtils.isValidPhone("+3933312345"))
    }

    @Test
    fun `con +39 e 11 cifre dopo il prefisso`() {
        assertFalse(PhoneUtils.isValidPhone("+3933312345678"))
    }

    @Test
    fun `stringa vuota non valido`() {
        assertFalse(PhoneUtils.isValidPhone(""))
    }

    @Test
    fun `solo lettere non valido`() {
        assertFalse(PhoneUtils.isValidPhone("abcde"))
    }

    @Test
    fun `prefisso internazionale sbagliato`() {
        assertFalse(PhoneUtils.isValidPhone("+443331234567"))
    }
}
