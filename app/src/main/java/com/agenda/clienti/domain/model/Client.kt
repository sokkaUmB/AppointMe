package com.agenda.clienti.domain.model

import java.util.UUID

data class Client(
    val id: String = UUID.randomUUID().toString(),
    val name: String,           // Nome completo per la rubrica
    val smsName: String,        // Nome da usare per gli SMS (breve)
    val phone: String,
    val createdAt: Long = System.currentTimeMillis(),
    val lastModified: Long = System.currentTimeMillis()
) {
    fun isValid(): Boolean {
        return name.isNotBlank() && smsName.isNotBlank() && phone.isNotBlank()
    }

    // Se smsName è vuoto, usa name come fallback
    fun getEffectiveSmsName(): String = if (smsName.isNotBlank()) smsName else name
}
