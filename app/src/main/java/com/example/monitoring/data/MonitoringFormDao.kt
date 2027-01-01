package com.example.monitoring.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MonitoringFormDao {
    @Query("SELECT * FROM monitoring_forms ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MonitoringFormEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MonitoringFormEntity): Long

    @Query("DELETE FROM monitoring_forms WHERE id = :id")
    suspend fun deleteById(id: Long)
}
