package com.college.faceattendance.repositories

import android.content.Context
import com.college.faceattendance.database.AppDatabase
import com.college.faceattendance.database.entities.AttendanceEntity
import com.college.faceattendance.models.Attendance
import com.college.faceattendance.models.AttendanceSession
import com.college.faceattendance.models.Student
import com.college.faceattendance.utils.FirebaseHelper
import com.college.faceattendance.utils.NetworkHelper
import com.college.faceattendance.utils.OfflineSyncManager
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.*

/**
 * Repository for attendance operations
 */
class AttendanceRepository(private val context: Context? = null) {
    
    private val attendanceCollection = FirebaseHelper.getAttendanceCollection()
    private val sessionsCollection = FirebaseHelper.getSessionsCollection()
    private val studentRepository = StudentRepository(context)
    private val database = context?.let { AppDatabase.getInstance(it) }

    companion object {
        fun calculateTodayStats(totalStudents: Int, presentStudentIds: Set<String>): TodayStats {
            val presentCount = presentStudentIds.size.coerceAtMost(totalStudents.coerceAtLeast(0))
            val absentCount = (totalStudents - presentCount).coerceAtLeast(0)
            return TodayStats(
                totalStudents = totalStudents,
                presentCount = presentCount,
                absentCount = absentCount,
                attendancePercentage = if (totalStudents > 0) {
                    presentCount.toDouble() / totalStudents.toDouble() * 100
                } else 0.0
            )
        }
    }
    
    /**
     * Create attendance session
     */
    suspend fun createAttendanceSession(
        teacherId: String,
        teacherName: String,
        course: String,
        subject: String,
        semester: String
    ): Result<AttendanceSession> {
        return try {
            val sessionId = sessionsCollection.document().id
            
            // Get total students for this course and semester
            val studentsResult = studentRepository.getStudentsByCourseAndSemester(course, semester)
            val totalStudents = studentsResult.getOrNull()?.size ?: 0
            
            val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            
            val session = AttendanceSession(
                sessionId = sessionId,
                teacherId = teacherId,
                teacherName = teacherName,
                course = course,
                subject = subject,
                semester = semester,
                date = Timestamp.now(),
                startTime = currentTime,
                endTime = "",
                totalStudents = totalStudents,
                presentCount = 0,
                absentCount = 0,
                status = AttendanceSession.STATUS_ACTIVE,
                createdAt = Timestamp.now()
            )

            if (context != null && !NetworkHelper.isNetworkAvailable(context)) {
                Timber.i("Created offline attendance session: $sessionId")
                return Result.success(session)
            }
            
            sessionsCollection.document(sessionId).set(session).await()
            
            Timber.d("Attendance session created: $sessionId")
            Result.success(session)
        } catch (e: Exception) {
            Timber.e(e, "Failed to create attendance session")
            Result.failure(e)
        }
    }
    
    /**
     * Get attendance session by ID
     */
    suspend fun getSessionById(sessionId: String): Result<AttendanceSession> {
        return try {
            val doc = sessionsCollection.document(sessionId).get().await()
            val session = doc.toObject(AttendanceSession::class.java)
                ?: throw Exception("Session not found")
            
            Result.success(session)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch session")
            Result.failure(e)
        }
    }
    
    /**
     * Complete attendance session
     */
    suspend fun completeSession(sessionId: String): Result<Unit> {
        return try {
            val session = getSessionById(sessionId).getOrThrow()
            val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            
            val updatedSession = session.copy(
                status = AttendanceSession.STATUS_COMPLETED,
                endTime = currentTime,
                absentCount = session.totalStudents - session.presentCount
            )
            
            sessionsCollection.document(sessionId).set(updatedSession).await()
            
            Timber.d("Session completed: $sessionId")
            Result.success(Unit)
        } catch (e: Exception) {
            Timber.e(e, "Failed to complete session")
            Result.failure(e)
        }
    }
    
    /**
     * Mark attendance for a student
     */
    suspend fun markAttendance(
        student: Student,
        sessionId: String,
        markedBy: String,
        markedByRole: String,
        faceMatchConfidence: Float,
        deviceInfo: String = "",
        subject: String? = null
    ): Result<Attendance> {
        return try {
            val attendanceId = attendanceCollection.document().id
            val currentTime = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            val online = context == null || NetworkHelper.isNetworkAvailable(context)
            val session = if (online) getSessionById(sessionId).getOrThrow() else null
            
            val attendance = Attendance(
                attendanceId = attendanceId,
                studentId = student.studentId,
                studentName = student.fullName,
                enrollmentNumber = student.enrollmentNumber,
                course = student.course,
                subject = session?.subject ?: subject ?: "Offline session",
                semester = student.semester,
                date = Timestamp.now(),
                time = currentTime,
                status = Attendance.STATUS_PRESENT,
                markedBy = markedBy,
                markedByRole = markedByRole,
                faceMatchConfidence = faceMatchConfidence,
                location = null,
                deviceInfo = deviceInfo,
                createdAt = Timestamp.now()
            )

            if (!online) {
                OfflineSyncManager(context!!).enqueueAttendance(attendance, sessionId)
                Timber.i("Attendance queued offline for ${student.fullName}")
                return Result.success(attendance.copy(offlineApplied = true))
            }
            
            // Save attendance record
            attendanceCollection.document(attendanceId).set(attendance).await()
            
            // Update session present count
            updateSessionPresentCount(sessionId, session!!.presentCount + 1)
            
            // Update student attendance statistics
            studentRepository.updateAttendanceStats(student.studentId, increment = true)

            context?.let { appContext ->
                NotificationRepository(appContext).sendAttendanceMarkedNotification(
                    student.studentId,
                    student.fullName,
                    session.subject,
                    currentTime
                )
                NotificationRepository(appContext).checkAndSendLowAttendanceAlerts(
                    student.copy(
                        totalClasses = student.totalClasses + 1,
                        attendedClasses = student.attendedClasses + 1
                    )
                )
            }
            context?.let { OfflineSyncManager(it).cacheAttendance(attendance, sessionId) }
            
            Timber.d("Attendance marked for student: ${student.fullName}")
            Result.success(attendance)
        } catch (e: Exception) {
            Timber.e(e, "Failed to mark attendance")
            Result.failure(e)
        }
    }
    
    /**
     * Update session present count
     */
    private suspend fun updateSessionPresentCount(sessionId: String, newCount: Int) {
        try {
            sessionsCollection.document(sessionId)
                .update("presentCount", newCount)
                .await()
        } catch (e: Exception) {
            Timber.e(e, "Failed to update session present count")
        }
    }
    
    /**
     * Check if student already marked for today's session
     */
    suspend fun isStudentMarkedToday(studentId: String, subject: String): Result<Boolean> {
        val startOfDay = getStartOfDay()
        val endOfDay = getEndOfDay()
        return try {
            val querySnapshot = attendanceCollection
                .whereEqualTo("studentId", studentId)
                .whereEqualTo("subject", subject)
                .whereGreaterThanOrEqualTo("date", startOfDay)
                .whereLessThanOrEqualTo("date", endOfDay)
                .limit(1)
                .get()
                .await()
            
            Result.success(!querySnapshot.isEmpty)
        } catch (e: Exception) {
            val cached = database?.attendanceDao()?.getForStudent(studentId)?.map { it.toModel() }.orEmpty()
            if (cached.isNotEmpty()) {
                val subjectMatches = cached.any { it.subject == subject && it.date >= startOfDay && it.date <= endOfDay }
                return Result.success(subjectMatches)
            }
            Timber.e(e, "Failed to check student attendance")
            Result.failure(e)
        }
    }
    
    /**
     * Get attendance records for a student
     */
    suspend fun getAttendanceForStudent(studentId: String): Result<List<Attendance>> {
        return try {
            val querySnapshot = attendanceCollection
                .whereEqualTo("studentId", studentId)
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .await()
            
            val records = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Attendance::class.java)
            }
            
            database?.attendanceDao()?.insertAll(records.map { it.toEntity() })
            Timber.d("Fetched ${records.size} attendance records for student: $studentId")
            Result.success(records)
        } catch (e: Exception) {
            val cached = database?.attendanceDao()?.getForStudent(studentId)?.map { it.toModel() }.orEmpty()
            if (cached.isNotEmpty()) return Result.success(cached)
            Timber.e(e, "Failed to fetch attendance for student")
            Result.failure(e)
        }
    }
    
    /**
     * Get attendance records by filters
     */
    suspend fun getAttendanceByFilters(
        studentId: String? = null,
        subject: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ): Result<List<Attendance>> {
        return try {
            var query = attendanceCollection.orderBy("date", Query.Direction.DESCENDING)
            
            // Apply filters
            if (studentId != null) {
                query = query.whereEqualTo("studentId", studentId)
            }
            if (subject != null && subject.isNotEmpty()) {
                query = query.whereEqualTo("subject", subject)
            }
            if (startDate != null) {
                query = query.whereGreaterThanOrEqualTo("date", startDate)
            }
            if (endDate != null) {
                query = query.whereLessThanOrEqualTo("date", endDate)
            }
            
            val querySnapshot = query.get().await()
            
            val records = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Attendance::class.java)
            }
            
            database?.attendanceDao()?.insertAll(records.map { it.toEntity() })
            Timber.d("Fetched ${records.size} filtered attendance records")
            Result.success(records)
        } catch (e: Exception) {
            val cached = database?.attendanceDao()?.getAll()?.map { it.toModel() }.orEmpty().filter { record ->
                (studentId == null || record.studentId == studentId) &&
                    (subject.isNullOrBlank() || record.subject == subject) &&
                    (startDate == null || record.date >= startDate) &&
                    (endDate == null || record.date <= endDate)
            }
            if (cached.isNotEmpty()) return Result.success(cached)
            Timber.e(e, "Failed to fetch filtered attendance")
            Result.failure(e)
        }
    }
    
    /**
     * Get today's attendance statistics
     */
    suspend fun getTodayAttendanceStats(course: String, semester: String): Result<TodayStats> {
        return try {
            val startOfDay = getStartOfDay()
            val endOfDay = getEndOfDay()
            
            // Get total students
            val studentsResult = studentRepository.getStudentsByCourseAndSemester(course, semester)
            val totalStudents = studentsResult.getOrNull()?.size ?: 0
            
            // Get present students today
            val querySnapshot = attendanceCollection
                .whereEqualTo("course", course)
                .whereEqualTo("semester", semester)
                .whereGreaterThanOrEqualTo("date", startOfDay)
                .whereLessThanOrEqualTo("date", endOfDay)
                .get()
                .await()
            
            // Count unique students (in case multiple subjects)
            val uniqueStudentIds = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Attendance::class.java)?.studentId
            }.toSet()
            
            val stats = calculateTodayStats(totalStudents, uniqueStudentIds)
            
            Timber.d("Today's stats: Total=$totalStudents, Present=${stats.presentCount}, Absent=${stats.absentCount}")
            Result.success(stats)
        } catch (e: Exception) {
            val cachedStudents = studentRepository.getStudentsByCourseAndSemester(course, semester)
                .getOrNull()
                .orEmpty()
            val cachedAttendance = database?.attendanceDao()?.getAll()
                ?.map { it.toModel() }
                ?.filter { it.course == course && it.semester == semester && it.date >= getStartOfDay() && it.date <= getEndOfDay() }
                .orEmpty()
            if (cachedStudents.isNotEmpty() || cachedAttendance.isNotEmpty()) {
                val totalStudents = cachedStudents.size
                return Result.success(
                    calculateTodayStats(totalStudents, cachedAttendance.map { it.studentId }.toSet())
                )
            }
            Timber.e(e, "Failed to fetch today's stats")
            Result.failure(e)
        }
    }
    
    /**
     * Get all sessions
     */
    suspend fun getAllSessions(): Result<List<AttendanceSession>> {
        return try {
            val querySnapshot = sessionsCollection
                .orderBy("date", Query.Direction.DESCENDING)
                .get()
                .await()
            
            val sessions = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(AttendanceSession::class.java)
            }
            
            Timber.d("Fetched ${sessions.size} sessions")
            Result.success(sessions)
        } catch (e: Exception) {
            Timber.e(e, "Failed to fetch sessions")
            Result.failure(e)
        }
    }
    
    /**
     * Observe today's attendance with real-time updates
     */
    fun observeTodayAttendance(course: String, semester: String): Flow<TodayStats> = callbackFlow {
        val startOfDay = getStartOfDay()
        val endOfDay = getEndOfDay()
        
        val listener = attendanceCollection
            .whereEqualTo("course", course)
            .whereEqualTo("semester", semester)
            .whereGreaterThanOrEqualTo("date", startOfDay)
            .whereLessThanOrEqualTo("date", endOfDay)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Timber.e(error, "Error observing today's attendance")
                    close(error)
                    return@addSnapshotListener
                }
                
                // Calculate stats from snapshot
                val uniqueStudentIds = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Attendance::class.java)?.studentId
                }?.toSet() ?: emptySet()
                
                val presentCount = uniqueStudentIds.size
                
                // We need to get total students separately (not real-time for simplicity)
                // You can enhance this by also observing students collection
                trySend(TodayStats(0, presentCount, 0, 0.0))
            }
        
        awaitClose { listener.remove() }
    }
    
    /**
     * Helper: Get start of today
     */
    private fun getStartOfDay(): Timestamp {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        return Timestamp(calendar.time)
    }
    
    /**
     * Helper: Get end of today
     */
    private fun getEndOfDay(): Timestamp {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        calendar.set(Calendar.MILLISECOND, 999)
        return Timestamp(calendar.time)
    }
    
    /**
     * Data class for today's statistics
     */
    data class TodayStats(
        val totalStudents: Int,
        val presentCount: Int,
        val absentCount: Int,
        val attendancePercentage: Double
    )

    private fun AttendanceEntity.toModel() = Attendance(
        attendanceId = id,
        studentId = studentId,
        studentName = studentName,
        enrollmentNumber = enrollmentNumber,
        course = course,
        subject = subject,
        semester = semester,
        date = Timestamp(Date(timestamp)),
        time = date,
        status = status,
        markedBy = markedBy,
        faceMatchConfidence = confidence.toFloat()
    )

    private fun Attendance.toEntity() = AttendanceEntity(
        id = attendanceId,
        studentId = studentId,
        studentName = studentName,
        enrollmentNumber = enrollmentNumber,
        sessionId = "",
        course = course,
        subject = subject,
        semester = semester,
        status = status,
        timestamp = date.toDate().time,
        date = time,
        confidence = faceMatchConfidence.toDouble(),
        markedBy = markedBy,
        syncStatus = "synced"
    )
}
