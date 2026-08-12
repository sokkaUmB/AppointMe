package com.agenda.clienti.utils

object PhoneUtils {

    fun sanitizePhone(phone: String): String {
        return phone.replace(" ", "")
    }

    fun normalizePhone(phone: String): String {
        var digits = phone.replace(Regex("[^0-9]"), "")
        if (digits.startsWith("00")) digits = digits.substring(2)
        if (digits.startsWith("39") && digits.length - 2 in 9..10) digits = digits.substring(2)
        return digits
    }

    fun enforcePhoneLimit(phone: String): String {
        val noSpaces = sanitizePhone(phone)
        val hasPlus = noSpaces.startsWith("+")
        var digits = noSpaces.replace(Regex("[^0-9]"), "")
        var hasCountryCode = false

        if (digits.startsWith("39") && digits.length >= 11) {
            hasCountryCode = true
            digits = digits.substring(2)
        }

        if (digits.startsWith("0039") && digits.length >= 13) {
            hasCountryCode = true
            digits = digits.substring(4)
        }

        if (digits.length > 10) {
            digits = digits.substring(0, 10)
        }

        return if (hasPlus && hasCountryCode) "+39$digits"
        else if (hasCountryCode) "39$digits"
        else if (hasPlus) "+$digits"
        else digits
    }

    fun isValidPhone(phone: String): Boolean {
        val cleanedPhone = sanitizePhone(phone).replace(Regex("[^0-9+]"), "")

        if (cleanedPhone.startsWith("+39")) {
            val numberLength = cleanedPhone.length - 3
            return numberLength >= 9 && numberLength <= 10
        } else {
            return cleanedPhone.length >= 9 && cleanedPhone.length <= 10
        }
    }
}
