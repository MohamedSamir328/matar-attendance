package com.example.data.local

import androidx.room.*
import com.example.data.model.FraudLog
import com.example.data.model.GeofenceZone
import kotlinx.coroutines.flow.Flow

@Dao
interface FraudLogDao {
    @Query("SELECT * FROM fraud_logs WHERE employeeId = :employeeId ORDER BY timestamp DESC")
    fun getLogsByEmployee(employeeId: String): Flow<List<FraudLog>>

    @Query("SELECT * FROM fraud_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<FraudLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: FraudLog)
}

@Dao
interface GeofenceZoneDao {
    @Query("SELECT * FROM geofence_zones")
    fun getAllZones(): Flow<List<GeofenceZone>>

    @Query("SELECT * FROM geofence_zones")
    suspend fun getAllZonesList(): List<GeofenceZone>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(zones: List<GeofenceZone>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertZone(zone: GeofenceZone)

    @Query("DELETE FROM geofence_zones WHERE id = :id")
    suspend fun deleteZoneById(id: String)
}
