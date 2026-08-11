package com.college.faceattendance.models

import com.google.firebase.Timestamp

/**
 * Subject model for Firestore
 */
data class Subject(
    val subjectId: String = "",
    val subjectName: String = "",
    val subjectCode: String = "",
    val course: String = "",
    val semester: String = "",
    val teacherId: String = "",
    val teacherName: String = "",
    val active: Boolean = true,
    val createdAt: Timestamp = Timestamp.now()
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", "", "", "", "", "", true, Timestamp.now())
}
