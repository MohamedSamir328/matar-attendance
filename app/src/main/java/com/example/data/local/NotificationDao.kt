package com.example.data.local

import androidx.room.*
import com.example.data.model.AppNotification
import kotlinx.coroutines.flow.Flow

@Dao
interface NotificationDao {
    @Query("SELECT * FROM notifications WHERE recipientEmployeeId = :employeeId OR recipientEmployeeId = 'ALL' ORDER BY timestamp DESC")
    fun getNotificationsForEmployee(employeeId: String): Flow<List<AppNotification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: AppNotification)

    @Query("UPDATE notifications SET isRead = 1 WHERE recipientEmployeeId = :employeeId OR recipientEmployeeId = 'ALL'")
    suspend fun markAllAsRead(employeeId: String)

    @Query("SELECT COUNT(*) FROM notifications WHERE (recipientEmployeeId = :employeeId OR recipientEmployeeId = 'ALL') AND isRead = 0")
    fun getUnreadCount(employeeId: String): Flow<Int>
}
