package com.example.okalla_mitra.features.notifications.data.model

import java.util.Date

data class AppNotification(
    val notificationId: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val type: String = "",
    val title: String = "",
    val message: String = "",
    val isRead: Boolean = false,
    val createdAt: Date? = null
) {
    companion object {
        const val TYPE_APPLICATION_RECEIVED = "APPLICATION_RECEIVED"
        const val TYPE_APPLICATION_ACCEPTED = "APPLICATION_ACCEPTED"
        const val TYPE_APPLICATION_REJECTED = "APPLICATION_REJECTED"
        const val TYPE_JOB_FILLED = "JOB_FILLED"
    }
}
