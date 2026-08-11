package com.college.faceattendance.repositories

import android.content.Context
import com.college.faceattendance.database.AppDatabase
import com.college.faceattendance.database.entities.StudentEntity
import com.college.faceattendance.models.Student
import com.college.faceattendance.utils.FirebaseHelper
import com.college.faceattendance.utils.PasswordHasher
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Repository for student CRUD operations
 */
class StudentRepository(context: Context? = null) {
    
    private val studentsCollection = FirebaseHelper.getStudentsCollection()
    private val database = context?.let { AppDatabase.getInstance(it) }

    companion object {
        data class AttendanceStats(
            val totalClasses: Int,
            val attendedClasses: Int,
            val percentage: Double
        )

        fun calculateAttendanceStats(
            totalClasses: Int,
            attendedClasses: Int,
            increment: Boolean
        ): AttendanceStats {
            val newTotal = totalClasses + 1
            val newAttended = if (increment) attendedClasses + 1 else attendedClasses
            return AttendanceStats(
                totalClasses = newTotal,
                attendedClasses = newAttended,
                percentage = newAttended.toDouble() / newTotal.toDouble() * 100
            )
        }
    }
    
    /**
     * Create new student
     */
    suspend fun createStudent(student: Student, password: String): Result<Student> {
        return try {
            // Generate unique student ID
            val studentId = studentsCollection.document().id
            
            // Hash password
            val passwordHash = hashPassword(password)
            
            // Create student with hashed password
            val newStudent = student.copy(
                studentId = studentId,
                passwordHash = passwordHash,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now(),
                createdBy = FirebaseHelper.getCurrentUserId()
            )
            
            // Save to Firestore
            studentsCollection.document(studentId).set(newStudent).await()
            
            Timber.d("Student created successfully: ${newStudent.fullName}")
            Result.success(newStudent)
        } catch (e: Exception) {
            Timber.e(e, "Failed to create student")
            Result.failure(e)
        }
    }
    
    /**
     * Get student by ID
     */
    suspend fun getStudentById(studentId: String): Result<Student> {
        return try {
            val doc = studentsCollection.document(studentId).get().await()
            val student = doc.toObject(Student::class.java)?.copy(studentId = doc.id)
                ?: throw Exception("Student not found")
            
            cacheStudent(student)
            Result.success(student)
        } catch (e: Exception) {
            val cachedStudent = database?.studentDao()?.findById(studentId)?.toModel()
            if (cachedStudent != null) return Result.success(cachedStudent)
            Timber.e(e, "Failed to fetch student")
            Result.failure(e)
        }
    }
    
    /**
     * Get student by enrollment number
     */
    suspend fun getStudentByEnrollment(enrollmentNumber: String): Result<Student> {
        return try {
            val querySnapshot = studentsCollection
                .whereEqualTo("enrollmentNumber", enrollmentNumber)
                .limit(1)
                .get()
                .await()
            
            if (querySnapshot.isEmpty) {
                throw Exception("Student not found")
            }
            
            val student = querySnapshot.documents[0].toObject(Student::class.java)
                ?.copy(studentId = querySnapshot.documents[0].id)
                ?: throw Exception("Failed to parse student data")
            cacheStudent(student)
            Result.success(student)
        } catch (e: Exception) {
            val cachedStudent = database?.studentDao()?.findByEnrollment(enrollmentNumber)?.toModel()
            if (cachedStudent != null) return Result.success(cachedStudent)
            Timber.e(e, "Failed to fetch student by enrollment")
            Result.failure(e)
        }
    }
    
    /**
     * Get all students
     */
    suspend fun getAllStudents(): Result<List<Student>> {
        return try {
            val querySnapshot = studentsCollection
                .orderBy("fullName", Query.Direction.ASCENDING)
                .get()
                .await()
            
            val students = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Student::class.java)?.copy(studentId = doc.id)
            }
            
            Timber.d("Fetched ${students.size} students")
            cacheStudents(students)
            Result.success(students)
        } catch (e: Exception) {
            val cachedStudents = database?.studentDao()?.getAll()?.map { it.toModel() }.orEmpty()
            if (cachedStudents.isNotEmpty()) return Result.success(cachedStudents)
            Timber.e(e, "Failed to fetch all students")
            Result.failure(e)
        }
    }
    
    /**
     * Get students by course and semester
     */
    suspend fun getStudentsByCourseAndSemester(course: String, semester: String): Result<List<Student>> {
        return try {
            val querySnapshot = studentsCollection
                .whereEqualTo("course", course)
                .whereEqualTo("semester", semester)
                .orderBy("fullName", Query.Direction.ASCENDING)
                .get()
                .await()
            
            val students = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Student::class.java)?.copy(studentId = doc.id)
            }
            
            Timber.d("Fetched ${students.size} students for $course - Semester $semester")
            cacheStudents(students)
            Result.success(students)
        } catch (e: Exception) {
            val cachedStudents = database?.studentDao()?.getAll()
                ?.map { it.toModel() }
                ?.filter { it.course == course && it.semester == semester }
                .orEmpty()
            if (cachedStudents.isNotEmpty()) return Result.success(cachedStudents)
            Timber.e(e, "Failed to fetch students by course and semester")
            Result.failure(e)
        }
    }
    
    /**
     * Get enrolled students (face enrolled)
     */
    suspend fun getEnrolledStudents(course: String, semester: String): Result<List<Student>> {
        return try {
            val querySnapshot = studentsCollection
                .whereEqualTo("course", course)
                .whereEqualTo("semester", semester)
                .whereEqualTo("faceEnrolled", true)
                .get()
                .await()
            
            val students = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Student::class.java)?.copy(studentId = doc.id)
            }
            
            Timber.d("Fetched ${students.size} enrolled students")
            cacheStudents(students)
            Result.success(students)
        } catch (e: Exception) {
            val cachedStudents = database?.studentDao()
                ?.getEnrolledByCourseAndSemester(course, semester)
                ?.map { it.toModel() }
                .orEmpty()
            if (cachedStudents.isNotEmpty()) return Result.success(cachedStudents)
            Timber.e(e, "Failed to fetch enrolled students")
            Result.failure(e)
        }
    }
    
    /**
     * Update student
     */
    suspend fun updateStudent(student: Student): Result<Unit> {
        return try {
            val updatedStudent = student.copy(updatedAt = Timestamp.now())
            studentsCollection.document(student.studentId).set(updatedStudent).await()
            cacheStudent(updatedStudent)
            
            Timber.d("Student updated successfully: ${student.fullName}")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to update student")
            Result.failure(e)
        }
    }
    
    /**
     * Update student attendance statistics
     */
    suspend fun updateAttendanceStats(studentId: String, increment: Boolean = true): Result<Unit> {
        return try {
            val student = getStudentById(studentId).getOrThrow()
            
            val stats = calculateAttendanceStats(
                student.totalClasses,
                student.attendedClasses,
                increment
            )

            val updatedStudent = student.copy(
                totalClasses = stats.totalClasses,
                attendedClasses = stats.attendedClasses,
                attendancePercentage = stats.percentage,
                updatedAt = Timestamp.now()
            )
            
            studentsCollection.document(studentId).set(updatedStudent).await()
            cacheStudent(updatedStudent)
            
            Timber.d("Attendance stats updated for student: $studentId")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to update attendance stats")
            Result.failure(e)
        }
    }
    
    /**
     * Delete student
     */
    suspend fun deleteStudent(studentId: String): Result<Unit> {
        return try {
            // Get student data first to delete face images from storage
            val student = getStudentById(studentId).getOrNull()
            
            // Delete profile image from storage
            if (student != null && student.profileImageUrl.isNotEmpty()) {
                FirebaseHelper.deleteFile(student.profileImageUrl)
            }
            
            // Delete face images from storage
            student?.faceImageUrls?.forEach { imageUrl ->
                FirebaseHelper.deleteFile(imageUrl)
            }
            
            // Delete student document
            studentsCollection.document(studentId).delete().await()
            
            Timber.d("Student deleted successfully: $studentId")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to delete student")
            Result.failure(e)
        }
    }
    
    /**
     * Search students by name or enrollment
     */
    suspend fun searchStudents(query: String): Result<List<Student>> {
        return try {
            // Get all students first (Firebase doesn't support LIKE queries)
            val allStudents = getAllStudents().getOrThrow()
            
            // Filter locally
            val filtered = allStudents.filter { student ->
                student.fullName.contains(query, ignoreCase = true) ||
                student.enrollmentNumber.contains(query, ignoreCase = true)
            }
            
            Timber.d("Search returned ${filtered.size} results for query: $query")
            Result.success(filtered)
        } catch (e: Exception) {
            Timber.e(e, "Failed to search students")
            Result.failure(e)
        }
    }
    
    /**
     * Observe all students with real-time updates
     */
    fun observeAllStudents(): Flow<List<Student>> = callbackFlow {
        val listener = studentsCollection
            .orderBy("fullName", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Timber.e(error, "Error observing students")
                    close(error)
                    return@addSnapshotListener
                }
                
                val students = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Student::class.java)?.copy(studentId = doc.id)
                } ?: emptyList()
                
                trySend(students)
            }
        
        awaitClose { listener.remove() }
    }
    
    /**
     * Hash password using SHA-256
     */
    private fun hashPassword(password: String): String {
        return PasswordHasher.sha256(password)
    }

    private suspend fun cacheStudent(student: Student) {
        database?.studentDao()?.insert(student.toEntity("synced"))
    }

    private suspend fun cacheStudents(students: List<Student>) {
        if (students.isNotEmpty()) database?.studentDao()?.insertAll(students.map { it.toEntity("synced") })
    }

    private fun Student.toEntity(syncStatus: String) = StudentEntity(
        id = studentId,
        name = fullName,
        enrollmentNumber = enrollmentNumber,
        email = "",
        phone = "",
        course = course,
        semester = semester,
        photoUrl = profileImageUrl,
        faceEnrolled = faceEnrolled,
        totalClasses = totalClasses,
        attendedClasses = attendedClasses,
        attendancePercentage = attendancePercentage,
        createdAt = createdAt.toDate().time,
        updatedAt = updatedAt.toDate().time,
        syncStatus = syncStatus
    )

    private fun StudentEntity.toModel() = Student(
        studentId = id,
        fullName = name,
        enrollmentNumber = enrollmentNumber,
        course = course,
        semester = semester,
        faceEnrolled = faceEnrolled,
        totalClasses = totalClasses,
        attendedClasses = attendedClasses,
        attendancePercentage = attendancePercentage,
        profileImageUrl = photoUrl,
        createdAt = Timestamp(java.util.Date(createdAt)),
        updatedAt = Timestamp(java.util.Date(updatedAt))
    )
}
