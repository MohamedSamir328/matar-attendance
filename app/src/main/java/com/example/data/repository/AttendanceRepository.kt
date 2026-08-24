package com.example.data.repository

import com.example.data.local.AttendanceDao
import com.example.data.local.FraudLogDao
import com.example.data.local.GeofenceZoneDao
import com.example.data.local.WorkScheduleDao
import com.example.data.model.*
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.*

data class GeofenceCheckResult(
    val isWithinGeofence: Boolean,
    val nearestZoneName: String,
    val distanceMeters: Int,
    val allowedRadius: Int
)

data class ScheduleCheckResult(
    val isLocked: Boolean,
    val lateMinutes: Int,
    val deductionText: String,
    val deductionFraction: Float,
    val hasPendingUnlock: Boolean,
    val isUnlockedByHr: Boolean
)

class AttendanceRepository(
    private val attendanceDao: AttendanceDao,
    private val zoneDao: GeofenceZoneDao,
    private val fraudLogDao: FraudLogDao,
    private val workScheduleDao: WorkScheduleDao? = null
) {
    fun getLogsForEmployee(employeeId: String): Flow<List<AttendanceLog>> =
        attendanceDao.getLogsByEmployee(employeeId)

    fun getLastLogFlow(employeeId: String): Flow<AttendanceLog?> =
        attendanceDao.getLastLogFlow(employeeId)

    fun getAllLogs(): Flow<List<AttendanceLog>> =
        attendanceDao.getAllLogs()

    suspend fun getGeofenceZones(): List<GeofenceZone> =
        zoneDao.getAllZonesList()

    fun getWorkScheduleConfig(): Flow<WorkScheduleConfig?> =
        workScheduleDao?.getConfigFlow() ?: kotlinx.coroutines.flow.flowOf(null)

    suspend fun saveWorkScheduleConfig(config: WorkScheduleConfig) {
        workScheduleDao?.insertOrUpdateConfig(config)
    }

    suspend fun evaluateScheduleStatus(employeeId: String): ScheduleCheckResult {
        val config = workScheduleDao?.getConfig() ?: WorkScheduleConfig()
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())

        val (startHour, startMinute) = try {
            val parts = config.startTime.split(":")
            Pair(parts[0].toInt(), parts[1].toInt())
        } catch (e: Exception) {
            Pair(8, 30)
        }

        val cal = Calendar.getInstance()
        val startCal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, startHour)
            set(Calendar.MINUTE, startMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val diffMillis = cal.timeInMillis - startCal.timeInMillis
        val lateMinutes = if (diffMillis > 0) (diffMillis / (60 * 1000)).toInt() else 0

        val approvedUnlock = workScheduleDao?.getApprovedUnlockForToday(employeeId, todayStr)
        val pendingUnlock = workScheduleDao?.getPendingUnlockForToday(employeeId, todayStr)

        val isUnlockedByHr = approvedUnlock != null
        val hasPendingUnlock = pendingUnlock != null

        val isLocked = lateMinutes > config.cutoffMinutes && !isUnlockedByHr

        // Determine Deduction Tier
        val (deductionText, deductionFraction) = when {
            lateMinutes <= config.gracePeriodMinutes -> Pair("حضور في الموعد (ضمن فترة السماح)", 0f)
            lateMinutes <= config.tier1LateMinutes -> Pair("تأخير $lateMinutes دقيقة - خصم ربع يوم (0.25)", 0.25f)
            lateMinutes <= config.tier2LateMinutes -> Pair("تأخير $lateMinutes دقيقة - خصم نصف يوم (0.50)", 0.50f)
            else -> Pair("تأخير كبير $lateMinutes دقيقة - خصم يوم كامل (1.0)", config.tier3DeductionFraction)
        }

        return ScheduleCheckResult(
            isLocked = isLocked,
            lateMinutes = lateMinutes,
            deductionText = deductionText,
            deductionFraction = deductionFraction,
            hasPendingUnlock = hasPendingUnlock,
            isUnlockedByHr = isUnlockedByHr
        )
    }

    suspend fun submitUnlockRequest(
        employeeId: String,
        employeeName: String,
        department: Department,
        reason: String
    ): Long {
        val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.ENGLISH).format(Date())
        val req = AttendanceUnlockRequest(
            employeeId = employeeId,
            employeeName = employeeName,
            department = department,
            requestDate = todayStr,
            reason = reason,
            status = LeaveStatus.PENDING
        )
        return workScheduleDao?.insertUnlockRequest(req) ?: 0L
    }

    fun getAllUnlockRequests(): Flow<List<AttendanceUnlockRequest>> =
        workScheduleDao?.getAllUnlockRequests() ?: kotlinx.coroutines.flow.flowOf(emptyList())

    suspend fun updateUnlockStatus(requestId: Long, status: LeaveStatus, approverName: String) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.ENGLISH).format(Date())
        workScheduleDao?.updateUnlockStatus(requestId, status, approverName, dateStr)
    }

    suspend fun recordAttendance(
        employeeId: String,
        employeeName: String,
        type: AttendanceType,
        lat: Double,
        lng: Double,
        currentDeviceId: String,
        boundDeviceId: String?
    ): Pair<Boolean, AttendanceLog> {
        val zones = zoneDao.getAllZonesList()
        val checkResult = checkGeofence(lat, lng, zones)

        // Schedule check for CHECK_IN
        val scheduleResult = if (type == AttendanceType.CHECK_IN) {
            evaluateScheduleStatus(employeeId)
        } else {
            ScheduleCheckResult(
                isLocked = false,
                lateMinutes = 0,
                deductionText = "انصراف عادي",
                deductionFraction = 0f,
                hasPendingUnlock = false,
                isUnlockedByHr = false
            )
        }

        // Device integrity check
        if (boundDeviceId != null && boundDeviceId != currentDeviceId) {
            fraudLogDao.insertLog(
                FraudLog(
                    employeeId = employeeId,
                    employeeName = employeeName,
                    eventType = "تزوير بصمة/جهاز غير مطابق أثناء الحضور",
                    details = "محاولة تسجيل $type من جهاز غريب: $currentDeviceId",
                    deviceId = currentDeviceId
                )
            )
        }

        val log = AttendanceLog(
            employeeId = employeeId,
            type = type,
            timestamp = System.currentTimeMillis(),
            lat = lat,
            lng = lng,
            isWithinGeofence = checkResult.isWithinGeofence,
            zoneName = checkResult.nearestZoneName,
            distanceMeters = checkResult.distanceMeters,
            lateMinutes = scheduleResult.lateMinutes,
            deductionText = scheduleResult.deductionText,
            deductionFraction = scheduleResult.deductionFraction
        )

        val logId = attendanceDao.insertLog(log)
        return Pair(checkResult.isWithinGeofence, log.copy(id = logId))
    }

    /**
     * Pure function to calculate distance and verify if user is inside any active zone
     */
    fun checkGeofence(
        lat: Double,
        lng: Double,
        zones: List<GeofenceZone>,
        isFieldRole: Boolean = false,
        department: com.example.data.model.Department? = null
    ): GeofenceCheckResult {
        if (zones.isEmpty()) {
            return GeofenceCheckResult(true, "الموقع الميداني العام", 0, 500)
        }

        // Filter applicable zones:
        // For field roles (engineers, technicians, supervisors in Installations/Maintenance/Sales):
        // All zones (HQ, department base, project sites) are valid.
        // For office roles: HQ or zones assigned to their department.
        val applicableZones = if (isFieldRole || department == null) {
            zones
        } else {
            val filtered = zones.filter { zone ->
                zone.assignedDepartment == null || zone.assignedDepartment == department || zone.isProjectSite
            }
            filtered.ifEmpty { zones }
        }

        var minDistance = Double.MAX_VALUE
        var nearestZone: GeofenceZone = applicableZones.first()

        for (zone in applicableZones) {
            val dist = calculateHaversineDistance(lat, lng, zone.centerLat, zone.centerLng)
            if (dist < minDistance) {
                minDistance = dist
                nearestZone = zone
            }
        }

        val distanceInt = minDistance.roundToInt()
        val isWithin = distanceInt <= nearestZone.radiusMeters

        return GeofenceCheckResult(
            isWithinGeofence = isWithin,
            nearestZoneName = nearestZone.name,
            distanceMeters = distanceInt,
            allowedRadius = nearestZone.radiusMeters
        )
    }

    /**
     * Haversine formula to compute distance in meters between two lat/lng coordinates
     */
    fun calculateDistanceMeters(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double = calculateHaversineDistance(lat1, lon1, lat2, lon2)

    private fun calculateHaversineDistance(
        lat1: Double, lon1: Double,
        lat2: Double, lon2: Double
    ): Double {
        val r = 6371000.0 // Earth radius in meters
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
