package com.example.data.repository

import com.example.data.local.NotificationDao
import com.example.data.model.AppNotification
import kotlinx.coroutines.flow.Flow

class NotificationRepository(
    private val notificationDao: NotificationDao
) {
    fun getNotifications(employeeId: String): Flow<List<AppNotification>> =
        notificationDao.getNotificationsForEmployee(employeeId)

    fun getUnreadCount(employeeId: String): Flow<Int> =
        notificationDao.getUnreadCount(employeeId)

    suspend fun sendNotification(
        recipientEmployeeId: String,
        title: String,
        message: String,
        type: String = "GENERAL"
    ) {
        val notification = AppNotification(
            recipientEmployeeId = recipientEmployeeId,
            title = title,
            message = message,
            type = type,
            timestamp = System.currentTimeMillis(),
            isRead = false
        )
        notificationDao.insertNotification(notification)
    }

    suspend fun markAllAsRead(employeeId: String) {
        notificationDao.markAllAsRead(employeeId)
    }
}
