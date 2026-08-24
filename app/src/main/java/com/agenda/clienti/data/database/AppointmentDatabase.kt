package com.agenda.clienti.data.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import android.content.Context
import com.agenda.clienti.data.model.AppointmentEntity
import com.agenda.clienti.data.model.ClientEntity

@Database(
    entities = [AppointmentEntity::class, ClientEntity::class],
    version = 5,
    exportSchema = true
)
abstract class AppointmentDatabase : RoomDatabase() {
    abstract fun appointmentDao(): AppointmentDao
    abstract fun clientDao(): ClientDao

    companion object {
        @Volatile
        private var INSTANCE: AppointmentDatabase? = null

        /**
         * v4 -> v5: aggiunge le colonne per l'override del promemoria per singolo appuntamento.
         * Colonne senza clausola DEFAULT: le righe esistenti leggono NULL,
         * coerente con i tipi nullable dell'entity.
         */
        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE appointments ADD COLUMN reminderModeOverride TEXT")
                db.execSQL("ALTER TABLE appointments ADD COLUMN customFixedHour INTEGER")
                db.execSQL("ALTER TABLE appointments ADD COLUMN customFixedMinute INTEGER")
            }
        }

        fun getInstance(context: Context): AppointmentDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppointmentDatabase::class.java,
                    "appointment_database"
                )
                    // Preserva i dati reali degli utenti su v4+
                    .addMigrations(MIGRATION_4_5)
                    // Rete di sicurezza solo per schemi anteriori alla v4 (storia non ricostruibile)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
