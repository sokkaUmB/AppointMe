package com.agenda.clienti.backup

import android.content.Context
import androidx.room.withTransaction
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.model.AppointmentEntity
import com.agenda.clienti.data.model.ClientEntity
import com.agenda.clienti.domain.model.Appointment
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

data class BackupData(
    val version: Int = 1,
    val exportDate: String,
    val appointments: List<AppointmentEntity>,
    val clients: List<ClientEntity>
)

class BackupManager(private val context: Context) {

    private val gson: Gson = GsonBuilder()
        .setPrettyPrinting()
        .create()

    suspend fun exportData(): Result<File> {
        return withContext(Dispatchers.IO) {
            try {
                val db = AppointmentDatabase.getInstance(context)
                val appointments = db.appointmentDao().getAll().first()
                val clients = db.clientDao().getAll().first()
                
                val backupData = BackupData(
                    exportDate = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.ITALIAN)
                        .format(Date()),
                    appointments = appointments,
                    clients = clients
                )
                
                val json = gson.toJson(backupData)
                val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.ITALIAN).format(Date())
                val fileName = "agenda_backup_$timestamp.json"
                
                val file = File(context.getExternalFilesDir(null), fileName)
                file.writeText(json)
                
                cleanOldBackups(10)
                
                Result.success(file)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun importData(file: File): Result<List<Appointment>> {
        return withContext(Dispatchers.IO) {
            try {
                val json = file.readText()
                val backupData = gson.fromJson(json, BackupData::class.java)

                if (backupData.appointments == null || backupData.clients == null) {
                    return@withContext Result.failure(
                        IllegalArgumentException("File di backup non valido: dati mancanti")
                    )
                }
                if (backupData.version != 1) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Versione backup non supportata")
                    )
                }

                val db = AppointmentDatabase.getInstance(context)

                // Guardia anti-azzeramento: un backup senza dati non deve mai
                // cancellare un database popolato.
                val hasData =
                    db.appointmentDao().getAll().first().isNotEmpty() ||
                    db.clientDao().getAll().first().isNotEmpty()
                if (hasData && backupData.appointments.isEmpty() && backupData.clients.isEmpty()) {
                    return@withContext Result.failure(
                        IllegalArgumentException(
                            "Il file di backup non contiene dati: ripristino annullato"
                        )
                    )
                }

                db.withTransaction {
                    // Cancella dati esistenti
                    db.appointmentDao().deleteAll()
                    db.clientDao().deleteAll()

                    // Importa nuovi dati
                    backupData.appointments.forEach {
                        db.appointmentDao().insert(it)
                    }
                    backupData.clients.forEach {
                        db.clientDao().insert(it)
                    }
                }

                Result.success(backupData.appointments.map { it.toDomain() })
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    fun getBackupFiles(): List<File> {
        val directory = context.getExternalFilesDir(null)
        return directory?.listFiles { file ->
            file.name.startsWith("agenda_backup_") && file.name.endsWith(".json")
        }?.sortedByDescending { it.lastModified() }?.take(10) ?: emptyList()
    }

    private fun listBackupFiles(): List<File> {
        val directory = context.getExternalFilesDir(null)
        return directory?.listFiles { file ->
            file.name.startsWith("agenda_backup_") && file.name.endsWith(".json")
        }?.sortedByDescending { it.lastModified() } ?: emptyList()
    }

    suspend fun cleanOldBackups(keepLastN: Int = 10): Int {
        return withContext(Dispatchers.IO) {
            val files = listBackupFiles()
            if (files.size <= keepLastN) return@withContext 0
            
            val toDelete = files.drop(keepLastN)
            var deleted = 0
            toDelete.forEach { file ->
                if (file.delete()) deleted++
            }
            deleted
        }
    }

    suspend fun deleteBackup(file: File): Boolean {
        return withContext(Dispatchers.IO) {
            try {
                file.delete()
            } catch (e: Exception) {
                false
            }
        }
    }
}
