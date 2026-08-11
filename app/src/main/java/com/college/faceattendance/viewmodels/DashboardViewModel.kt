package com.college.faceattendance.viewmodels

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.college.faceattendance.repositories.AttendanceRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * ViewModel for Dashboard screen
 */
class DashboardViewModel(
    application: Application,
    private val attendanceRepository: AttendanceRepository = AttendanceRepository(application)
) : AndroidViewModel(application) {
    
    private val _todayStats = MutableLiveData<TodayStatsData>()
    val todayStats: LiveData<TodayStatsData> = _todayStats
    
    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading
    
    private val _error = MutableLiveData<String>()
    val error: LiveData<String> = _error
    
    /**
     * Load today's attendance statistics
     */
    fun loadTodayStats(course: String, semester: String) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = attendanceRepository.getTodayAttendanceStats(course, semester)
                
                if (result.isSuccess) {
                    val stats = result.getOrNull()!!
                    _todayStats.value = TodayStatsData(
                        totalStudents = stats.totalStudents,
                        presentCount = stats.presentCount,
                        absentCount = stats.absentCount,
                        attendancePercentage = stats.attendancePercentage
                    )
                    Timber.d("Today's stats loaded: Total=${stats.totalStudents}, Present=${stats.presentCount}")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to load statistics"
                    _error.value = error
                    Timber.e("Failed to load today's stats: $error")
                }
            } catch (e: Exception) {
                _error.value = e.message ?: "Unknown error"
                Timber.e(e, "Exception loading today's stats")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Observe today's statistics with real-time updates
     */
    fun observeTodayStats(course: String, semester: String) {
        viewModelScope.launch {
            try {
                attendanceRepository.observeTodayAttendance(course, semester).collectLatest { stats ->
                    // For real-time, we still need to fetch total students
                    // This is a simplified version
                    _todayStats.value = TodayStatsData(
                        totalStudents = stats.totalStudents,
                        presentCount = stats.presentCount,
                        absentCount = stats.absentCount,
                        attendancePercentage = stats.attendancePercentage
                    )
                    Timber.d("Today's stats updated (real-time): Present=${stats.presentCount}")
                }
            } catch (e: Exception) {
                Timber.e(e, "Error observing today's stats")
                _error.value = e.message ?: "Unknown error"
            }
        }
    }
    
    /**
     * Refresh statistics
     */
    fun refreshStats(course: String, semester: String) {
        loadTodayStats(course, semester)
    }
    
    /**
     * Data class for today's statistics
     */
    data class TodayStatsData(
        val totalStudents: Int,
        val presentCount: Int,
        val absentCount: Int,
        val attendancePercentage: Double
    )
}
