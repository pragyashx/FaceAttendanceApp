package com.college.faceattendance.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for Attendance
 * Used for offline caching of attendance records
 */
@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey
    val id: String,
    val studentId: String,
    val studentName: String,
    val enrollmentNumber: String,
    val sessionId: String,
    val course: String,
    val subject: String,
    val semester: String,
    val status: String, // "present", "absent", "late"
    val timestamp: Long,
    val date: String,
    val confidence: Double,
    val markedBy: String,
    val syncStatus: String // "synced", "pending", "failed"
)
