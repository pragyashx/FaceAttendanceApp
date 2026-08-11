package com.college.faceattendance.viewmodels

import android.app.Application
import com.college.faceattendance.TestMainDispatcherRule
import com.college.faceattendance.repositories.AttendanceRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class DashboardViewModelTest {
    @get:Rule
    val mainDispatcherRule = TestMainDispatcherRule()

    @Test
    fun loadsTodayStatsFromRepository() = runTest {
        val application = Mockito.mock(Application::class.java)
        val repository = Mockito.mock(AttendanceRepository::class.java)
        val stats = AttendanceRepository.TodayStats(10, 8, 2, 80.0)
        Mockito.`when`(repository.getTodayAttendanceStats("BCA", "4th Semester"))
            .thenReturn(Result.success(stats))
        val viewModel = DashboardViewModel(application, repository)

        viewModel.loadTodayStats("BCA", "4th Semester")

        assertEquals(DashboardViewModel.TodayStatsData(10, 8, 2, 80.0), viewModel.todayStats.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun exposesRepositoryErrors() = runTest {
        val application = Mockito.mock(Application::class.java)
        val repository = Mockito.mock(AttendanceRepository::class.java)
        Mockito.`when`(repository.getTodayAttendanceStats("BCA", "4th Semester"))
            .thenReturn(Result.failure(IllegalStateException("offline")))
        val viewModel = DashboardViewModel(application, repository)

        viewModel.loadTodayStats("BCA", "4th Semester")

        assertEquals("offline", viewModel.error.value)
        assertEquals(false, viewModel.loading.value)
    }
}
