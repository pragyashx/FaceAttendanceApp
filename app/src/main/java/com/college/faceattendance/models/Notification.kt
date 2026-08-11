package com.college.faceattendance.models

import com.google.firebase.Timestamp

/**
 * Notification model for Firestore
 */
data class Notification(
    val notificationId: String = "",
    val userId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = TYPE_ATTENDANCE, // "attendance_marked", "low_attendance_alert", "announcement"
    val read: Boolean = false,
    val timestamp: Timestamp = Timestamp.now(),
    val metadata: Map<String, String> = emptyMap()
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", "", TYPE_ATTENDANCE, false, Timestamp.now(), emptyMap())
    
    companion object {
        const val TYPE_ATTENDANCE = "attendance_marked"
        const val TYPE_LOW_ATTENDANCE = "low_attendance_alert"
        const val TYPE_ANNOUNCEMENT = "announcement"
    }
}
