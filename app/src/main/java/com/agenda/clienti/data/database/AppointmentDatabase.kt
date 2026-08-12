package com.agenda.clienti.data.database

import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import android.content.Context
import com.agenda.clienti.data.model.AppointmentEntity
import com.agenda.clienti.data.model.ClientEntity

@Database(
    entities = [AppointmentEntity::class, ClientEntity::class],
    version = 4,
    exportSchema = false
)
abstract class AppointmentDatabase : RoomDatabase() {
    abstract fun appointmentDao(): AppointmentDao
    abstract fun clientDao(): ClientDao

    companion object {
        @Volatile
        private var INSTANCE: AppointmentDatabase? = null

        fun getInstance(context: Context): AppointmentDatabase {
            return INSTANCE ?: synchronized(this) {
                var instance = INSTANCE
                if (instance == null) {
                    try {
                        instance = Room.databaseBuilder(
                            context.applicationContext,
                            AppointmentDatabase::class.java,
                            "appointment_database"
                        )
                        .fallbackToDestructiveMigration()
                        .build()
                    } catch (e: Exception) {
                        android.util.Log.e("AppointmentDatabase", "Errore creazione DB, tentativo ricreazione", e)
                        context.deleteDatabase("appointment_database")
                        instance = Room.databaseBuilder(
                            context.applicationContext,
                            AppointmentDatabase::class.java,
                            "appointment_database"
                        )
                        .fallbackToDestructiveMigration()
                        .build()
                    }
                    INSTANCE = instance
                }
                instance!!
            }
        }
    }
}
