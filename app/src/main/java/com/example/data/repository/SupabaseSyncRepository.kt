package com.example.data.repository

import com.example.data.local.AttendanceDao
import com.example.data.local.EmployeeDao
import com.example.data.local.GeofenceZoneDao
import com.example.data.local.LeaveRequestDao
import com.example.data.model.SyncStatus
import com.example.data.remote.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

sealed interface SyncResult {
    data object Idle : SyncResult
    data object Syncing : SyncResult
    data class Success(val message: String) : SyncResult
    data class Error(val message: String) : SyncResult
}

class SupabaseSyncRepository(
    private val attendanceDao: AttendanceDao,
    private val leaveRequestDao: LeaveRequestDao,
    private val employeeDao: EmployeeDao,
    private val zoneDao: GeofenceZoneDao
) {
    suspend fun recordAttendanceRpc(
        employeeId: String,
        type: String,
        lat: Double,
        lng: Double,
        deviceId: String
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val jsonMedia = "application/json; charset=utf-8".toMediaType()
            val payload = JSONObject().apply {
                put("p_employee_id", employeeId)
                put("p_type", type)
                put("p_lat", lat)
                put("p_lng", lng)
                put("p_device_id", deviceId)
            }
            val request = Request.Builder()
                .url("${SupabaseClient.restUrl}rpc/record_attendance")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            SupabaseClient.okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    Pair(true, bodyStr)
                } else {
                    Pair(false, "Server RPC Error (${response.code}): $bodyStr")
                }
            }
        } catch (e: Exception) {
            Pair(false, "RPC Exception: ${e.localizedMessage}")
        }
    }

    suspend fun approveLeaveRpc(
        requestId: Long,
        approverId: String,
        decision: String,
        rejectionReason: String = ""
    ): Pair<Boolean, String> = withContext(Dispatchers.IO) {
        try {
            val jsonMedia = "application/json; charset=utf-8".toMediaType()
            val payload = JSONObject().apply {
                put("p_request_id", requestId)
                put("p_approver_id", approverId)
                put("p_decision", decision)
                put("p_rejection_reason", rejectionReason)
            }
            val request = Request.Builder()
                .url("${SupabaseClient.restUrl}rpc/approve_leave_request")
                .post(payload.toString().toRequestBody(jsonMedia))
                .build()

            SupabaseClient.okHttpClient.newCall(request).execute().use { response ->
                val bodyStr = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    Pair(true, bodyStr)
                } else {
                    Pair(false, "Server RPC Error (${response.code}): $bodyStr")
                }
            }
        } catch (e: Exception) {
            Pair(false, "RPC Exception: ${e.localizedMessage}")
        }
    }

    suspend fun syncAll(): SyncResult = withContext(Dispatchers.IO) {
        try {
            val jsonMedia = "application/json; charset=utf-8".toMediaType()

            val employeeCount = upsertTable("employees", buildEmployeesPayload(), jsonMedia)
            val zoneCount = upsertTable("geofence_zones", buildZonesPayload(), jsonMedia)
            val attendanceCount = upsertTable("attendance_logs", buildAttendancePayload(), jsonMedia)
            val leaveCount = upsertTable("leave_requests", buildLeaveRequestsPayload(), jsonMedia)

            SyncResult.Success(
                "تمت مزامنة Supabase: $employeeCount موظف، $zoneCount نطاق، $attendanceCount سجل حضور، $leaveCount طلب إجازة"
            )
        } catch (e: Exception) {
            SyncResult.Error("فشلت المزامنة مع Supabase: ${e.localizedMessage ?: "تأكد من الاتصال بالإنترنت"}")
        }
    }

    private suspend fun buildEmployeesPayload(): JSONArray {
        val array = JSONArray()
        employeeDao.getAllEmployees().first().forEach { employee ->
            array.put(JSONObject().apply {
                put("id", employee.id)
                put("full_name", employee.fullName)
                put("username", employee.username)
                put("password_hash", employee.passwordHash)
                put("department", employee.department.name)
                put("role", employee.role.name)
                putNullable("direct_manager_id", employee.directManagerId)
                put("hire_date", employee.hireDate)
                putNullable("bound_device_id", employee.boundDeviceId)
                put("annual_balance", employee.annualBalance)
                put("casual_balance", employee.casualBalance)
                put("is_active", employee.isActive)
            })
        }
        return array
    }

    private suspend fun buildZonesPayload(): JSONArray {
        val array = JSONArray()
        zoneDao.getAllZonesList().forEach { zone ->
            array.put(JSONObject().apply {
                put("id", zone.id)
                put("name", zone.name)
                put("center_lat", zone.centerLat)
                put("center_lng", zone.centerLng)
                put("radius_meters", zone.radiusMeters)
                putNullable("assigned_department", zone.assignedDepartment?.name)
                put("is_project_site", zone.isProjectSite)
            })
        }
        return array
    }

    private suspend fun buildAttendancePayload(): JSONArray {
        val array = JSONArray()
        attendanceDao.getAllLogs().first().forEach { log ->
            array.put(JSONObject().apply {
                put("id", log.id)
                put("employee_id", log.employeeId)
                put("type", log.type.name)
                put("timestamp", log.timestamp)
                put("lat", log.lat)
                put("lng", log.lng)
                put("is_within_geofence", log.isWithinGeofence)
                put("distance_meters", log.distanceMeters)
                put("zone_name", log.zoneName)
                put("sync_status", SyncStatus.SYNCED.name)
            })
        }
        return array
    }

    private suspend fun buildLeaveRequestsPayload(): JSONArray {
        val array = JSONArray()
        leaveRequestDao.getAllRequests().first().forEach { request ->
            array.put(JSONObject().apply {
                put("id", request.id)
                put("employee_id", request.employeeId)
                put("employee_name", request.employeeName)
                put("leave_type", request.leaveType.name)
                put("start_date", request.startDate)
                put("end_date", request.returnDate)       // mapped to return_date in local model
                put("working_days_count", request.durationDays)
                put("reason", request.reason)
                put("status", request.status.name)
                putNullable("approved_by", request.approvedBy)
                putNullable("decided_at", request.decidedAt)
                put("deducted_days", request.deductedDays)
                putNullable("rejection_reason", request.rejectionReason)
            })
        }
        return array
    }


    private suspend fun upsertTable(tableName: String, payload: JSONArray, jsonMedia: MediaType): Int = withContext(Dispatchers.IO) {
        if (payload.length() == 0) return@withContext 0

        val request = Request.Builder()
            .url("${SupabaseClient.restUrl}$tableName?on_conflict=id")
            .header("Prefer", "resolution=merge-duplicates,return=minimal")
            .post(payload.toString().toRequestBody(jsonMedia))
            .build()

        SupabaseClient.okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                val body = response.body?.string().orEmpty()
                // Parse Supabase error message if available
                val errorMsg = try {
                    JSONObject(body).optString("message", body)
                } catch (e: Exception) { body }
                throw IllegalStateException("فشل رفع جدول $tableName (${response.code}): $errorMsg")
            }
        }

        payload.length()
    }

    private fun JSONObject.putNullable(name: String, value: String?) {
        put(name, value ?: JSONObject.NULL)
    }

    private fun Long.toIsoTimestamp(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("UTC")
        return formatter.format(Date(this))
    }
}
