package com.college.faceattendance.utils

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.college.faceattendance.R
import com.college.faceattendance.activities.DashboardActivity
import com.college.faceattendance.utils.Constants.PREF_NAME
import com.college.faceattendance.utils.Constants.PREF_NOTIFICATIONS_ENABLED
import timber.log.Timber
import java.util.concurrent.atomic.AtomicInteger

/**
 * Helper class for managing notifications
 * Provides methods to create and show different types of notifications
 */
object NotificationHelper {

    // Notification Channel IDs
    private const val CHANNEL_ATTENDANCE = "attendance_channel"
    private const val CHANNEL_ALERTS = "alerts_channel"
    private const val CHANNEL_ANNOUNCEMENTS = "announcements_channel"
    private const val CHANNEL_GENERAL = "general_channel"

    private val notificationId = AtomicInteger(1000)

    /**
     * Initialize notification channels (must be called on app startup)
     */
    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Attendance Channel
            val attendanceChannel = NotificationChannel(
                CHANNEL_ATTENDANCE,
                "Attendance Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications for attendance marking"
                enableLights(true)
                lightColor = Color.GREEN
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
                setShowBadge(true)
            }

            // Alerts Channel (Low Attendance, etc.)
            val alertsChannel = NotificationChannel(
                CHANNEL_ALERTS,
                "Alert Notifications",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Important alerts like low attendance warnings"
                enableLights(true)
                lightColor = Color.RED
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 1000, 500, 1000)
                setShowBadge(true)
            }

            // Announcements Channel
            val announcementsChannel = NotificationChannel(
                CHANNEL_ANNOUNCEMENTS,
                "Announcements",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "System announcements and updates"
                enableLights(true)
                lightColor = Color.BLUE
                enableVibration(true)
                setShowBadge(true)
            }

            // General Channel
            val generalChannel = NotificationChannel(
                CHANNEL_GENERAL,
                "General Notifications",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "General app notifications"
                enableLights(true)
                lightColor = Color.WHITE
                enableVibration(true)
            }

            // Create all channels
            notificationManager.createNotificationChannels(listOf(
                attendanceChannel,
                alertsChannel,
                announcementsChannel,
                generalChannel
            ))

            Timber.d("Notification channels created")
        }
    }

    /**
     * Show attendance marked notification
     */
    fun showAttendanceMarkedNotification(
        context: Context,
        studentName: String,
        subject: String,
        date: String
    ) {
        val title = "Attendance Marked"
        val body = "Your attendance has been marked for $subject on $date"

        val notification = buildNotification(
            context = context,
            channelId = CHANNEL_ATTENDANCE,
            title = title,
            body = body,
            icon = R.drawable.ic_check_circle,
            priority = NotificationCompat.PRIORITY_HIGH
        )

        showNotification(context, notification)
    }

    /**
     * Show low attendance alert notification
     */
    fun showLowAttendanceAlert(
        context: Context,
        studentName: String,
        subject: String,
        percentage: Double
    ) {
        val title = "Low Attendance Alert!"
        val body = "Your attendance in $subject is ${String.format("%.1f", percentage)}%. Minimum required is 75%."

        val notification = buildNotification(
            context = context,
            channelId = CHANNEL_ALERTS,
            title = title,
            body = body,
            icon = R.drawable.ic_warning,
            priority = NotificationCompat.PRIORITY_HIGH,
            color = Color.RED
        )

        showNotification(context, notification)
    }

    /**
     * Show announcement notification
     */
    fun showAnnouncementNotification(
        context: Context,
        title: String,
        message: String
    ) {
        val notification = buildNotification(
            context = context,
            channelId = CHANNEL_ANNOUNCEMENTS,
            title = title,
            body = message,
            icon = R.drawable.ic_announcement,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )

        showNotification(context, notification)
    }

    /**
     * Show general notification
     */
    fun showGeneralNotification(
        context: Context,
        title: String,
        message: String
    ) {
        val notification = buildNotification(
            context = context,
            channelId = CHANNEL_GENERAL,
            title = title,
            body = message,
            icon = R.drawable.ic_notification,
            priority = NotificationCompat.PRIORITY_DEFAULT
        )

        showNotification(context, notification)
    }

    /**
     * Build notification with common settings
     */
    private fun buildNotification(
        context: Context,
        channelId: String,
        title: String,
        body: String,
        icon: Int,
        priority: Int = NotificationCompat.PRIORITY_DEFAULT,
        color: Int? = null
    ): NotificationCompat.Builder {
        // Create intent for notification click
        val intent = Intent(context, DashboardActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            putExtra("notification_title", title)
            putExtra("notification_body", body)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            } else {
                PendingIntent.FLAG_UPDATE_CURRENT
            }
        )

        // Build notification
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(icon)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        val soundEnabled = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(Constants.PREF_NOTIFICATION_SOUND, true)
        if (soundEnabled) {
            builder.setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION))
        } else {
            builder.setDefaults(0)
        }

        // Apply color if provided
        color?.let {
            builder.setColor(it)
        }

        return builder
    }

    /**
     * Show notification using NotificationManager
     */
    private fun showNotification(
        context: Context,
        notification: NotificationCompat.Builder
    ) {
        val preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (!preferences.getBoolean(PREF_NOTIFICATIONS_ENABLED, true)) return
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val id = notificationId.incrementAndGet()
        notificationManager.notify(id, notification.build())
        Timber.d("Notification shown with ID: $id")
    }

    /**
     * Cancel a specific notification
     */
    fun cancelNotification(context: Context, notificationId: Int) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(notificationId)
    }

    /**
     * Cancel all notifications
     */
    fun cancelAllNotifications(context: Context) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancelAll()
    }

    /**
     * Check if notifications are enabled
     */
    fun areNotificationsEnabled(context: Context): Boolean {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            notificationManager.areNotificationsEnabled()
        } else {
            true // Assume enabled for older versions
        }
    }

    fun areAppNotificationsEnabled(context: Context): Boolean {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(PREF_NOTIFICATIONS_ENABLED, true) && areNotificationsEnabled(context)
    }
}
