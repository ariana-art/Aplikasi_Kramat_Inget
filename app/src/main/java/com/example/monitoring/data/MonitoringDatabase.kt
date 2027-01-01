package com.example.monitoring.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [MonitoringFormEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class MonitoringDatabase : RoomDatabase() {
    abstract fun monitoringFormDao(): MonitoringFormDao

    companion object {
        @Volatile
        private var INSTANCE: MonitoringDatabase? = null

        fun getInstance(context: Context): MonitoringDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonitoringDatabase::class.java,
                    "mon_pembiayaan.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
