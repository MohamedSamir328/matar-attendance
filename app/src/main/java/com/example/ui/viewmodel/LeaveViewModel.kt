package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.*
import com.example.data.repository.LeaveCalculationResult
import com.example.data.repository.LeaveRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

sealed interface LeaveSubmitState {
    data object Idle : LeaveSubmitState
    data object Submitting : LeaveSubmitState
    data class Success(val request: LeaveRequest) : LeaveSubmitState
    data class Error(val message: String) : LeaveSubmitState
}

class LeaveViewModel(private val leaveRepository: LeaveRepository) : ViewModel() {

    private val _submitState = MutableStateFlow<LeaveSubmitState>(LeaveSubmitState.Idle)
    val submitState: StateFlow<LeaveSubmitState> = _submitState.asStateFlow()

    fun calculatePreview(
        startDate: String,
        returnDate: String,
        leaveType: LeaveType,
        annualBalance: Int,
        casualBalance: Int
    ): LeaveCalculationResult {
        return leaveRepository.calculateLeaveDaysAndDeductions(
            startDateStr = startDate,
            returnDateStr = returnDate,
            leaveType = leaveType,
            annualBalance = annualBalance,
            casualBalance = casualBalance
        )
    }

    fun submitRequest(
        employee: Employee,
        leaveType: LeaveType,
        startDate: String,
        returnDate: String,
        reason: String
    ) {
        viewModelScope.launch {
            _submitState.value = LeaveSubmitState.Submitting
            try {
                val req = leaveRepository.submitLeaveRequest(
                    employee = employee,
                    leaveType = leaveType,
                    startDate = startDate,
                    returnDate = returnDate,
                    reason = reason
                )
                _submitState.value = LeaveSubmitState.Success(req)
            } catch (e: Exception) {
                _submitState.value = LeaveSubmitState.Error(e.localizedMessage ?: "حدث خطأ أثناء تقديم الطلب")
            }
        }
    }

    fun resetSubmitState() {
        _submitState.value = LeaveSubmitState.Idle
    }

    fun getEmployeeRequests(employeeId: String): Flow<List<LeaveRequest>> {
        return leaveRepository.getRequestsForEmployee(employeeId)
    }

    fun getPendingRequests(): Flow<List<LeaveRequest>> {
        return leaveRepository.getPendingRequests()
    }

    fun approveRequest(requestId: Long, approverName: String) {
        viewModelScope.launch {
            leaveRepository.updateRequestStatus(requestId, LeaveStatus.APPROVED, approverName)
        }
    }

    fun rejectRequest(requestId: Long, approverName: String, rejectionReason: String? = null) {
        viewModelScope.launch {
            leaveRepository.updateRequestStatus(requestId, LeaveStatus.REJECTED, approverName, rejectionReason)
        }
    }

    class Factory(private val leaveRepository: LeaveRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LeaveViewModel(leaveRepository) as T
        }
    }
}
