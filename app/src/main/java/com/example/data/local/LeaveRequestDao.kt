package com.example.data.local

import androidx.room.*
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface LeaveRequestDao {
    @Query("SELECT * FROM leave_requests WHERE employeeId = :employeeId ORDER BY id DESC")
    fun getRequestsByEmployee(employeeId: String): Flow<List<LeaveRequest>>

    @Query("SELECT * FROM leave_requests WHERE status = :status ORDER BY id DESC")
    fun getRequestsByStatus(status: LeaveStatus): Flow<List<LeaveRequest>>

    @Query("SELECT * FROM leave_requests ORDER BY id DESC")
    fun getAllRequests(): Flow<List<LeaveRequest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRequest(request: LeaveRequest): Long

    @Query("UPDATE leave_requests SET status = :status, approvedBy = :approvedBy, decidedAt = :decidedAt WHERE id = :requestId")
    suspend fun updateStatus(requestId: Long, status: LeaveStatus, approvedBy: String, decidedAt: String)

    @Query("UPDATE leave_requests SET status = :status, approvedBy = :approvedBy, decidedAt = :decidedAt, rejectionReason = :rejectionReason WHERE id = :requestId")
    suspend fun updateStatusWithReason(requestId: Long, status: LeaveStatus, approvedBy: String, decidedAt: String, rejectionReason: String?)
}
