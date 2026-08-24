package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "matar_device_prefs")

class DevicePreferencesManager(private val context: Context) {

    companion object {
        private val KEY_INSTALLATION_ID = stringPreferencesKey("installation_id")
        private val KEY_LOGGED_IN_EMP_ID = stringPreferencesKey("logged_in_emp_id")
        private val KEY_BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
    }

    suspend fun getOrGenerateInstallationId(): String {
        val prefs = context.dataStore.data.first()
        val existingId = prefs[KEY_INSTALLATION_ID]
        if (existingId != null) {
            return existingId
        }
        val newId = "MATAR_DEV_" + UUID.randomUUID().toString().take(8).uppercase()
        context.dataStore.edit { mutable ->
            mutable[KEY_INSTALLATION_ID] = newId
        }
        return newId
    }

    val installationIdFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_INSTALLATION_ID] ?: "MATAR_DEV_DEFAULT"
    }

    val loggedInEmpIdFlow: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_LOGGED_IN_EMP_ID]
    }

    val isBiometricEnabledFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BIOMETRIC_ENABLED] ?: true
    }

    suspend fun saveSession(employeeId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LOGGED_IN_EMP_ID] = employeeId
        }
    }

    suspend fun clearSession() {
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_LOGGED_IN_EMP_ID)
        }
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BIOMETRIC_ENABLED] = enabled
        }
    }
}
