package com.college.faceattendance.utils

import android.content.Context
import com.college.faceattendance.database.AppDatabase
import com.college.faceattendance.database.entities.AttendanceEntity
import com.college.faceattendance.database.entities.PendingAttendanceEntity
import com.college.faceattendance.models.Attendance
import com.college.faceattendance.repositories.NotificationRepository
import com.college.faceattendance.repositories.StudentRepository
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/** Stores attendance locally while offline and retries it once connectivity returns. */
class OfflineSyncManager(context: Context) {
    private val appContext = context.applicationContext
    private val database = AppDatabase.getInstance(appContext)
    private val firestore = FirebaseHelper.firestore

    suspend fun cacheAttendance(
        attendance: Attendance,
        sessionId: String = "",
        syncStatus: String = "synced"
    ) {
        database.attendanceDao().insert(attendance.toEntity(sessionId, syncStatus))
    }

    suspend fun enqueueAttendance(attendance: Attendance, sessionId: String = "") {
        database.attendanceDao().insert(attendance.toEntity(sessionId, "pending"))
        database.pendingAttendanceDao().insert(
            PendingAttendanceEntity(
                id = attendance.attendanceId,
                studentId = attendance.studentId,
                studentName = attendance.studentName,
                enrollmentNumber = attendance.enrollmentNumber,
                course = attendance.course,
                subject = attendance.subject,
                semester = attendance.semester,
                sessionId = sessionId,
                status = attendance.status,
                markedBy = attendance.markedBy,
                markedByRole = attendance.markedByRole,
                confidence = attendance.faceMatchConfidence,
                deviceInfo = attendance.deviceInfo,
                timestamp = attendance.date.toDate().time,
                date = attendance.time,
                queuedAt = System.currentTimeMillis()
            )
        )
        database.studentDao().findById(attendance.studentId)?.let { student ->
            val totalClasses = student.totalClasses + 1
            val attendedClasses = student.attendedClasses +
                if (attendance.status == Attendance.STATUS_PRESENT) 1 else 0
            database.studentDao().insert(
                student.copy(
                    totalClasses = totalClasses,
                    attendedClasses = attendedClasses,
                    attendancePercentage = if (totalClasses > 0) {
                        attendedClasses.toDouble() / totalClasses * 100
                    } else 0.0,
                    updatedAt = System.currentTimeMillis(),
                    syncStatus = "pending"
                )
            )
        }
        OfflineAttendanceSyncWorker.schedule(appContext)
    }

    suspend fun syncPendingAttendance(): Int {
        if (!NetworkHelper.isNetworkAvailable(appContext)) return 0

        var synced = 0
        database.pendingAttendanceDao().getAll().forEach { operation ->
            try {
                val attendance = operation.toModel()
                RetryHelper.withRetry {
                    applyPendingAttendance(operation, attendance)
                        .await()
                }
                database.attendanceDao().insert(attendance.copy(offlineApplied = true).toEntity(operation.sessionId, "synced"))
                database.pendingAttendanceDao().delete(operation)
                sendDeferredNotifications(attendance)
                synced++
            } catch (e: Exception) {
                database.pendingAttendanceDao().recordFailure(
                    operation.id,
                    operation.attempts + 1,
                    e.message.orEmpty().take(500)
                )
                Timber.e(e, "Failed to sync pending attendance: ${operation.id}")
            }
        }
        return synced
    }

    suspend fun pendingCount(): Int = database.pendingAttendanceDao().count()

    private fun applyPendingAttendance(
        operation: PendingAttendanceEntity,
        attendance: Attendance
    ) = firestore.runTransaction { transaction ->
        val attendanceRef = firestore.collection(Constants.COLLECTION_ATTENDANCE).document(operation.id)
        val existing = transaction.get(attendanceRef)
        val alreadyApplied = existing.getBoolean("offlineApplied") ?: false
        val sessionRef = if (operation.sessionId.isNotBlank()) {
            firestore.collection(Constants.COLLECTION_ATTENDANCE_SESSIONS).document(operation.sessionId)
        } else {
            null
        }
        val session = sessionRef?.let { transaction.get(it) }
        val studentRef = firestore.collection(Constants.COLLECTION_STUDENTS).document(operation.studentId)
        val student = transaction.get(studentRef)

        if (!existing.exists()) {
            transaction.set(attendanceRef, attendance.copy(offlineApplied = true))
        }

        if (!alreadyApplied) {
            if (sessionRef != null && session?.exists() == true) {
                transaction.update(sessionRef, "presentCount", FieldValue.increment(1))
            }

            if (student.exists()) {
                val total = (student.getLong("totalClasses") ?: 0L) + 1L
                val attended = (student.getLong("attendedClasses") ?: 0L) +
                    if (attendance.status == Attendance.STATUS_PRESENT) 1L else 0L
                transaction.update(
                    studentRef,
                    mapOf(
                        "totalClasses" to total,
                        "attendedClasses" to attended,
                        "attendancePercentage" to if (total > 0) attended.toDouble() / total * 100 else 0.0,
                        "updatedAt" to Timestamp.now()
                    )
                )
            }
            if (existing.exists()) {
                transaction.update(attendanceRef, "offlineApplied", true)
            }
        }
        null
    }

    private suspend fun sendDeferredNotifications(attendance: Attendance) {
        runCatching {
            val repository = NotificationRepository(appContext)
            repository.sendAttendanceMarkedNotification(
                attendance.studentId,
                attendance.studentName,
                attendance.subject,
                attendance.time
            )
            StudentRepository(appContext).getStudentById(attendance.studentId).getOrNull()?.let {
                repository.checkAndSendLowAttendanceAlerts(it)
            }
        }.onFailure { Timber.w(it, "Deferred notification could not be queued") }
    }

    private fun Attendance.toEntity(sessionId: String, syncStatus: String) = AttendanceEntity(
        id = attendanceId,
        studentId = studentId,
        studentName = studentName,
        enrollmentNumber = enrollmentNumber,
        sessionId = sessionId,
        course = course,
        subject = subject,
        semester = semester,
        status = status,
        timestamp = date.toDate().time,
        date = time,
        confidence = faceMatchConfidence.toDouble(),
        markedBy = markedBy,
        syncStatus = syncStatus
    )

    private fun PendingAttendanceEntity.toModel() = Attendance(
        attendanceId = id,
        studentId = studentId,
        studentName = studentName,
        enrollmentNumber = enrollmentNumber,
        course = course,
        subject = subject,
        semester = semester,
        date = Timestamp(java.util.Date(timestamp)),
        time = date,
        status = status,
        markedBy = markedBy,
        markedByRole = markedByRole,
        faceMatchConfidence = confidence,
        deviceInfo = deviceInfo,
        offlineApplied = true,
        createdAt = Timestamp(java.util.Date(timestamp))
    )
}
