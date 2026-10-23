package com.agenda.clienti.data.repository

import com.agenda.clienti.data.database.AppointmentDao
import com.agenda.clienti.data.model.AppointmentEntity
import com.agenda.clienti.domain.model.Appointment
import com.agenda.clienti.domain.repository.AppointmentRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import java.util.Calendar

class AppointmentRepositoryImpl(
    private val dao: AppointmentDao
) : AppointmentRepository {

    override fun getAll(): Flow<List<Appointment>> {
        return dao.getAll().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    override suspend fun getById(id: String): Appointment? {
        return dao.getById(id)?.toDomain()
    }

    override suspend fun getAppointmentsForMonth(year: Int, month: Int): List<Appointment> {
        val calendar = Calendar.getInstance()
        calendar.set(year, month, 1, 0, 0, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val start = calendar.timeInMillis
        
        calendar.set(year, month, calendar.getActualMaximum(Calendar.DAY_OF_MONTH), 23, 59, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        val end = calendar.timeInMillis
        
        return dao.getBetweenDates(start, end).map { it.toDomain() }
    }

    override suspend fun insert(appointment: Appointment): Result<Unit> {
        return try {
            dao.insert(AppointmentEntity.fromDomain(appointment))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun update(appointment: Appointment): Result<Unit> {
        return try {
            val updated = appointment.copy(lastModified = System.currentTimeMillis())
            dao.update(AppointmentEntity.fromDomain(updated))
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun delete(id: String): Result<Unit> {
        return try {
            dao.delete(id)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun markReminderSent(id: String) {
        dao.markReminderSent(id)
    }

    override suspend fun resetReminderSent(id: String) {
        dao.resetReminderSent(id)
    }

    override suspend fun markReminderSentAt(id: String, sentAt: Long) {
        dao.markReminderSentAt(id, sentAt)
    }

    override suspend fun markEarlyReminderSentAt(id: String, sentAt: Long) {
        dao.markEarlyReminderSentAt(id, sentAt)
    }

    override suspend fun resetEarlyReminderSent(id: String) {
        dao.resetEarlyReminderSent(id)
    }

    override suspend fun markConfirmationSent(id: String) {
        dao.markConfirmationSent(id)
    }

    override suspend fun search(query: String): List<Appointment> {
        return if (query.isBlank()) {
            getAll().first()
        } else {
            dao.search(query).map { it.toDomain() }
        }
    }
}
