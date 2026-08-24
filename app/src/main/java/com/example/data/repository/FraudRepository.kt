package com.example.data.repository

import com.example.data.local.FraudLogDao
import com.example.data.model.FraudLog
import kotlinx.coroutines.flow.Flow

class FraudRepository(private val fraudLogDao: FraudLogDao) {
    fun getLogsForEmployee(employeeId: String): Flow<List<FraudLog>> =
        fraudLogDao.getLogsByEmployee(employeeId)

    fun getAllLogs(): Flow<List<FraudLog>> =
        fraudLogDao.getAllLogs()

    suspend fun logFraudEvent(
        employeeId: String,
        employeeName: String,
        eventType: String,
        details: String,
        deviceId: String
    ) {
        fraudLogDao.insertLog(
            FraudLog(
                employeeId = employeeId,
                employeeName = employeeName,
                eventType = eventType,
                details = details,
                deviceId = deviceId
            )
        )
    }
}
