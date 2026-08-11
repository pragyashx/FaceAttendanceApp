package com.college.faceattendance.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint

/**
 * Attendance record model for Firestore
 */
data class Attendance(
    val attendanceId: String = "",
    val studentId: String = "",
    val studentName: String = "",
    val enrollmentNumber: String = "",
    val course: String = "",
    val subject: String = "",
    val semester: String = "",
    val date: Timestamp = Timestamp.now(),
    val time: String = "",
    val status: String = STATUS_PRESENT, // "present" or "absent"
    val markedBy: String = "", // teacherId or "self"
    val markedByRole: String = "", // "teacher" or "student"
    val faceMatchConfidence: Float = 0f, // 0.0 to 1.0
    val location: GeoPoint? = null, // optional, for geofencing
    val deviceInfo: String = "",
    val offlineApplied: Boolean = false,
    val createdAt: Timestamp = Timestamp.now()
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", "", "", "", "", Timestamp.now(), "", STATUS_PRESENT, "", "", 0f, null, "", false, Timestamp.now())
    
    companion object {
        const val STATUS_PRESENT = "present"
        const val STATUS_ABSENT = "absent"
        const val STATUS_LATE = "late"
    }
}
