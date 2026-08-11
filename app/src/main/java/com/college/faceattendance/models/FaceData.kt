package com.college.faceattendance.models

/**
 * Face data model for storing face embeddings
 */
data class FaceData(
    val faceId: String = "",
    val studentId: String = "",
    val embeddings: List<Float> = emptyList(), // 512-dimensional vector
    val imageUrls: List<String> = emptyList(),
    val enrollmentDate: Long = System.currentTimeMillis()
) {
    // No-argument constructor required for Firebase
    constructor() : this("", "", emptyList(), emptyList(), System.currentTimeMillis())
}
