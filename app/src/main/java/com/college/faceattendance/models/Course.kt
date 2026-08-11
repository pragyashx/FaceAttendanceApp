package com.college.faceattendance.models

import com.google.firebase.Timestamp

/**
 * Course model for Firestore
 */
data class Course(
    val courseId: String = "",
    val courseName: String = "",
    val courseCode: String = "",
    val subjects: List<String> = emptyList(),
    val totalSemesters: Int = 0,
    val active: Boolean = true,
    val createdAt: Timestamp = Timestamp.now()
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", emptyList(), 0, true, Timestamp.now())
}
