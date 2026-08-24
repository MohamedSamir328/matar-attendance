package com.example.data.repository

import com.example.data.local.EmployeeDao
import com.example.data.local.LeaveRequestDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.*
import java.util.concurrent.TimeUnit

data class LeaveCalculationResult(
    val durationDays: Int,
    val remainingBalance: Int,
    val deductedDays: Int,
    val isExceedingBalance: Boolean
)

class LeaveRepository(
    private val leaveRequestDao: LeaveRequestDao,
    private val employeeDao: EmployeeDao,
    private val notificationDao: com.example.data.local.NotificationDao? = null
) {
    fun getRequestsForEmployee(employeeId: String): Flow<List<LeaveRequest>> =
        leaveRequestDao.getRequestsByEmployee(employeeId)

    fun getAllRequests(): Flow<List<LeaveRequest>> =
        leaveRequestDao.getAllRequests()

    fun getPendingRequests(): Flow<List<LeaveRequest>> =
        leaveRequestDao.getRequestsByStatus(LeaveStatus.PENDING)

    /**
     * Pure function to calculate duration and potential payroll deductions
     */
    fun calculateLeaveDaysAndDeductions(
        startDateStr: String,
        returnDateStr: String,
        leaveType: LeaveType,
        annualBalance: Int,
        casualBalance: Int
    ): LeaveCalculationResult {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH)
        val durationDays = try {
            val start = sdf.parse(startDateStr)
            val returnDate = sdf.parse(returnDateStr)
            if (start != null && returnDate != null && returnDate.after(start)) {
                val diffInMillis = returnDate.time - start.time
                val days = TimeUnit.MILLISECONDS.toDays(diffInMillis).toInt()
                if (days <= 0) 1 else days
            } else {
                1
            }
        } catch (e: Exception) {
            1
        }

        val availableBalance = when (leaveType) {
            LeaveType.ANNUAL -> annualBalance
            LeaveType.CASUAL -> casualBalance
            LeaveType.SICK -> 30
            LeaveType.UNPAID -> 0
            LeaveType.PERMISSION -> 8
        }

        val isExceeding = durationDays > availableBalance && leaveType != LeaveType.UNPAID
        val deductedDays = if (leaveType == LeaveType.UNPAID) {
            durationDays
        } else if (isExceeding) {
            durationDays - availableBalance
        } else {
            0
        }

        return LeaveCalculationResult(
            durationDays = durationDays,
            remainingBalance = availableBalance,
            deductedDays = deductedDays,
            isExceedingBalance = isExceeding
        )
    }

    suspend fun submitLeaveRequest(
        employee: Employee,
        leaveType: LeaveType,
        startDate: String,
        returnDate: String,
        reason: String
    ): LeaveRequest {
        val calc = calculateLeaveDaysAndDeductions(
            startDateStr = startDate,
            returnDateStr = returnDate,
            leaveType = leaveType,
            annualBalance = employee.annualBalance,
            casualBalance = employee.casualBalance
        )

        val request = LeaveRequest(
            employeeId = employee.id,
            employeeName = employee.fullName,
            department = employee.department,
            requestDate = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date()),
            leaveType = leaveType,
            startDate = startDate,
            returnDate = returnDate,
            durationDays = calc.durationDays,
            reason = reason,
            status = LeaveStatus.PENDING,
            deductedDays = calc.deductedDays
        )

        val id = leaveRequestDao.insertRequest(request)
        return request.copy(id = id)
    }

    suspend fun updateRequestStatus(
        requestId: Long,
        status: LeaveStatus,
        approverName: String,
        rejectionReason: String? = null
    ) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())
        leaveRequestDao.updateStatusWithReason(requestId, status, approverName, dateStr, rejectionReason)

        // Find request to send notification to employee
        val allRequests = leaveRequestDao.getAllRequests()
        // Send notification
        val req = allRequests.firstOrNull()?.find { it.id == requestId }
        if (req != null && notificationDao != null) {
            val title = if (status == LeaveStatus.APPROVED) "تمت الموافقة على طلب الإجازة" else "تم رفض طلب الإجازة"
            val msg = if (status == LeaveStatus.APPROVED) {
                "تمت الموافقة على طلب إجازتك (${req.leaveType.arabicName}) من $approverName."
            } else {
                "تم رفض طلب إجازتك (${req.leaveType.arabicName}) من $approverName. السبب: ${rejectionReason ?: "لم يذكر"}"
            }
            notificationDao.insertNotification(
                AppNotification(
                    recipientEmployeeId = req.employeeId,
                    title = title,
                    message = msg,
                    type = "LEAVE_STATUS"
                )
            )
        }
    }
}
