package com.college.faceattendance.repositories

import android.content.Context
import com.college.faceattendance.models.Student
import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.NotificationHelper
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Repository for handling notifications
 * Manages sending notifications and storing notification history
 */
class NotificationRepository(private val context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    /**
     * Send attendance marked notification to a student
     */
    suspend fun sendAttendanceMarkedNotification(
        studentId: String,
        studentName: String,
        subject: String,
        date: String
    ): Result<Unit> {
        return try {
            val userDoc = firestore.collection(Constants.COLLECTION_USERS)
                .document(studentId)
                .get()
                .await()
            val studentDoc = firestore.collection(Constants.COLLECTION_STUDENTS)
                .document(studentId)
                .get()
                .await()
            val fcmToken = userDoc.getString("fcmToken") ?: studentDoc.getString("fcmToken")
            val data = mapOf("subject" to subject, "date" to date, "studentName" to studentName)
            val notificationId = saveNotificationToFirestore(
                userId = studentId,
                title = "Attendance Marked",
                body = "Your attendance has been marked for $subject on $date",
                type = Constants.NOTIFICATION_TYPE_ATTENDANCE,
                data = data
            )
            queuePushRequest(studentId, fcmToken, notificationId, "Attendance Marked", "Your attendance has been marked for $subject on $date", Constants.NOTIFICATION_TYPE_ATTENDANCE, data)
            if (auth.currentUser?.uid == studentId) {
                NotificationHelper.showAttendanceMarkedNotification(context, studentName, subject, date)
            }
            Timber.d("Attendance notification queued for $studentName")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to send attendance notification")
            Result.failure(e)
        }
    }

    /**
     * Send low attendance alert to a student
     */
    suspend fun sendLowAttendanceAlert(
        studentId: String,
        studentName: String,
        subject: String,
        percentage: Double
    ): Result<Unit> {
        return try {
            // Only send if attendance is below 75%
            val alertsEnabled = firestore.collection(Constants.COLLECTION_USERS)
                .document(studentId)
                .get()
                .await()
                .getBoolean("lowAttendanceAlerts") ?: true
            if (percentage < 75.0 && alertsEnabled) {
                val data = mapOf(
                    "subject" to subject,
                    "percentage" to percentage.toString(),
                    "studentName" to studentName
                )
                val notificationId = saveNotificationToFirestore(
                    userId = studentId,
                    title = "Low Attendance Alert!",
                    body = "Your attendance in $subject is ${String.format("%.1f", percentage)}%. Minimum required is 75%.",
                    type = Constants.NOTIFICATION_TYPE_LOW_ATTENDANCE,
                    data = data
                )
                val token = firestore.collection(Constants.COLLECTION_USERS)
                    .document(studentId)
                    .get()
                    .await()
                    .getString("fcmToken")
                queuePushRequest(studentId, token, notificationId, "Low Attendance Alert!", "Your attendance in $subject is ${String.format("%.1f", percentage)}%. Minimum required is 75%.", Constants.NOTIFICATION_TYPE_LOW_ATTENDANCE, data)
                if (auth.currentUser?.uid == studentId) {
                    NotificationHelper.showLowAttendanceAlert(context, studentName, subject, percentage)
                }
                Timber.d("Low attendance alert queued for $studentName")
                Result.success(Unit)
            } else {
                Result.success(Unit) // No need to send alert
            }
        } catch (e: Exception) {
            Timber.e(e, "Failed to send low attendance alert")
            Result.failure(e)
        }
    }

    /**
     * Send announcement to all users or specific role
     */
    suspend fun sendAnnouncement(
        title: String,
        message: String,
        targetRole: String? = null // null = all users, "student" or "teacher"
    ): Result<Unit> {
        return try {
            // Query users based on role
            val query = if (targetRole != null) {
                firestore.collection("users")
                    .whereEqualTo("role", targetRole)
            } else {
                firestore.collection("users")
            }

            val users = query.get().await()

            // Send notification to each user
            users.documents.forEach { doc ->
                val userId = doc.id
                val notificationId = saveNotificationToFirestore(
                    userId = userId,
                    title = title,
                    body = message,
                    type = Constants.NOTIFICATION_TYPE_ANNOUNCEMENT,
                    data = emptyMap()
                )
                queuePushRequest(
                    userId = userId,
                    token = doc.getString("fcmToken"),
                    notificationId = notificationId,
                    title = title,
                    body = message,
                    type = Constants.NOTIFICATION_TYPE_ANNOUNCEMENT,
                    data = emptyMap()
                )
            }

            // Show local notification
            NotificationHelper.showAnnouncementNotification(context, title, message)

            Timber.d("Announcement sent to ${users.size()} users")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to send announcement")
            Result.failure(e)
        }
    }

    /**
     * Save notification to Firestore for history
     */
    private suspend fun saveNotificationToFirestore(
        userId: String,
        title: String,
        body: String,
        type: String,
        data: Map<String, String>
    ): String {
        try {
            val notificationRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document()
            val notification = hashMapOf(
                "userId" to userId,
                "title" to title,
                "body" to body,
                "message" to body,
                "type" to type,
                "data" to data,
                "timestamp" to Timestamp.now(),
                "read" to false
            )

            notificationRef.set(notification).await()

            Timber.d("Notification saved to Firestore")
            return notificationRef.id
        } catch (e: Exception) {
            Timber.e(e, "Failed to save notification to Firestore")
            throw e
        }
    }

    private suspend fun queuePushRequest(
        userId: String,
        token: String?,
        notificationId: String,
        title: String,
        body: String,
        type: String,
        data: Map<String, String>
    ) {
        if (token.isNullOrBlank()) return
        firestore.collection(Constants.COLLECTION_NOTIFICATION_REQUESTS).add(
            mapOf(
                "userId" to userId,
                "token" to token,
                "notificationId" to notificationId,
                "title" to title,
                "body" to body,
                "type" to type,
                "data" to data,
                "createdAt" to Timestamp.now(),
                "status" to "pending"
            )
        ).await()
    }

    /**
     * Get all notifications for a user
     */
    suspend fun getNotificationsForUser(userId: String): Result<List<Map<String, Any>>> {
        return try {
            val notifications = firestore.collection(Constants.COLLECTION_NOTIFICATIONS)
                .whereEqualTo("userId", userId)
                .limit(50)
                .get()
                .await()

            val notificationList = notifications.documents.sortedByDescending { document ->
                document.getTimestamp("timestamp")?.toDate()?.time
                    ?: document.getLong("timestamp")
                    ?: 0L
            }.map { doc ->
                doc.data ?: emptyMap()
            }

            Result.success(notificationList)
        } catch (e: Exception) {
            Timber.e(e, "Failed to get notifications")
            Result.failure(e)
        }
    }

    /**
     * Mark notification as read
     */
    suspend fun markNotificationAsRead(notificationId: String): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: throw IllegalStateException("No user logged in")
            val notificationRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document(notificationId)
            val notification = notificationRef.get().await()
            if (notification.getString("userId") != userId) {
                throw SecurityException("Notification does not belong to the current user")
            }
            notificationRef.update("read", true).await()

            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to mark notification as read")
            Result.failure(e)
        }
    }

    /**
     * Delete notification
     */
    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        return try {
            val userId = auth.currentUser?.uid ?: throw IllegalStateException("No user logged in")
            val notificationRef = firestore.collection(Constants.COLLECTION_NOTIFICATIONS).document(notificationId)
            val notification = notificationRef.get().await()
            if (notification.getString("userId") != userId) {
                throw SecurityException("Notification does not belong to the current user")
            }
            notificationRef.delete().await()

            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to delete notification")
            Result.failure(e)
        }
    }

    /**
     * Get unread notification count for a user
     */
    suspend fun getUnreadNotificationCount(userId: String): Result<Int> {
        return try {
            val notifications = firestore.collection(Constants.COLLECTION_NOTIFICATIONS)
                .whereEqualTo("userId", userId)
                .whereEqualTo("read", false)
                .get()
                .await()

            Result.success(notifications.size())
        } catch (e: Exception) {
            Timber.e(e, "Failed to get unread notification count")
            Result.failure(e)
        }
    }

    data class NotificationRecord(
        val id: String,
        val title: String,
        val body: String,
        val type: String,
        val read: Boolean,
        val timestamp: Timestamp
    )

    suspend fun getNotificationRecordsForUser(userId: String): Result<List<NotificationRecord>> {
        return try {
            val snapshot = firestore.collection(Constants.COLLECTION_NOTIFICATIONS)
                .whereEqualTo("userId", userId)
                .limit(50)
                .get()
                .await()
            Result.success(snapshot.documents.sortedByDescending { document ->
                document.getTimestamp("timestamp")?.toDate()?.time
                    ?: document.getLong("timestamp")
                    ?: 0L
            }.map { document ->
                NotificationRecord(
                    id = document.id,
                    title = document.getString("title").orEmpty(),
                    body = document.getString("body") ?: document.getString("message").orEmpty(),
                    type = document.getString("type").orEmpty(),
                    read = document.getBoolean("read") ?: false,
                    timestamp = document.getTimestamp("timestamp")
                        ?: (document.getLong("timestamp")?.let { Timestamp(java.util.Date(it)) } ?: Timestamp.now())
                )
            })
        } catch (e: Exception) {
            Timber.e(e, "Failed to load notification history")
            Result.failure(e)
        }
    }

    /**
     * Check student attendance and send alert if low
     */
    suspend fun checkAndSendLowAttendanceAlerts(student: Student): Result<Unit> {
        return try {
            // Calculate overall attendance percentage
            val percentage = if (student.totalClasses > 0) {
                (student.attendedClasses.toDouble() / student.totalClasses.toDouble()) * 100
            } else {
                100.0
            }

            // Send alert if below 75%
            if (percentage < 75.0) {
                sendLowAttendanceAlert(
                    studentId = student.studentId,
                    studentName = student.fullName,
                    subject = "Overall",
                    percentage = percentage
                )
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to check and send low attendance alerts")
            Result.failure(e)
        }
    }
}
