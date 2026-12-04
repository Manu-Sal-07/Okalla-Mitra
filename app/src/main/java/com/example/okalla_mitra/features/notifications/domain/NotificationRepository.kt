package com.example.okalla_mitra.features.notifications.domain

import com.example.okalla_mitra.features.notifications.data.model.AppNotification
import kotlinx.coroutines.flow.Flow

interface NotificationRepository {
    fun createNotification(notification: AppNotification): Flow<Result<Unit>>
    fun getNotifications(recipientId: String): Flow<Result<List<AppNotification>>>
    fun getUnreadCount(recipientId: String): Flow<Result<Int>>
    fun markAsRead(notificationId: String): Flow<Result<Unit>>
    fun markAllAsRead(recipientId: String): Flow<Result<Unit>>
}
