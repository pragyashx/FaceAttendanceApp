package com.college.faceattendance.repositories

import com.college.faceattendance.models.Course
import com.college.faceattendance.models.Subject
import com.college.faceattendance.utils.FirebaseHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Repository for course and subject operations
 */
class CourseRepository {
    
    private val coursesCollection = FirebaseHelper.getCoursesCollection()
    private val subjectsCollection = FirebaseHelper.getSubjectsCollection()
    
    /**
     * Get all active courses
     */
    suspend fun getAllCourses(): Result<List<Course>> {
        return try {
            val querySnapshot = coursesCollection
                .whereEqualTo("active", true)
                .orderBy("courseName", Query.Direction.ASCENDING)
                .get()
                .await()
            
            val courses = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Course::class.java)
            }
            
            Timber.d("Fetched ${courses.size} courses")
            Result.success(courses)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch courses")
            Result.failure(e)
        }
    }
    
    /**
     * Get course by ID
     */
    suspend fun getCourseById(courseId: String): Result<Course> {
        return try {
            val doc = coursesCollection.document(courseId).get().await()
            val course = doc.toObject(Course::class.java)
                ?: throw Exception("Course not found")
            
            Result.success(course)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch course")
            Result.failure(e)
        }
    }
    
    /**
     * Get course by name
     */
    suspend fun getCourseByName(courseName: String): Result<Course> {
        return try {
            val querySnapshot = coursesCollection
                .whereEqualTo("courseName", courseName)
                .limit(1)
                .get()
                .await()
            
            if (querySnapshot.isEmpty) {
                throw Exception("Course not found")
            }
            
            val course = querySnapshot.documents[0].toObject(Course::class.java)
                ?: throw Exception("Failed to parse course data")
            
            Result.success(course)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch course by name")
            Result.failure(e)
        }
    }
    
    /**
     * Create new course
     */
    suspend fun createCourse(course: Course): Result<Course> {
        return try {
            val courseId = coursesCollection.document().id
            val newCourse = course.copy(
                courseId = courseId,
                createdAt = Timestamp.now()
            )
            
            coursesCollection.document(courseId).set(newCourse).await()
            
            Timber.d("Course created: ${newCourse.courseName}")
            Result.success(newCourse)
        } catch (e: Exception) {
            Timber.e(e, "Failed to create course")
            Result.failure(e)
        }
    }
    
    /**
     * Get all subjects for a course and semester
     */
    suspend fun getSubjectsByCourseAndSemester(course: String, semester: String): Result<List<Subject>> {
        return try {
            val querySnapshot = subjectsCollection
                .whereEqualTo("course", course)
                .whereEqualTo("semester", semester)
                .whereEqualTo("active", true)
                .orderBy("subjectName", Query.Direction.ASCENDING)
                .get()
                .await()
            
            val subjects = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Subject::class.java)
            }
            
            Timber.d("Fetched ${subjects.size} subjects for $course - Semester $semester")
            Result.success(subjects)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch subjects")
            Result.failure(e)
        }
    }
    
    /**
     * Get all subjects for a course
     */
    suspend fun getSubjectsByCourse(course: String): Result<List<Subject>> {
        return try {
            val querySnapshot = subjectsCollection
                .whereEqualTo("course", course)
                .whereEqualTo("active", true)
                .orderBy("subjectName", Query.Direction.ASCENDING)
                .get()
                .await()
            
            val subjects = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Subject::class.java)
            }
            
            Timber.d("Fetched ${subjects.size} subjects for $course")
            Result.success(subjects)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch subjects")
            Result.failure(e)
        }
    }
    
    /**
     * Create new subject
     */
    suspend fun createSubject(subject: Subject): Result<Subject> {
        return try {
            val subjectId = subjectsCollection.document().id
            val newSubject = subject.copy(
                subjectId = subjectId,
                teacherId = FirebaseHelper.getCurrentUserId(),
                createdAt = Timestamp.now()
            )
            
            subjectsCollection.document(subjectId).set(newSubject).await()
            
            Timber.d("Subject created: ${newSubject.subjectName}")
            Result.success(newSubject)
        } catch (e: Exception) {
            Timber.e(e, "Failed to create subject")
            Result.failure(e)
        }
    }
    
    /**
     * Get semesters for a course
     */
    fun getSemestersForCourse(course: Course): List<String> {
        return (1..course.totalSemesters).map { "Semester $it" }
    }
    
    /**
     * Get semester numbers as list
     */
    fun getSemesterNumbers(totalSemesters: Int): List<String> {
        return (1..totalSemesters).map { it.toString() }
    }
}
