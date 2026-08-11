package com.college.faceattendance.viewmodels

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.college.faceattendance.models.Attendance
import com.college.faceattendance.models.AttendanceSession
import com.college.faceattendance.models.Student
import com.college.faceattendance.repositories.AttendanceRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * ViewModel for Attendance operations
 */
class AttendanceViewModel(
    application: Application,
    private val attendanceRepository: AttendanceRepository = AttendanceRepository(application)
) : AndroidViewModel(application) {
    
    private val _attendanceState = MutableLiveData<AttendanceState>()
    val attendanceState: LiveData<AttendanceState> = _attendanceState
    
    private val _attendanceRecords = MutableLiveData<List<Attendance>>()
    val attendanceRecords: LiveData<List<Attendance>> = _attendanceRecords
    
    private val _sessions = MutableLiveData<List<AttendanceSession>>()
    val sessions: LiveData<List<AttendanceSession>> = _sessions
    
    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading
    
    /**
     * Create attendance session
     */
    fun createAttendanceSession(
        teacherId: String,
        teacherName: String,
        course: String,
        subject: String,
        semester: String
    ) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = attendanceRepository.createAttendanceSession(
                    teacherId, teacherName, course, subject, semester
                )
                
                if (result.isSuccess) {
                    val session = result.getOrNull()!!
                    _attendanceState.value = AttendanceState.SessionCreated(session)
                    Timber.d("Attendance session created: ${session.sessionId}")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to create session"
                    _attendanceState.value = AttendanceState.Error(error)
                }
            } catch (e: Exception) {
                _attendanceState.value = AttendanceState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Mark attendance for a student
     */
    fun markAttendance(
        student: Student,
        sessionId: String,
        markedBy: String,
        markedByRole: String,
        faceMatchConfidence: Float,
        deviceInfo: String = ""
    ) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = attendanceRepository.markAttendance(
                    student, sessionId, markedBy, markedByRole, faceMatchConfidence, deviceInfo
                )
                
                if (result.isSuccess) {
                    val attendance = result.getOrNull()!!
                    _attendanceState.value = AttendanceState.AttendanceMarked(attendance)
                    Timber.d("Attendance marked for: ${student.fullName}")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to mark attendance"
                    _attendanceState.value = AttendanceState.Error(error)
                }
            } catch (e: Exception) {
                _attendanceState.value = AttendanceState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Check if student already marked today
     */
    fun checkStudentMarkedToday(studentId: String, subject: String) {
        viewModelScope.launch {
            try {
                val result = attendanceRepository.isStudentMarkedToday(studentId, subject)
                
                if (result.isSuccess) {
                    val isMarked = result.getOrNull() ?: false
                    _attendanceState.value = AttendanceState.StudentAlreadyMarked(isMarked)
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to check student marked status")
            }
        }
    }
    
    /**
     * Load attendance records for a student
     */
    fun loadAttendanceForStudent(studentId: String) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = attendanceRepository.getAttendanceForStudent(studentId)
                
                if (result.isSuccess) {
                    _attendanceRecords.value = result.getOrNull() ?: emptyList()
                } else {
                    _attendanceRecords.value = emptyList()
                    val error = result.exceptionOrNull()?.message ?: "Failed to load attendance"
                    _attendanceState.value = AttendanceState.Error(error)
                }
            } catch (e: Exception) {
                _attendanceRecords.value = emptyList()
                _attendanceState.value = AttendanceState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Load attendance with filters
     */
    fun loadAttendanceByFilters(
        studentId: String? = null,
        subject: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = attendanceRepository.getAttendanceByFilters(
                    studentId, subject, startDate, endDate
                )
                
                if (result.isSuccess) {
                    _attendanceRecords.value = result.getOrNull() ?: emptyList()
                    Timber.d("Loaded ${_attendanceRecords.value?.size} filtered records")
                } else {
                    _attendanceRecords.value = emptyList()
                    val error = result.exceptionOrNull()?.message ?: "Failed to load attendance"
                    _attendanceState.value = AttendanceState.Error(error)
                }
            } catch (e: Exception) {
                _attendanceRecords.value = emptyList()
                _attendanceState.value = AttendanceState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Complete attendance session
     */
    fun completeSession(sessionId: String) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = attendanceRepository.completeSession(sessionId)
                
                if (result.isSuccess) {
                    _attendanceState.value = AttendanceState.SessionCompleted
                    Timber.d("Session completed: $sessionId")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to complete session"
                    _attendanceState.value = AttendanceState.Error(error)
                }
            } catch (e: Exception) {
                _attendanceState.value = AttendanceState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Load all sessions
     */
    fun loadAllSessions() {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = attendanceRepository.getAllSessions()
                
                if (result.isSuccess) {
                    _sessions.value = result.getOrNull() ?: emptyList()
                } else {
                    _sessions.value = emptyList()
                }
            } catch (e: Exception) {
                _sessions.value = emptyList()
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Attendance state sealed class
     */
    sealed class AttendanceState {
        data class SessionCreated(val session: AttendanceSession) : AttendanceState()
        data class AttendanceMarked(val attendance: Attendance) : AttendanceState()
        data class StudentAlreadyMarked(val isMarked: Boolean) : AttendanceState()
        object SessionCompleted : AttendanceState()
        data class Error(val message: String) : AttendanceState()
    }
}
