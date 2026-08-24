package com.example.data.local

import androidx.room.*
import com.example.data.model.AttendanceUnlockRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.WorkScheduleConfig
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkScheduleDao {
    @Query("SELECT * FROM work_schedules WHERE id = 1")
    fun getConfigFlow(): Flow<WorkScheduleConfig?>

    @Query("SELECT * FROM work_schedules WHERE id = 1")
    suspend fun getConfig(): WorkScheduleConfig?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateConfig(config: WorkScheduleConfig)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnlockRequest(request: AttendanceUnlockRequest): Long

    @Query("SELECT * FROM unlock_requests WHERE employeeId = :employeeId ORDER BY timestamp DESC")
    fun getUnlockRequestsForEmployee(employeeId: String): Flow<List<AttendanceUnlockRequest>>

    @Query("SELECT * FROM unlock_requests WHERE employeeId = :employeeId AND requestDate = :date AND status = 'APPROVED' LIMIT 1")
    suspend fun getApprovedUnlockForToday(employeeId: String, date: String): AttendanceUnlockRequest?

    @Query("SELECT * FROM unlock_requests WHERE employeeId = :employeeId AND requestDate = :date AND status = 'PENDING' LIMIT 1")
    suspend fun getPendingUnlockForToday(employeeId: String, date: String): AttendanceUnlockRequest?

    @Query("SELECT * FROM unlock_requests ORDER BY timestamp DESC")
    fun getAllUnlockRequests(): Flow<List<AttendanceUnlockRequest>>

    @Query("UPDATE unlock_requests SET status = :status, approvedBy = :approvedBy, decidedAt = :decidedAt WHERE id = :requestId")
    suspend fun updateUnlockStatus(requestId: Long, status: LeaveStatus, approvedBy: String, decidedAt: String)
}
