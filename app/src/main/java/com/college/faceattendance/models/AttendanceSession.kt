package com.college.faceattendance.models

import com.google.firebase.Timestamp

/**
 * Attendance session model for tracking attendance sessions
 */
data class AttendanceSession(
    val sessionId: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val course: String = "",
    val subject: String = "",
    val semester: String = "",
    val date: Timestamp = Timestamp.now(),
    val startTime: String = "",
    val endTime: String = "",
    val totalStudents: Int = 0,
    val presentCount: Int = 0,
    val absentCount: Int = 0,
    val status: String = STATUS_ACTIVE, // "active" or "completed"
    val createdAt: Timestamp = Timestamp.now()
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", "", "", "", Timestamp.now(), "", "", 0, 0, 0, STATUS_ACTIVE, Timestamp.now())
    
    companion object {
        const val STATUS_ACTIVE = "active"
        const val STATUS_COMPLETED = "completed"
    }
}
