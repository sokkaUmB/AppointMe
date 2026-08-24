package com.agenda.clienti.domain.repository

import com.agenda.clienti.domain.model.Appointment
import kotlinx.coroutines.flow.Flow

interface AppointmentRepository {
    fun getAll(): Flow<List<Appointment>>
    suspend fun getById(id: String): Appointment?
    suspend fun getAppointmentsForMonth(year: Int, month: Int): List<Appointment>
    suspend fun insert(appointment: Appointment): Result<Unit>
    suspend fun update(appointment: Appointment): Result<Unit>
    suspend fun delete(id: String): Result<Unit>
    suspend fun getPendingReminders(): List<Appointment>
    suspend fun markReminderSent(id: String)
    suspend fun markConfirmationSent(id: String)
    suspend fun getModifiedSince(since: Long): List<Appointment>
    suspend fun search(query: String): List<Appointment>
}

data class SyncResult(
    val uploaded: Int = 0,
    val downloaded: Int = 0,
    val conflicts: Int = 0,
    val errors: Int = 0,
    val lastSync: Long = System.currentTimeMillis()
)
