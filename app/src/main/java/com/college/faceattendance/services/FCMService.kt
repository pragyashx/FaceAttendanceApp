package com.college.faceattendance.services

import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.NotificationHelper
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import timber.log.Timber

/**
 * Firebase Cloud Messaging Service
 * Handles push notifications and FCM token management
 */
class FCMService : FirebaseMessagingService() {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate() {
        super.onCreate()
        Timber.d("FCMService created")
        NotificationHelper.createNotificationChannels(this)
    }

    /**
     * Called when a new FCM token is generated
     * This happens on app install, token refresh, or device restore
     */
    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Timber.d("New FCM Token: $token")
        getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
            .edit()
            .putString(Constants.PREF_FCM_TOKEN, token)
            .apply()
        saveTokenToFirestore(token)
    }

    /**
     * Called when a message is received
     * This method handles both foreground and background messages
     */
    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        
        Timber.d("Message received from: ${remoteMessage.from}")

        if (remoteMessage.data.isNotEmpty()) {
            Timber.d("Message data payload: ${remoteMessage.data}")
            handleDataMessage(remoteMessage.data)
        } else {
            remoteMessage.notification?.let {
                Timber.d("Message Notification Body: ${it.body}")
                NotificationHelper.showGeneralNotification(
                    this,
                    title = it.title ?: "Face Attendance",
                    message = it.body ?: ""
                )
                saveNotificationToFirestore(
                    title = it.title ?: "Face Attendance",
                    body = it.body.orEmpty(),
                    type = "general",
                    data = emptyMap()
                )
            }
        }
    }

    /**
     * Save FCM token to Firestore user document
     */
    private fun saveTokenToFirestore(token: String) {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            val userId = currentUser.uid
            firestore.collection(Constants.COLLECTION_USERS)
                .document(userId)
                .set(mapOf("fcmToken" to token), SetOptions.merge())
                .addOnSuccessListener {
                    Timber.d("FCM Token saved to Firestore successfully")
                }
                .addOnFailureListener { e ->
                    Timber.e(e, "Failed to save FCM Token to Firestore")
                }
        } else {
            Timber.w("No authenticated user, cannot save FCM token")
        }
    }

    /**
     * Handle data payload from FCM message
     */
    private fun handleDataMessage(data: Map<String, String>) {
        val type = data["type"] ?: "general"
        val title = data["title"] ?: "Face Attendance"
        val body = data["body"] ?: ""
        
        when (type) {
            Constants.NOTIFICATION_TYPE_ATTENDANCE -> {
                NotificationHelper.showAttendanceMarkedNotification(
                    this, data["studentName"].orEmpty(), data["subject"].orEmpty(), data["date"].orEmpty()
                )
                saveNotificationToFirestore(title, body, type, data, data["notificationId"])
            }
            Constants.NOTIFICATION_TYPE_LOW_ATTENDANCE -> {
                NotificationHelper.showLowAttendanceAlert(
                    this,
                    data["studentName"].orEmpty(),
                    data["subject"].orEmpty(),
                    data["percentage"]?.toDoubleOrNull() ?: 0.0
                )
                saveNotificationToFirestore(title, body, type, data, data["notificationId"])
            }
            Constants.NOTIFICATION_TYPE_ANNOUNCEMENT -> {
                NotificationHelper.showAnnouncementNotification(this, title, body)
                saveNotificationToFirestore(title, body, type, data, data["notificationId"])
            }
            else -> {
                NotificationHelper.showGeneralNotification(this, title, body)
                saveNotificationToFirestore(title, body, type, data, data["notificationId"])
            }
        }
    }

    /**
     * Save notification to Firestore for history
     */
    private fun saveNotificationToFirestore(
        title: String,
        body: String,
        type: String,
        data: Map<String, String>,
        notificationId: String? = null
    ) {
        val currentUser = auth.currentUser
        if (currentUser != null) {
            val userId = currentUser.uid
            val notification = hashMapOf(
                "userId" to userId,
                "title" to title,
                "body" to body,
                "type" to type,
                "data" to data,
                "timestamp" to com.google.firebase.Timestamp.now(),
                "read" to false
            )

            val notificationRef = notificationId?.let {
                firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document(it)
            } ?: firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
            notificationRef.set(notification, SetOptions.merge())
                .addOnSuccessListener {
                    Timber.d("Notification saved to Firestore")
                }
                .addOnFailureListener { e ->
                    Timber.e(e, "Failed to save notification to Firestore")
                }
        }
    }
}
