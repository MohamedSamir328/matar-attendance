package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.AttendanceLog
import com.example.data.model.AttendanceType
import com.example.data.model.Employee
import com.example.data.repository.AttendanceRepository
import com.example.data.repository.AuthRepository
import com.example.ui.components.DeviceLocation
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface AttendanceUiState {
    data object Idle : AttendanceUiState
    data object ProcessingLocation : AttendanceUiState
    data class Success(
        val type: AttendanceType,
        val zoneName: String,
        val timestamp: Long,
        val deductionText: String = "حضور في الموعد"
    ) : AttendanceUiState
    data class OutsideGeofenceBlocked(
        val distanceMeters: Int,
        val allowedRadius: Int,
        val nearestZoneName: String
    ) : AttendanceUiState
    data class CheckInLockedLate(
        val lateMinutes: Int,
        val hasPendingUnlock: Boolean
    ) : AttendanceUiState
    data class Error(val message: String) : AttendanceUiState
}

class MainViewModel(
    private val attendanceRepository: AttendanceRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _attendanceState = MutableStateFlow<AttendanceUiState>(AttendanceUiState.Idle)
    val attendanceState: StateFlow<AttendanceUiState> = _attendanceState.asStateFlow()

    private val _lastLog = MutableStateFlow<AttendanceLog?>(null)
    val lastLog: StateFlow<AttendanceLog?> = _lastLog.asStateFlow()

    fun observeEmployeeAttendance(employeeId: String) {
        viewModelScope.launch {
            attendanceRepository.getLastLogFlow(employeeId).collect { log ->
                _lastLog.value = log
            }
        }
    }

    fun getLogsForEmployee(employeeId: String): Flow<List<AttendanceLog>> {
        return attendanceRepository.getLogsForEmployee(employeeId)
    }

    fun performClockAction(
        employee: Employee,
        location: DeviceLocation,
        isBiometricVerified: Boolean
    ) {
        if (!isBiometricVerified) {
            _attendanceState.value = AttendanceUiState.Error("يلزم تأكيد البصمة لإتمام عملية الحضور/الانصراف")
            return
        }

        viewModelScope.launch {
            _attendanceState.value = AttendanceUiState.ProcessingLocation

            val currentDeviceId = authRepository.getInstallationId()
            val zones = attendanceRepository.getGeofenceZones()
            val checkResult = attendanceRepository.checkGeofence(
                lat = location.latitude,
                lng = location.longitude,
                zones = zones,
                isFieldRole = employee.role.isFieldRole,
                department = employee.department
            )

            // Geofence Enforcement: Block check-in if outside radius
            if (!checkResult.isWithinGeofence) {
                _attendanceState.value = AttendanceUiState.OutsideGeofenceBlocked(
                    distanceMeters = checkResult.distanceMeters,
                    allowedRadius = checkResult.allowedRadius,
                    nearestZoneName = checkResult.nearestZoneName
                )
                return@launch
            }

            // Determine next action type automatically
            val nextType = if (_lastLog.value?.type == AttendanceType.CHECK_IN) {
                AttendanceType.CHECK_OUT
            } else {
                AttendanceType.CHECK_IN
            }

            // If CHECK_IN, evaluate schedule lock
            if (nextType == AttendanceType.CHECK_IN) {
                val scheduleStatus = attendanceRepository.evaluateScheduleStatus(employee.id)
                if (scheduleStatus.isLocked) {
                    _attendanceState.value = AttendanceUiState.CheckInLockedLate(
                        lateMinutes = scheduleStatus.lateMinutes,
                        hasPendingUnlock = scheduleStatus.hasPendingUnlock
                    )
                    return@launch
                }
            }

            val (_, log) = attendanceRepository.recordAttendance(
                employeeId = employee.id,
                employeeName = employee.fullName,
                type = nextType,
                lat = location.latitude,
                lng = location.longitude,
                currentDeviceId = currentDeviceId,
                boundDeviceId = employee.boundDeviceId
            )

            _attendanceState.value = AttendanceUiState.Success(
                type = nextType,
                zoneName = log.zoneName,
                timestamp = log.timestamp,
                deductionText = log.deductionText
            )
        }
    }

    fun requestLateUnlock(employee: Employee, reason: String) {
        viewModelScope.launch {
            attendanceRepository.submitUnlockRequest(
                employeeId = employee.id,
                employeeName = employee.fullName,
                department = employee.department,
                reason = reason
            )
            _attendanceState.value = AttendanceUiState.Error("تم إرسال طلب فتح تسجيل اليوم إلى الشؤون الإدارية بنجاح 📩")
        }
    }

    fun resetAttendanceState() {
        _attendanceState.value = AttendanceUiState.Idle
    }

    class Factory(
        private val attendanceRepository: AttendanceRepository,
        private val authRepository: AuthRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(attendanceRepository, authRepository) as T
        }
    }
}
