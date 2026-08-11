package com.college.faceattendance.database.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Room entity for Student
 * Used for offline caching of student data
 */
@Entity(tableName = "students")
data class StudentEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val enrollmentNumber: String,
    val email: String,
    val phone: String,
    val course: String,
    val semester: String,
    val photoUrl: String,
    val faceEnrolled: Boolean,
    val totalClasses: Int,
    val attendedClasses: Int,
    val attendancePercentage: Double,
    val createdAt: Long,
    val updatedAt: Long,
    val syncStatus: String // "synced", "pending", "failed"
)
