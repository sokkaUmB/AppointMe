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
    version = 8,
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

        /**
         * v5 -> v6: aggiunge il flag di tracciamento dell'SMS di conferma
         * immediata con link calendario. NOT NULL con default 0 (false).
         */
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE appointments ADD COLUMN confirmationSmsSent INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE appointments ADD COLUMN reminderSentAt INTEGER DEFAULT NULL")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE appointments ADD COLUMN earlyReminderEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE appointments ADD COLUMN earlyReminderDate INTEGER DEFAULT NULL")
                db.execSQL("ALTER TABLE appointments ADD COLUMN earlyReminderSent INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE appointments ADD COLUMN earlyReminderSentAt INTEGER DEFAULT NULL")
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
                    .addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                    // Rete di sicurezza solo per schemi anteriori alla v4 (storia non ricostruibile)
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
