package com.example.data.local

import androidx.room.*
import com.example.data.model.AttendanceLog
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance_logs WHERE employeeId = :employeeId ORDER BY timestamp DESC")
    fun getLogsByEmployee(employeeId: String): Flow<List<AttendanceLog>>

    @Query("SELECT * FROM attendance_logs WHERE employeeId = :employeeId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastLog(employeeId: String): AttendanceLog?

    @Query("SELECT * FROM attendance_logs WHERE employeeId = :employeeId ORDER BY timestamp DESC LIMIT 1")
    fun getLastLogFlow(employeeId: String): Flow<AttendanceLog?>

    @Query("SELECT * FROM attendance_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<AttendanceLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AttendanceLog): Long

    @Query("SELECT COUNT(*) FROM attendance_logs WHERE employeeId = :employeeId")
    suspend fun getCountByEmployee(employeeId: String): Int
}
