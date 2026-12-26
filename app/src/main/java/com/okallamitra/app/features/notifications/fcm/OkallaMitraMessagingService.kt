package com.okallamitra.app.features.notifications.fcm

import com.okallamitra.app.i18n.tr
import com.okallamitra.app.i18n.trSaved
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.okallamitra.app.R
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class OkallaMitraMessagingService : FirebaseMessagingService() {

    private val TAG = "OkallaMitraFCM"
    private val CHANNEL_ID = "okalla_mitra_notifications"
    private val CHANNEL_NAME = "Okalla Mitra Alerts"

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "New FCM token: ${token.take(20)}...")

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance()
            .collection("users").document(uid)
            .update("fcmToken", token)
            .addOnSuccessListener { Log.d(TAG, "FCM token updated in Firestore") }
            .addOnFailureListener { Log.e(TAG, "Failed to update FCM token", it) }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        Log.d(TAG, "FCM message received: ${message.data}")

        val title = message.notification?.title ?: message.data["title"] ?: tr("ಒಕ್ಕಲ ಮಿತ್ರ", "Okalla Mitra")
        val body = message.notification?.body ?: message.data["message"] ?: ""

        showNotification(trSaved(title), trSaved(body))
    }

    private fun showNotification(title: String, body: String) {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create notification channel for Android O+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = tr("ಕೆಲಸ ಅಪ್ಡೇಟ್‌ಗಳು ಮತ್ತು ಅರ್ಜಿ ಸ್ಥಿತಿ", "Job updates and application status")
                enableVibration(true)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
