package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.model.Employee
import com.example.data.repository.AuthRepository
import com.example.data.repository.AuthResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface AuthUiState {
    data object Idle : AuthUiState
    data object Loading : AuthUiState
    data class Authenticated(val employee: Employee) : AuthUiState
    data class DeviceMismatch(val boundDeviceId: String, val currentDeviceId: String) : AuthUiState
    data class Error(val message: String) : AuthUiState
}

class AuthViewModel(private val authRepository: AuthRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<AuthUiState>(AuthUiState.Idle)
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private val _currentEmployee = MutableStateFlow<Employee?>(null)
    val currentEmployee: StateFlow<Employee?> = _currentEmployee.asStateFlow()

    init {
        checkSession()
    }

    fun checkSession() {
        viewModelScope.launch {
            try {
                val emp = authRepository.getCurrentEmployee()
                if (emp != null) {
                    _currentEmployee.value = emp
                    _uiState.value = AuthUiState.Authenticated(emp)
                } else {
                    _uiState.value = AuthUiState.Idle
                }
            } catch (e: Exception) {
                _uiState.value = AuthUiState.Idle
            }
        }
    }

    fun login(username: String, passwordHash: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState.Loading
            when (val result = authRepository.login(username, passwordHash)) {
                is AuthResult.Success -> {
                    _currentEmployee.value = result.employee
                    _uiState.value = AuthUiState.Authenticated(result.employee)
                }
                is AuthResult.DeviceMismatchError -> {
                    _uiState.value = AuthUiState.DeviceMismatch(
                        boundDeviceId = result.boundDeviceId,
                        currentDeviceId = result.currentDeviceId
                    )
                }
                is AuthResult.InvalidCredentials -> {
                    _uiState.value = AuthUiState.Error(result.message)
                }
                is AuthResult.Error -> {
                    _uiState.value = AuthUiState.Error(result.message)
                }
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _currentEmployee.value = null
            _uiState.value = AuthUiState.Idle
        }
    }

    class Factory(private val authRepository: AuthRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AuthViewModel(authRepository) as T
        }
    }
}
