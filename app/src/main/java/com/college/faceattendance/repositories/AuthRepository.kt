package com.college.faceattendance.repositories

import com.college.faceattendance.models.User
import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.FirebaseHelper
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Repository for authentication operations
 */
class AuthRepository {
    
    private val auth: FirebaseAuth = FirebaseHelper.auth
    private val usersCollection = FirebaseHelper.getUsersCollection()
    
    /**
     * Login with email and password
     */
    suspend fun login(email: String, password: String): Result<User> {
        return try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val userId = authResult.user?.uid ?: throw Exception("User ID not found")
            
            // Fetch user data from Firestore
            val userDoc = usersCollection.document(userId).get().await()
            val user = userDoc.toObject(User::class.java)
                ?: throw Exception("User data not found")

            updateFcmToken(userId)
            
            Timber.d("Login successful for user: ${user.name}")
            Result.success(user)
        } catch (e: Exception) {
            Timber.e(e, "Login failed")
            Result.failure(e)
        }
    }
    
    /**
     * Register new user
     */
    suspend fun register(email: String, password: String, user: User): Result<User> {
        return try {
            // Create authentication account
            val authResult = auth.createUserWithEmailAndPassword(email, password).await()
            val userId = authResult.user?.uid ?: throw Exception("User ID not found")
            
            // Save user data to Firestore
            val newUser = user.copy(
                userId = userId,
                email = email,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            
            usersCollection.document(userId).set(newUser).await()
            
            Timber.d("Registration successful for user: ${newUser.name}")
            Result.success(newUser)
        } catch (e: Exception) {
            Timber.e(e, "Registration failed")
            Result.failure(e)
        }
    }
    
    /**
     * Send password reset email
     */
    suspend fun sendPasswordResetEmail(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email).await()
            Timber.d("Password reset email sent to: $email")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to send password reset email")
            Result.failure(e)
        }
    }
    
    /**
     * Get current user data
     */
    suspend fun getCurrentUserData(): Result<User> {
        return try {
            val userId = FirebaseHelper.getCurrentUserId()
            if (userId.isEmpty()) {
                throw Exception("No user logged in")
            }
            
            val userDoc = usersCollection.document(userId).get().await()
            val user = userDoc.toObject(User::class.java)
                ?: throw Exception("User data not found")
            
            Result.success(user)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch user data")
            Result.failure(e)
        }
    }
    
    /**
     * Update user data
     */
    suspend fun updateUser(user: User): Result<Unit> {
        return try {
            val updatedUser = user.copy(updatedAt = Timestamp.now())
            usersCollection.document(user.userId).set(updatedUser).await()
            Timber.d("User data updated for: ${user.name}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to update user data")
            Result.failure(e)
        }
    }
    
    /**
     * Logout current user
     */
    fun logout() {
        FirebaseHelper.signOut()
    }

    private suspend fun updateFcmToken(userId: String) {
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            usersCollection.document(userId)
                .set(mapOf("fcmToken" to token), SetOptions.merge())
                .await()
        }.onFailure { Timber.w(it, "Unable to update FCM token after login") }
    }
}
