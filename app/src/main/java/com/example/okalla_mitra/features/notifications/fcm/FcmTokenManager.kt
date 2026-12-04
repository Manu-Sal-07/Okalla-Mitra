package com.example.okalla_mitra.features.notifications.fcm

import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FcmTokenManager @Inject constructor(
    private val firebaseAuth: FirebaseAuth,
    private val firestore: FirebaseFirestore
) {
    private val TAG = "FcmTokenManager"

    /**
     * Fetches the current FCM token and stores it in the user's Firestore document.
     * Called after successful login or app launch.
     */
    fun registerToken() {
        val uid = firebaseAuth.currentUser?.uid ?: run {
            Log.w(TAG, "Cannot register FCM token: no authenticated user")
            return
        }

        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token ->
                Log.d(TAG, "FCM token obtained: ${token.take(20)}...")
                firestore.collection("users").document(uid)
                    .update("fcmToken", token)
                    .addOnSuccessListener {
                        Log.d(TAG, "FCM token stored for user: $uid")
                    }
                    .addOnFailureListener {
                        Log.e(TAG, "Failed to store FCM token", it)
                    }
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to obtain FCM token", it)
            }
    }

    /**
     * Removes the FCM token from the user's Firestore document.
     * Called on logout.
     */
    fun removeToken() {
        val uid = firebaseAuth.currentUser?.uid ?: return
        firestore.collection("users").document(uid)
            .update("fcmToken", "")
            .addOnSuccessListener {
                Log.d(TAG, "FCM token removed for user: $uid")
            }
            .addOnFailureListener {
                Log.e(TAG, "Failed to remove FCM token", it)
            }
    }
}
