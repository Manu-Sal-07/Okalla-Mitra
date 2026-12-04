package com.example.okalla_mitra.features.notifications.data

import android.util.Log
import com.example.okalla_mitra.features.notifications.data.model.AppNotification
import com.example.okalla_mitra.features.notifications.domain.NotificationRepository
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Date
import javax.inject.Inject

class NotificationRepositoryImpl @Inject constructor(
    private val firestore: FirebaseFirestore
) : NotificationRepository {

    private val TAG = "NotificationRepoImpl"
    private val COLLECTION = "notifications"

    override fun createNotification(notification: AppNotification): Flow<Result<Unit>> = callbackFlow {
        val ref = firestore.collection(COLLECTION).document()
        val notifWithId = notification.copy(
            notificationId = ref.id,
            createdAt = Date()
        )
        Log.d(TAG, "Creating notification: type=${notification.type}, recipient=${notification.recipientId}")

        ref.set(notifWithId)
            .addOnSuccessListener {
                Log.d(TAG, "Notification created: ${ref.id}")
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to create notification", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun getNotifications(recipientId: String): Flow<Result<List<AppNotification>>> = callbackFlow {
        Log.d(TAG, "Listening to notifications for: $recipientId")
        val listener = firestore.collection(COLLECTION)
            .whereEqualTo("recipientId", recipientId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    Log.e(TAG, "Error listening to notifications", exception)
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val notifications = snapshot.toObjects(AppNotification::class.java)
                    Log.d(TAG, "Notifications updated: size=${notifications.size}")
                    trySend(Result.success(notifications))
                }
            }
        awaitClose {
            Log.d(TAG, "Detaching notifications listener")
            listener.remove()
        }
    }

    override fun getUnreadCount(recipientId: String): Flow<Result<Int>> = callbackFlow {
        val listener = firestore.collection(COLLECTION)
            .whereEqualTo("recipientId", recipientId)
            .whereEqualTo(AppNotification.FIELD_READ, false)
            .addSnapshotListener { snapshot, exception ->
                if (exception != null) {
                    trySend(Result.failure(exception))
                    return@addSnapshotListener
                }
                val count = snapshot?.size() ?: 0
                trySend(Result.success(count))
            }
        awaitClose { listener.remove() }
    }

    override fun markAsRead(notificationId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Marking notification as read: $notificationId")
        firestore.collection(COLLECTION).document(notificationId)
            .update(AppNotification.FIELD_READ, true)
            .addOnSuccessListener {
                trySend(Result.success(Unit))
                close()
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to mark as read", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }

    override fun markAllAsRead(recipientId: String): Flow<Result<Unit>> = callbackFlow {
        Log.d(TAG, "Marking all notifications as read for: $recipientId")
        firestore.collection(COLLECTION)
            .whereEqualTo("recipientId", recipientId)
            .whereEqualTo(AppNotification.FIELD_READ, false)
            .get()
            .addOnSuccessListener { snapshot ->
                val batch = firestore.batch()
                snapshot.documents.forEach { doc ->
                    batch.update(doc.reference, AppNotification.FIELD_READ, true)
                }
                batch.commit()
                    .addOnSuccessListener {
                        Log.d(TAG, "All notifications marked as read")
                        trySend(Result.success(Unit))
                        close()
                    }
                    .addOnFailureListener {
                        Log.e(TAG, "Failed to batch mark as read", it)
                        trySend(Result.failure(it))
                        close()
                    }
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to query unread notifications", it)
                trySend(Result.failure(it))
                close()
            }
        awaitClose()
    }
}
