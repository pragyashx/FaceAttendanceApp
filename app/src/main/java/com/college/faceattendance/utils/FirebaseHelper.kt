package com.college.faceattendance.utils

import android.graphics.Bitmap
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.util.UUID

/**
 * Firebase helper singleton for centralized Firebase access
 */
object FirebaseHelper {
    
    // Firebase Authentication
    val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
    
    // Firestore Database
    val firestore: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
    
    // Firebase Storage
    val storage: FirebaseStorage by lazy { FirebaseStorage.getInstance() }
    
    /**
     * Get current Firebase user
     */
    fun getCurrentUser(): FirebaseUser? {
        return auth.currentUser
    }
    
    /**
     * Get current user ID
     */
    fun getCurrentUserId(): String {
        return auth.currentUser?.uid ?: ""
    }
    
    /**
     * Check if user is logged in
     */
    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }
    
    /**
     * Sign out current user
     */
    fun signOut() {
        auth.signOut()
        Timber.d("User signed out")
    }
    
    /**
     * Get storage reference for profile images
     */
    fun getProfileImagesReference(): StorageReference {
        return storage.reference.child(Constants.STORAGE_PROFILE_IMAGES)
    }
    
    /**
     * Get storage reference for face images
     */
    fun getFaceImagesReference(): StorageReference {
        return storage.reference.child(Constants.STORAGE_FACE_IMAGES)
    }
    
    /**
     * Get users collection reference
     */
    fun getUsersCollection() = firestore.collection(Constants.COLLECTION_USERS)
    
    /**
     * Get students collection reference
     */
    fun getStudentsCollection() = firestore.collection(Constants.COLLECTION_STUDENTS)
    
    /**
     * Get attendance collection reference
     */
    fun getAttendanceCollection() = firestore.collection(Constants.COLLECTION_ATTENDANCE)
    
    /**
     * Get courses collection reference
     */
    fun getCoursesCollection() = firestore.collection(Constants.COLLECTION_COURSES)
    
    /**
     * Get subjects collection reference
     */
    fun getSubjectsCollection() = firestore.collection(Constants.COLLECTION_SUBJECTS)
    
    /**
     * Get notifications collection reference
     */
    fun getNotificationsCollection() = firestore.collection(Constants.COLLECTION_NOTIFICATIONS)
    
    /**
     * Get attendance sessions collection reference
     */
    fun getAttendanceSessionsCollection() = firestore.collection(Constants.COLLECTION_ATTENDANCE_SESSIONS)

    /** Backwards-compatible name used by attendance repositories. */
    fun getSessionsCollection() = getAttendanceSessionsCollection()

    /** Delete a Storage object from its download URL. */
    suspend fun deleteFile(downloadUrl: String) {
        storage.getReferenceFromUrl(downloadUrl).delete().await()
    }
    
    /**
     * Get Firebase Helper instance (for Java compatibility)
     */
    fun getInstance(): FirebaseHelper {
        return this
    }
    
    /**
     * Save face enrollment data (images and embeddings) to Firebase
     * @param studentId Student ID
     * @param faceImages List of captured face images
     * @param faceEmbedding Averaged face embedding
     * @param callback Success/failure callback
     */
    fun saveFaceEnrollment(
        studentId: String,
        faceImages: List<Bitmap>,
        faceEmbedding: List<Float>,
        callback: (success: Boolean, error: String?) -> Unit
    ) {
        Timber.d("Starting face enrollment for student: $studentId")
        
        val faceImageUrls = mutableListOf<String>()
        var uploadedCount = 0
        val totalImages = faceImages.size
        
        if (faceImages.isEmpty()) {
            callback(false, "No face images provided")
            return
        }
        
        // Upload each face image to Firebase Storage
        faceImages.forEachIndexed { index, bitmap ->
            val imageId = UUID.randomUUID().toString()
            val imageRef = getFaceImagesReference()
                .child(studentId)
                .child("face_${index}_$imageId.jpg")
            
            // Convert bitmap to byte array
            val baos = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, baos)
            val imageData = baos.toByteArray()
            
            // Upload to Firebase Storage
            imageRef.putBytes(imageData)
                .addOnSuccessListener { taskSnapshot ->
                    // Get download URL
                    imageRef.downloadUrl.addOnSuccessListener { uri ->
                        faceImageUrls.add(uri.toString())
                        uploadedCount++
                        
                        Timber.d("Uploaded face image $uploadedCount/$totalImages")
                        
                        // Check if all images uploaded
                        if (uploadedCount == totalImages) {
                            // Update student document with face data
                            updateStudentFaceData(studentId, faceImageUrls, faceEmbedding, callback)
                        }
                    }.addOnFailureListener { e ->
                        Timber.e(e, "Failed to get download URL")
                        callback(false, "Failed to get image URL: ${e.message}")
                    }
                }
                .addOnFailureListener { e ->
                    Timber.e(e, "Failed to upload face image $index")
                    callback(false, "Failed to upload image: ${e.message}")
                }
        }
    }
    
    /**
     * Update student document with face enrollment data
     */
    private fun updateStudentFaceData(
        studentId: String,
        faceImageUrls: List<String>,
        faceEmbedding: List<Float>,
        callback: (success: Boolean, error: String?) -> Unit
    ) {
        val updates = hashMapOf<String, Any>(
            "faceEnrolled" to true,
            "faceImageUrls" to faceImageUrls,
            "faceEmbeddings" to faceEmbedding,
            "faceEnrolledAt" to System.currentTimeMillis()
        )
        
        getStudentsCollection()
            .document(studentId)
            .update(updates)
            .addOnSuccessListener {
                Timber.i("Face enrollment completed for student: $studentId")
                callback(true, null)
            }
            .addOnFailureListener { e ->
                Timber.e(e, "Failed to update student face data")
                callback(false, "Failed to update student data: ${e.message}")
            }
    }
}
