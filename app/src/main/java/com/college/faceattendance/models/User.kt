package com.college.faceattendance.models

import com.google.firebase.Timestamp

/**
 * User model for Firebase Authentication and Firestore
 * Represents both teachers and students
 */
data class User(
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val role: String = "", // "teacher" or "student"
    val enrollmentNumber: String = "", // for students only
    val employeeId: String = "", // for teachers only
    val course: String = "",
    val semester: String = "", // for students only
    val profileImageUrl: String = "",
    val phoneNumber: String = "",
    val createdAt: Timestamp = Timestamp.now(),
    val updatedAt: Timestamp = Timestamp.now(),
    val fcmToken: String = "" // for push notifications
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", "", "", "", "", "", "", "", Timestamp.now(), Timestamp.now(), "")
    
    companion object {
        const val ROLE_TEACHER = "teacher"
        const val ROLE_STUDENT = "student"
    }
}
