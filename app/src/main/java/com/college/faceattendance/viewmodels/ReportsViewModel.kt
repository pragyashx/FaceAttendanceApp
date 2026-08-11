package com.college.faceattendance.viewmodels

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.college.faceattendance.repositories.ReportsRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * ViewModel for Reports screen
 */
class ReportsViewModel(
    private val reportsRepository: ReportsRepository = ReportsRepository()
) : ViewModel() {
    
    private val _attendanceSummary = MutableLiveData<ReportsRepository.AttendanceSummary>()
    val attendanceSummary: LiveData<ReportsRepository.AttendanceSummary> = _attendanceSummary
    
    private val _studentReports = MutableLiveData<List<ReportsRepository.StudentAttendanceReport>>()
    val studentReports: LiveData<List<ReportsRepository.StudentAttendanceReport>> = _studentReports
    
    private val _subjectReports = MutableLiveData<List<ReportsRepository.SubjectAttendanceReport>>()
    val subjectReports: LiveData<List<ReportsRepository.SubjectAttendanceReport>> = _subjectReports
    
    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading
    
    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error
    
    private val _exportSuccess = MutableLiveData<String>()
    val exportSuccess: LiveData<String> = _exportSuccess
    
    // Current filters
    private var currentCourse: String? = null
    private var currentSubject: String? = null
    private var currentSemester: String? = null
    private var currentStartDate: Timestamp? = null
    private var currentEndDate: Timestamp? = null
    
    /**
     * Load attendance summary
     */
    fun loadAttendanceSummary(
        course: String? = null,
        subject: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ) {
        // Save current filters
        currentCourse = course
        currentSubject = subject
        currentStartDate = startDate
        currentEndDate = endDate
        
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = reportsRepository.getAttendanceSummaryByCourse(
                    course = course,
                    subject = subject,
                    startDate = startDate,
                    endDate = endDate
                )
                
                if (result.isSuccess) {
                    val summary = result.getOrNull()!!
                    _attendanceSummary.value = summary
                    Timber.d("Attendance summary loaded: $summary")
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to load summary"
                    _error.value = errorMsg
                    Timber.e("Failed to load attendance summary: $errorMsg")
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Unknown error"
                Timber.e(e, "Exception loading attendance summary")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Load student-wise report
     */
    fun loadStudentWiseReport(
        course: String? = null,
        subject: String? = null,
        semester: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = reportsRepository.getStudentWiseReport(
                    course = course,
                    subject = subject,
                    semester = semester,
                    startDate = startDate,
                    endDate = endDate
                )
                
                if (result.isSuccess) {
                    val reports = result.getOrNull()!!
                    _studentReports.value = reports
                    Timber.d("Student-wise report loaded: ${reports.size} students")
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to load student report"
                    _error.value = errorMsg
                    Timber.e("Failed to load student report: $errorMsg")
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Unknown error"
                Timber.e(e, "Exception loading student report")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Load subject-wise report
     */
    fun loadSubjectWiseReport(
        course: String? = null,
        semester: String? = null,
        startDate: Timestamp? = null,
        endDate: Timestamp? = null
    ) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = reportsRepository.getSubjectWiseReport(
                    course = course,
                    semester = semester,
                    startDate = startDate,
                    endDate = endDate
                )
                
                if (result.isSuccess) {
                    val reports = result.getOrNull()!!
                    _subjectReports.value = reports
                    Timber.d("Subject-wise report loaded: ${reports.size} subjects")
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to load subject report"
                    _error.value = errorMsg
                    Timber.e("Failed to load subject report: $errorMsg")
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Unknown error"
                Timber.e(e, "Exception loading subject report")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Load defaulters list
     */
    fun loadDefaultersList(
        threshold: Double = 75.0,
        course: String? = null,
        semester: String? = null
    ) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = reportsRepository.getDefaultersList(
                    threshold = threshold,
                    course = course,
                    semester = semester
                )
                
                if (result.isSuccess) {
                    val defaulters = result.getOrNull()!!
                    _studentReports.value = defaulters
                    Timber.d("Defaulters list loaded: ${defaulters.size} students")
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to load defaulters"
                    _error.value = errorMsg
                    Timber.e("Failed to load defaulters: $errorMsg")
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Unknown error"
                Timber.e(e, "Exception loading defaulters")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Load top performers
     */
    fun loadTopPerformers(
        limit: Int = 10,
        course: String? = null,
        semester: String? = null
    ) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = reportsRepository.getTopPerformers(
                    limit = limit,
                    course = course,
                    semester = semester
                )
                
                if (result.isSuccess) {
                    val topPerformers = result.getOrNull()!!
                    _studentReports.value = topPerformers
                    Timber.d("Top performers loaded: ${topPerformers.size} students")
                } else {
                    val errorMsg = result.exceptionOrNull()?.message ?: "Failed to load top performers"
                    _error.value = errorMsg
                    Timber.e("Failed to load top performers: $errorMsg")
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Unknown error"
                Timber.e(e, "Exception loading top performers")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Apply filters and reload data
     */
    fun applyFilters(
        course: String?,
        subject: String?,
        semester: String?,
        dateRange: ReportsRepository.DateRangeType
    ) {
        val (startDate, endDate) = reportsRepository.getDateRange(dateRange)
        
        currentCourse = course
        currentSubject = subject
        currentSemester = semester
        currentStartDate = startDate
        currentEndDate = endDate
        
        loadAttendanceSummary(course, subject, startDate, endDate)
    }
    
    /**
     * Refresh report data
     */
    fun refreshReports() {
        loadAttendanceSummary(
            course = currentCourse,
            subject = currentSubject,
            startDate = currentStartDate,
            endDate = currentEndDate
        )
    }
    
    /**
     * Get current filters
     */
    fun getCurrentFilters(): FilterData {
        return FilterData(
            course = currentCourse,
            subject = currentSubject,
            semester = currentSemester,
            startDate = currentStartDate,
            endDate = currentEndDate
        )
    }
    
    /**
     * Data class for filter data
     */
    data class FilterData(
        val course: String?,
        val subject: String?,
        val semester: String?,
        val startDate: Timestamp?,
        val endDate: Timestamp?
    )
}
