package com.agenda.clienti

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.agenda.clienti.backup.BackupManager
import com.agenda.clienti.data.database.AppointmentDatabase
import com.agenda.clienti.data.model.AppointmentEntity
import com.agenda.clienti.data.model.ClientEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BackupManagerRoundtripTest {

    private lateinit var context: Context
    private lateinit var db: AppointmentDatabase
    private lateinit var backupManager: BackupManager

    private val testClientId = "test-backup-client"
    private val testAppointmentId = "test-backup-appointment"

    @Before
    fun setup() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
        db = AppointmentDatabase.getInstance(context)
        backupManager = BackupManager(context)

        // Clean slate
        runBlocking {
            db.appointmentDao().deleteAll()
            db.clientDao().deleteAll()
        }
    }

    @After
    fun cleanup() {
        runBlocking {
            db.appointmentDao().deleteAll()
            db.clientDao().deleteAll()
        }
        // Delete test backup file
        context.getExternalFilesDir(null)
            ?.listFiles { f -> f.name.startsWith("agenda_backup_") }
            ?.forEach { it.delete() }
    }

    @Test
    fun roundtrip_export_import_preserves_data() = runBlocking {
        // 1. Insert known data
        val client = ClientEntity(
            id = testClientId,
            name = "Test Backup",
            phone = "3331112222",
            smsName = "TestB"
        )
        val appointment = AppointmentEntity(
            id = testAppointmentId,
            title = "Test Appointment",
            clientName = "Test Backup",
            clientSmsName = "TestB",
            clientPhone = "3331112222",
            dataOra = 1758900000000L, // 2025-09-27 15:00
            reminderSent = false,
            confirmationSmsSent = false,
            reminderMinutesBefore = 60
        )

        db.clientDao().insert(client)
        db.appointmentDao().insert(appointment)

        // Verify inserted
        val clientsBefore = db.clientDao().getAll().first()
        val appointmentsBefore = db.appointmentDao().getAll().first()
        assertEquals(1, clientsBefore.size)
        assertEquals(1, appointmentsBefore.size)

        // 2. Export
        val result = backupManager.exportData()
        assertTrue("Export should succeed", result.isSuccess)
        val file = result.getOrNull()!!
        assertTrue("Backup file should exist", file.exists())

        // 3. Clear DB
        db.appointmentDao().deleteAll()
        db.clientDao().deleteAll()
        assertEquals(0, db.clientDao().getAll().first().size)
        assertEquals(0, db.appointmentDao().getAll().first().size)

        // 4. Import
        val importResult = backupManager.importData(file)
        assertTrue("Import should succeed", importResult.isSuccess)

        // 5. Verify restored data
        val clientsAfter = db.clientDao().getAll().first()
        val appointmentsAfter = db.appointmentDao().getAll().first()

        assertEquals("Client count restored", 1, clientsAfter.size)
        assertEquals("Appointment count restored", 1, appointmentsAfter.size)

        val restoredClient = clientsAfter.first()
        assertEquals(testClientId, restoredClient.id)
        assertEquals("Test Backup", restoredClient.name)
        assertEquals("3331112222", restoredClient.phone)

        val restoredAppointment = appointmentsAfter.first()
        assertEquals(testAppointmentId, restoredAppointment.id)
        assertEquals("Test Appointment", restoredAppointment.title)
        assertEquals(1758900000000L, restoredAppointment.dataOra)
        assertEquals(false, restoredAppointment.reminderSent)
    }
}
