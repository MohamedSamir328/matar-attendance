package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import java.util.Date

@Entity(tableName = "employees")
data class Employee(
    @PrimaryKey val id: String,
    val fullName: String,
    val username: String,
    val passwordHash: String,
    val department: Department,
    val role: EmployeeRole,
    val directManagerId: String?,
    val hireDate: String,
    val boundDeviceId: String?,
    val isActive: Boolean = true,
    val annualBalance: Int = 21,
    val casualBalance: Int = 7,
    val hourlyRate: Double = 50.0,
    val overtimeMultiplier: Double = 1.5,
    val phoneNumber: String = "",
    val email: String = "",
    val deviceFcmToken: String? = null
)

@Entity(tableName = "attendance_logs")
data class AttendanceLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val type: AttendanceType,
    val timestamp: Long = System.currentTimeMillis(),
    val lat: Double,
    val lng: Double,
    val isWithinGeofence: Boolean,
    val zoneName: String = "غير محدد",
    val distanceMeters: Int = 0,
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val lateMinutes: Int = 0,
    val deductionText: String = "حضور في الموعد",
    val deductionFraction: Float = 0f,
    val regularHours: Double = 8.0,
    val overtimeHours: Double = 0.0,
    val costAmount: Double = 400.0
)

@Entity(tableName = "breaks")
data class BreakLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val attendanceLogId: Long,
    val employeeId: String,
    val breakStart: Long = System.currentTimeMillis(),
    val breakEnd: Long? = null,
    val breakType: String = "استراحة عامة"
)

@Entity(tableName = "audit_logs")
data class AuditLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityType: String,
    val entityId: String,
    val action: String,
    val performedBy: String,
    val oldValue: String? = null,
    val newValue: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "work_schedules")
data class WorkScheduleConfig(
    @PrimaryKey val id: Int = 1,
    val startTime: String = "08:30", // HH:mm
    val endTime: String = "16:30",   // HH:mm
    val gracePeriodMinutes: Int = 15,
    val cutoffMinutes: Int = 120,    // minutes after start time before locking
    val tier1LateMinutes: Int = 60,  // 15-60 mins => 0.25 day deduction
    val tier2LateMinutes: Int = 120, // 60-120 mins => 0.50 day deduction
    val tier3DeductionFraction: Float = 1.0f // 120+ mins => 1.0 day deduction
)

@Entity(tableName = "unlock_requests")
data class AttendanceUnlockRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val employeeName: String,
    val department: Department,
    val requestDate: String, // yyyy-MM-dd
    val reason: String,
    val status: LeaveStatus = LeaveStatus.PENDING,
    val approvedBy: String? = null,
    val decidedAt: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "leave_requests")
data class LeaveRequest(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val employeeName: String,
    val department: Department,
    val requestDate: String,
    val leaveType: LeaveType,
    val startDate: String,
    val returnDate: String,
    val durationDays: Int,
    val reason: String = "",
    val status: LeaveStatus = LeaveStatus.PENDING,
    val approvedBy: String? = null,
    val decidedAt: String? = null,
    val deductedDays: Int = 0,
    val rejectionReason: String? = null
)

@Entity(tableName = "notifications")
data class AppNotification(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val recipientEmployeeId: String,
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val type: String = "GENERAL"
)

@Entity(tableName = "fraud_logs")
data class FraudLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val employeeId: String,
    val employeeName: String,
    val eventType: String,
    val timestamp: Long = System.currentTimeMillis(),
    val details: String,
    val deviceId: String
)

@Entity(tableName = "geofence_zones")
data class GeofenceZone(
    @PrimaryKey val id: String,
    val name: String,
    val centerLat: Double,
    val centerLng: Double,
    val radiusMeters: Int,
    val assignedDepartment: Department? = null,
    val isProjectSite: Boolean = false
)

class DatabaseConverters {
    @TypeConverter
    fun fromDepartment(department: Department): String = department.name

    @TypeConverter
    fun toDepartment(value: String): Department = Department.fromName(value)

    @TypeConverter
    fun fromRole(role: EmployeeRole): String = role.name

    @TypeConverter
    fun toRole(value: String): EmployeeRole = try {
        EmployeeRole.valueOf(value)
    } catch (e: Exception) {
        EmployeeRole.INSTALLATION_TECHNICIAN
    }

    @TypeConverter
    fun fromLeaveType(leaveType: LeaveType): String = leaveType.name

    @TypeConverter
    fun toLeaveType(value: String): LeaveType = LeaveType.fromString(value)

    @TypeConverter
    fun fromLeaveStatus(leaveStatus: LeaveStatus): String = leaveStatus.name

    @TypeConverter
    fun toLeaveStatus(value: String): LeaveStatus = try {
        LeaveStatus.valueOf(value)
    } catch (e: Exception) {
        LeaveStatus.PENDING
    }

    @TypeConverter
    fun fromAttendanceType(type: AttendanceType): String = type.name

    @TypeConverter
    fun toAttendanceType(value: String): AttendanceType = try {
        AttendanceType.valueOf(value)
    } catch (e: Exception) {
        AttendanceType.CHECK_IN
    }

    @TypeConverter
    fun fromSyncStatus(status: SyncStatus): String = status.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = try {
        SyncStatus.valueOf(value)
    } catch (e: Exception) {
        SyncStatus.SYNCED
    }
}
