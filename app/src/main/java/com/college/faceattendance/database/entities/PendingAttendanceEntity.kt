package com.college.faceattendance.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pending_attendance")
data class PendingAttendanceEntity(
    @PrimaryKey val id: String,
    val studentId: String,
    val studentName: String,
    val enrollmentNumber: String,
    val course: String,
    val subject: String,
    val semester: String,
    val sessionId: String,
    val status: String,
    val markedBy: String,
    val markedByRole: String,
    val confidence: Float,
    val deviceInfo: String,
    val timestamp: Long,
    val date: String,
    val queuedAt: Long,
    val attempts: Int = 0,
    val lastError: String = ""
)
