package com.example.data.repository

import com.example.data.local.EmployeeDao
import com.example.data.local.FraudLogDao
import com.example.data.model.Department
import com.example.data.model.Employee
import com.example.data.model.EmployeeRole
import com.example.data.model.FraudLog
import com.example.data.preferences.DevicePreferencesManager
import com.example.data.remote.SupabaseClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

import com.example.data.util.hashPasswordSha256

sealed class AuthResult {
    data class Success(val employee: Employee) : AuthResult()
    data class DeviceMismatchError(val boundDeviceId: String, val currentDeviceId: String) : AuthResult()
    data class InvalidCredentials(val message: String) : AuthResult()
    data class Error(val message: String) : AuthResult()
}

class AuthRepository(
    private val employeeDao: EmployeeDao,
    private val fraudLogDao: FraudLogDao,
    private val devicePrefs: DevicePreferencesManager
) {
    val loggedInEmpId: Flow<String?> = devicePrefs.loggedInEmpIdFlow

    fun getEmployeeFlow(id: String): Flow<Employee?> = employeeDao.getByIdFlow(id)

    suspend fun getCurrentEmployee(): Employee? {
        val id = loggedInEmpId.first() ?: return null
        return try {
            val remoteEmp = fetchEmployeeById(id)
            if (remoteEmp != null) {
                employeeDao.insert(remoteEmp)
                remoteEmp
            } else {
                employeeDao.getById(id)
            }
        } catch (e: Exception) {
            employeeDao.getById(id)
        }
    }

    suspend fun getInstallationId(): String {
        return devicePrefs.installationIdFlow.first()
    }

    suspend fun login(username: String, passwordInput: String): AuthResult {
        return try {
            val cleanUsername = username.trim()
            val employee = fetchEmployeeByUsername(cleanUsername)
                ?: return AuthResult.InvalidCredentials("اسم المستخدم غير موجود")

            val inputHash = hashPasswordSha256(passwordInput)
            val isValidPassword = employee.passwordHash == inputHash || employee.passwordHash == passwordInput

            if (!isValidPassword) {
                return AuthResult.InvalidCredentials("كلمة المرور غير صحيحة")
            }

            if (!employee.isActive) {
                return AuthResult.Error("هذا الحساب معطل. يرجى مراجعة إدارة الشئون الإدارية (HR)")
            }

            val currentDeviceId = devicePrefs.installationIdFlow.first()

            if (employee.boundDeviceId == null) {
                try {
                    updateRemoteBoundDevice(employee.id, currentDeviceId)
                } catch (_: Exception) {}
                val boundEmployee = employee.copy(boundDeviceId = currentDeviceId)
                employeeDao.insert(boundEmployee)
                devicePrefs.saveSession(employee.id)
                AuthResult.Success(boundEmployee)
            } else if (employee.boundDeviceId != currentDeviceId) {
                fraudLogDao.insertLog(
                    FraudLog(
                        employeeId = employee.id,
                        employeeName = employee.fullName,
                        eventType = "محاولة تسجيل دخول من جهاز غير مصرح به",
                        details = "الجهاز المسجل: ${employee.boundDeviceId} | الجهاز الحالي: $currentDeviceId",
                        deviceId = currentDeviceId
                    )
                )
                AuthResult.DeviceMismatchError(
                    boundDeviceId = employee.boundDeviceId,
                    currentDeviceId = currentDeviceId
                )
            } else {
                employeeDao.insert(employee)
                devicePrefs.saveSession(employee.id)
                AuthResult.Success(employee)
            }
        } catch (e: Exception) {
            AuthResult.Error("تعذر الاتصال بالخادم: ${e.localizedMessage ?: "تحقق من الإنترنت وإعدادات الاتصال"}")
        }
    }

    suspend fun logout() {
        devicePrefs.clearSession()
    }

    suspend fun unbindDevice(employeeId: String) {
        try {
            updateRemoteBoundDevice(employeeId, null)
        } catch (_: Exception) {}
        employeeDao.updateBoundDevice(employeeId, null)
    }

    private suspend fun fetchEmployeeByUsername(username: String): Employee? = withContext(Dispatchers.IO) {
        try {
            val url = "${SupabaseClient.restUrl}employees".toHttpUrl().newBuilder()
                .addQueryParameter("select", "*")
                .addQueryParameter("username", "eq.$username")
                .addQueryParameter("limit", "1")
                .build()

            val request = Request.Builder().url(url).get().build()
            SupabaseClient.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext employeeDao.getByUsername(username)
                }
                JSONArray(response.body?.string().orEmpty()).optJSONObject(0)?.toEmployee()
                    ?: employeeDao.getByUsername(username)
            }
        } catch (e: Exception) {
            employeeDao.getByUsername(username)
        }
    }

    private suspend fun fetchEmployeeById(id: String): Employee? = withContext(Dispatchers.IO) {
        try {
            val url = "${SupabaseClient.restUrl}employees".toHttpUrl().newBuilder()
                .addQueryParameter("select", "*")
                .addQueryParameter("id", "eq.$id")
                .addQueryParameter("limit", "1")
                .build()

            val request = Request.Builder().url(url).get().build()
            SupabaseClient.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext employeeDao.getById(id)
                JSONArray(response.body?.string().orEmpty()).optJSONObject(0)?.toEmployee()
                    ?: employeeDao.getById(id)
            }
        } catch (e: Exception) {
            employeeDao.getById(id)
        }
    }

    private suspend fun updateRemoteBoundDevice(employeeId: String, deviceId: String?) = withContext(Dispatchers.IO) {
        val url = "${SupabaseClient.restUrl}employees".toHttpUrl().newBuilder()
            .addQueryParameter("id", "eq.$employeeId")
            .build()
        val payload = JSONObject().apply {
            put("bound_device_id", deviceId ?: JSONObject.NULL)
        }
        val request = Request.Builder()
            .url(url)
            .patch(payload.toString().toRequestBody())
            .build()

        SupabaseClient.okHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("Supabase device update failed (${response.code})")
            }
        }
    }

    private fun JSONObject.toEmployee(): Employee {
        return Employee(
            id = getString("id"),
            fullName = getString("full_name"),
            username = getString("username"),
            passwordHash = getString("password_hash"),
            department = Department.fromName(getString("department")),
            role = EmployeeRole.valueOf(getString("role")),
            directManagerId = optNullableString("direct_manager_id"),
            hireDate = optString("hire_date", ""),
            boundDeviceId = optNullableString("bound_device_id"),
            isActive = optBoolean("is_active", true),
            annualBalance = optInt("annual_balance", 21),
            casualBalance = optInt("casual_balance", 7),
            hourlyRate = optDouble("hourly_rate", 50.0),
            overtimeMultiplier = optDouble("overtime_multiplier", 1.5)
        )
    }

    private fun JSONObject.optNullableString(name: String): String? {
        return if (isNull(name)) null else optString(name).takeIf { it.isNotBlank() }
    }
}
