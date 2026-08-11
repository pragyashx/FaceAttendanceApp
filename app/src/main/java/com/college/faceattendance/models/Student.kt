package com.college.faceattendance.models

import com.google.firebase.Timestamp

/**
 * Student model for Firestore
 * Contains student information and face recognition data
 */
data class Student(
    val studentId: String = "",
    val fullName: String = "",
    val enrollmentNumber: String = "",
    val passwordHash: String = "",
    val course: String = "",
    val semester: String = "",
    val faceEnrolled: Boolean = false,
    val faceEmbeddings: List<Float> = emptyList(), // 512-dimensional vector from FaceNet
    val faceImageUrls: List<String> = emptyList(), // 5 images from enrollment
    val totalClasses: Int = 0,
    val attendedClasses: Int = 0,
    val attendancePercentage: Double = 0.0,
    val profileImageUrl: String = "",
    val createdAt: Timestamp = Timestamp.now(),
    val updatedAt: Timestamp = Timestamp.now(),
    val createdBy: String = "" // teacherId
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", "", "", "", false, emptyList(), emptyList(), 0, 0, 0.0, "", Timestamp.now(), Timestamp.now(), "")
    
    /**
     * Calculate attendance percentage
     */
    fun calculateAttendancePercentage(): Double {
        return if (totalClasses > 0) {
            (attendedClasses.toDouble() / totalClasses.toDouble()) * 100
        } else {
            0.0
        }
    }
}
