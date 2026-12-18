package com.agenda.clienti.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.agenda.clienti.data.model.AppointmentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppointmentDao {
    @Query("SELECT * FROM appointments ORDER BY dataOra ASC")
    fun getAll(): Flow<List<AppointmentEntity>>

    @Query("SELECT * FROM appointments WHERE id = :id")
    suspend fun getById(id: String): AppointmentEntity?

    @Query("SELECT * FROM appointments WHERE dataOra BETWEEN :start AND :end ORDER BY dataOra ASC")
    suspend fun getBetweenDates(start: Long, end: Long): List<AppointmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(appointment: AppointmentEntity)

    @Update
    suspend fun update(appointment: AppointmentEntity)

    @Query("DELETE FROM appointments WHERE id = :id")
    suspend fun delete(id: String)

    @Query("UPDATE appointments SET reminderSent = 1 WHERE id = :id")
    suspend fun markReminderSent(id: String)

    @Query("UPDATE appointments SET reminderSent = 0, reminderSentAt = NULL WHERE id = :id")
    suspend fun resetReminderSent(id: String)

    @Query("UPDATE appointments SET reminderSent = 1, reminderSentAt = :sentAt WHERE id = :id")
    suspend fun markReminderSentAt(id: String, sentAt: Long)

    @Query("UPDATE appointments SET confirmationSmsSent = 1 WHERE id = :id")
    suspend fun markConfirmationSent(id: String)

    @Query("UPDATE appointments SET earlyReminderSent = 1, earlyReminderSentAt = :sentAt WHERE id = :id")
    suspend fun markEarlyReminderSentAt(id: String, sentAt: Long)

    @Query("UPDATE appointments SET earlyReminderSent = 0, earlyReminderSentAt = NULL WHERE id = :id")
    suspend fun resetEarlyReminderSent(id: String)

    @Query("DELETE FROM appointments")
    suspend fun deleteAll()

    @Query("SELECT * FROM appointments WHERE title LIKE '%' || :query || '%' OR clientName LIKE '%' || :query || '%' ORDER BY dataOra ASC")
    suspend fun search(query: String): List<AppointmentEntity>
}
