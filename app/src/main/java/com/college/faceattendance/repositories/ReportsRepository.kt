package com.college.faceattendance.repositories

import com.college.faceattendance.models.Attendance
import com.college.faceattendance.models.Student
import com.college.faceattendance.utils.FirebaseHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.util.*

/**
 * Repository for reports and analytics
 */
class ReportsRepository {
    
    private val attendanceCollection = FirebaseHelper.getAttendanceCollection()
    private val studentsCollection = FirebaseHelper.getStudentsCollection()

    companion object {
        fun calculateAttendancePercentage(presentCount: Int, totalCount: Int): Double {
            return if (totalCount > 0) presentCount.toDouble() / totalCount.toDouble() * 100 else 0.0
        }
    }
    
    /**
     * Get attendance summary by course
     */
    suspend fun getAttendanceSummaryByCourse(
        course: String? = null,
        subject: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ): Result<AttendanceSummary> {
        return try {
            var query = attendanceCollection as Query
            
            // Apply filters
            if (course != null && course.isNotEmpty()) {
                query = query.whereEqualTo("course", course)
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
            
            val attendanceRecords = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Attendance::class.java)
            }
            
            // Get total students for the course
            val totalStudents = if (course != null) {
                getStudentsCountByCourse(course)
            } else {
                studentsCollection.get().await().size()
            }
            
            // Calculate statistics
            val presentCount = attendanceRecords.count { it.status == Attendance.STATUS_PRESENT }
            val absentCount = (totalStudents - presentCount).coerceAtLeast(0)
            val lateCount = attendanceRecords.count { it.status == Attendance.STATUS_LATE }
            
            val attendancePercentage = calculateAttendancePercentage(presentCount, totalStudents)
            
            val summary = AttendanceSummary(
                totalStudents = totalStudents,
                presentCount = presentCount,
                absentCount = absentCount,
                lateCount = lateCount,
                attendancePercentage = attendancePercentage
            )
            
            Timber.d("Attendance summary: $summary")
            Result.success(summary)
        } catch (e: Exception) {
            Timber.e(e, "Failed to get attendance summary")
            Result.failure(e)
        }
    }
    
    /**
     * Get student-wise attendance report
     */
    suspend fun getStudentWiseReport(
        course: String? = null,
        subject: String? = null,
        semester: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ): Result<List<StudentAttendanceReport>> {
        return try {
            // Get students based on filters
            var studentsQuery = studentsCollection as Query
            
            if (course != null && course.isNotEmpty()) {
                studentsQuery = studentsQuery.whereEqualTo("course", course)
            }
            if (semester != null && semester.isNotEmpty()) {
                studentsQuery = studentsQuery.whereEqualTo("semester", semester)
            }
            
            val studentsSnapshot = studentsQuery.get().await()
            val students = studentsSnapshot.documents.mapNotNull { doc ->
                doc.toObject(Student::class.java)
            }
            
            // Get attendance for each student
            val reports = students.map { student ->
                val attendanceResult = getAttendanceForStudent(
                    studentId = student.studentId,
                    subject = subject,
                    startDate = startDate,
                    endDate = endDate
                )
                
                val attendanceRecords = attendanceResult.getOrNull() ?: emptyList()
                val presentCount = attendanceRecords.count { it.status == Attendance.STATUS_PRESENT }
                val absentCount = student.totalClasses - presentCount
                val attendancePercentage = calculateAttendancePercentage(presentCount, student.totalClasses)
                
                StudentAttendanceReport(
                    studentId = student.studentId,
                    studentName = student.fullName,
                    enrollmentNumber = student.enrollmentNumber,
                    course = student.course,
                    semester = student.semester,
                    totalClasses = student.totalClasses,
                    presentCount = presentCount,
                    absentCount = absentCount,
                    attendancePercentage = attendancePercentage
                )
            }
            
            Timber.d("Generated student-wise report for ${reports.size} students")
            Result.success(reports)
        } catch (e: Exception) {
            Timber.e(e, "Failed to generate student-wise report")
            Result.failure(e)
        }
    }
    
    /**
     * Get subject-wise attendance report
     */
    suspend fun getSubjectWiseReport(
        course: String? = null,
        semester: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ): Result<List<SubjectAttendanceReport>> {
        return try {
            var query = attendanceCollection as Query
            
            // Apply filters
            if (course != null && course.isNotEmpty()) {
                query = query.whereEqualTo("course", course)
            }
            if (semester != null && semester.isNotEmpty()) {
                query = query.whereEqualTo("semester", semester)
            }
            if (startDate != null) {
                query = query.whereGreaterThanOrEqualTo("date", startDate)
            }
            if (endDate != null) {
                query = query.whereLessThanOrEqualTo("date", endDate)
            }
            
            val querySnapshot = query.get().await()
            
            val attendanceRecords = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Attendance::class.java)
            }
            
            // Group by subject
            val groupedBySubject = attendanceRecords.groupBy { it.subject }
            
            val reports = groupedBySubject.map { (subject, records) ->
                val uniqueStudents = records.map { it.studentId }.toSet()
                val presentCount = records.count { it.status == Attendance.STATUS_PRESENT }
                val totalClasses = records.size
                val attendancePercentage = calculateAttendancePercentage(presentCount, totalClasses)
                
                SubjectAttendanceReport(
                    subject = subject,
                    totalStudents = uniqueStudents.size,
                    totalClasses = totalClasses,
                    presentCount = presentCount,
                    attendancePercentage = attendancePercentage
                )
            }
            
            Timber.d("Generated subject-wise report for ${reports.size} subjects")
            Result.success(reports)
        } catch (e: Exception) {
            Timber.e(e, "Failed to generate subject-wise report")
            Result.failure(e)
        }
    }
    
    /**
     * Get attendance for a specific student with filters
     */
    private suspend fun getAttendanceForStudent(
        studentId: String,
        subject: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ): Result<List<Attendance>> {
        return try {
            var query = attendanceCollection.whereEqualTo("studentId", studentId)
            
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
            
            Result.success(records)
        } catch (e: Exception) {
            Timber.e(e, "Failed to get attendance for student")
            Result.failure(e)
        }
    }
    
    /**
     * Get students count by course
     */
    private suspend fun getStudentsCountByCourse(course: String): Int {
        return try {
            val querySnapshot = studentsCollection
                .whereEqualTo("course", course)
                .get()
                .await()
            
            querySnapshot.size()
        } catch (e: Exception) {
            Timber.e(e, "Failed to get students count")
            0
        }
    }
    
    /**
     * Get defaulters list (students with attendance < threshold)
     */
    suspend fun getDefaultersList(
        threshold: Double = 75.0,
        course: String? = null,
        semester: String? = null
    ): Result<List<StudentAttendanceReport>> {
        return try {
            var query = studentsCollection as Query
            
            if (course != null && course.isNotEmpty()) {
                query = query.whereEqualTo("course", course)
            }
            if (semester != null && semester.isNotEmpty()) {
                query = query.whereEqualTo("semester", semester)
            }
            
            val querySnapshot = query.get().await()
            
            val students = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Student::class.java)
            }
            
            // Filter students below threshold
            val defaulters = students.filter { student ->
                student.attendancePercentage < threshold
            }.map { student ->
                StudentAttendanceReport(
                    studentId = student.studentId,
                    studentName = student.fullName,
                    enrollmentNumber = student.enrollmentNumber,
                    course = student.course,
                    semester = student.semester,
                    totalClasses = student.totalClasses,
                    presentCount = student.attendedClasses,
                    absentCount = student.totalClasses - student.attendedClasses,
                    attendancePercentage = student.attendancePercentage
                )
            }.sortedBy { it.attendancePercentage }
            
            Timber.d("Found ${defaulters.size} defaulters below $threshold%")
            Result.success(defaulters)
        } catch (e: Exception) {
            Timber.e(e, "Failed to get defaulters list")
            Result.failure(e)
        }
    }
    
    /**
     * Get top performers list
     */
    suspend fun getTopPerformers(
        limit: Int = 10,
        course: String? = null,
        semester: String? = null
    ): Result<List<StudentAttendanceReport>> {
        return try {
            var query = studentsCollection as Query
            if (course != null && course.isNotEmpty()) {
                query = query.whereEqualTo("course", course)
            }
            if (semester != null && semester.isNotEmpty()) {
                query = query.whereEqualTo("semester", semester)
            }
            query = query.orderBy("attendancePercentage", Query.Direction.DESCENDING)
                .limit(limit.toLong())
            
            val querySnapshot = query.get().await()
            
            val topPerformers = querySnapshot.documents.mapNotNull { doc ->
                doc.toObject(Student::class.java)
            }.map { student ->
                StudentAttendanceReport(
                    studentId = student.studentId,
                    studentName = student.fullName,
                    enrollmentNumber = student.enrollmentNumber,
                    course = student.course,
                    semester = student.semester,
                    totalClasses = student.totalClasses,
                    presentCount = student.attendedClasses,
                    absentCount = student.totalClasses - student.attendedClasses,
                    attendancePercentage = student.attendancePercentage
                )
            }
            
            Timber.d("Found ${topPerformers.size} top performers")
            Result.success(topPerformers)
        } catch (e: Exception) {
            Timber.e(e, "Failed to get top performers")
            Result.failure(e)
        }
    }
    
    /**
     * Get date range for reports
     */
    fun getDateRange(rangeType: DateRangeType): Pair<Timestamp, Timestamp> {
        val calendar = Calendar.getInstance()
        val endDate = Timestamp.now()
        
        when (rangeType) {
            DateRangeType.LAST_WEEK -> {
                calendar.add(Calendar.DAY_OF_YEAR, -7)
            }
            DateRangeType.LAST_MONTH -> {
                calendar.add(Calendar.MONTH, -1)
            }
            DateRangeType.LAST_3_MONTHS -> {
                calendar.add(Calendar.MONTH, -3)
            }
            DateRangeType.LAST_6_MONTHS -> {
                calendar.add(Calendar.MONTH, -6)
            }
            DateRangeType.LAST_YEAR -> {
                calendar.add(Calendar.YEAR, -1)
            }
            DateRangeType.ALL_TIME -> {
                calendar.set(2020, 0, 1) // Set to a very old date
            }
        }
        
        val startDate = Timestamp(calendar.time)
        return Pair(startDate, endDate)
    }
    
    /**
     * Data classes for report models
     */
    data class AttendanceSummary(
        val totalStudents: Int,
        val presentCount: Int,
        val absentCount: Int,
        val lateCount: Int,
        val attendancePercentage: Double
    )
    
    data class StudentAttendanceReport(
        val studentId: String,
        val studentName: String,
        val enrollmentNumber: String,
        val course: String,
        val semester: String,
        val totalClasses: Int,
        val presentCount: Int,
        val absentCount: Int,
        val attendancePercentage: Double
    )
    
    data class SubjectAttendanceReport(
        val subject: String,
        val totalStudents: Int,
        val totalClasses: Int,
        val presentCount: Int,
        val attendancePercentage: Double
    )
    
    enum class DateRangeType {
        LAST_WEEK,
        LAST_MONTH,
        LAST_3_MONTHS,
        LAST_6_MONTHS,
        LAST_YEAR,
        ALL_TIME
    }
}
