package com.example.okalla_mitra.features.notifications.data.model

import com.google.firebase.firestore.PropertyName
import java.util.Date

data class AppNotification(
    val notificationId: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val type: String = "",
    val title: String = "",
    val message: String = "",
    // Stored as "read" in Firestore (Kotlin "isX" getters drop the "is" prefix).
    // Annotated so reads/writes/queries all agree on the field name.
    @get:PropertyName(FIELD_READ)
    @set:PropertyName(FIELD_READ)
    var isRead: Boolean = false,
    val createdAt: Date? = null
) {
    companion object {
        const val FIELD_READ = "read"
        const val TYPE_APPLICATION_RECEIVED = "APPLICATION_RECEIVED"
        const val TYPE_APPLICATION_ACCEPTED = "APPLICATION_ACCEPTED"
        const val TYPE_APPLICATION_REJECTED = "APPLICATION_REJECTED"
        const val TYPE_JOB_FILLED = "JOB_FILLED"
    }
}
