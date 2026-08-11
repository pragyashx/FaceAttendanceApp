package com.college.faceattendance.viewmodels

import androidx.lifecycle.Observer
import com.college.faceattendance.TestMainDispatcherRule
import com.college.faceattendance.repositories.ReportsRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito
import java.util.Date

class ReportsViewModelTest {
    @get:Rule
    val mainDispatcherRule = TestMainDispatcherRule()

    @Test
    fun loadAttendanceSummaryPublishesResultFiltersAndLoadingStates() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        val start = Timestamp(Date(1_000L))
        val end = Timestamp(Date(2_000L))
        val summary = ReportsRepository.AttendanceSummary(10, 8, 2, 0, 80.0)
        Mockito.`when`(repository.getAttendanceSummaryByCourse("BCA", "Math", start, end))
            .thenReturn(Result.success(summary))
        val viewModel = ReportsViewModel(repository)
        val loadingValues = mutableListOf<Boolean?>()
        val loadingObserver = Observer<Boolean> { loadingValues.add(it) }
        viewModel.loading.observeForever(loadingObserver)

        viewModel.loadAttendanceSummary("BCA", "Math", start, end)

        assertEquals(summary, viewModel.attendanceSummary.value)
        assertEquals(
            ReportsViewModel.FilterData("BCA", "Math", null, start, end),
            viewModel.getCurrentFilters()
        )
        assertEquals(listOf(true, false), loadingValues)
        Mockito.verify(repository).getAttendanceSummaryByCourse("BCA", "Math", start, end)
        viewModel.loading.removeObserver(loadingObserver)
    }

    @Test
    fun loadAttendanceSummaryPublishesFailureAndStopsLoading() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        Mockito.`when`(repository.getAttendanceSummaryByCourse(null, null, null, null))
            .thenReturn(Result.failure(IllegalStateException("summary unavailable")))
        val viewModel = ReportsViewModel(repository)

        viewModel.loadAttendanceSummary()

        assertEquals("summary unavailable", viewModel.error.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun loadStudentWiseReportPublishesReportsAndForwardsFilters() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        val start = Timestamp(Date(3_000L))
        val end = Timestamp(Date(4_000L))
        val reports = listOf(
            ReportsRepository.StudentAttendanceReport(
                "student-1",
                "Asha",
                "ENR-1",
                "BCA",
                "4th Semester",
                20,
                18,
                2,
                90.0
            )
        )
        Mockito.`when`(
            repository.getStudentWiseReport("BCA", "Math", "4th Semester", start, end)
        ).thenReturn(Result.success(reports))
        val viewModel = ReportsViewModel(repository)

        viewModel.loadStudentWiseReport("BCA", "Math", "4th Semester", start, end)

        assertEquals(reports, viewModel.studentReports.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository)
            .getStudentWiseReport("BCA", "Math", "4th Semester", start, end)
    }

    @Test
    fun loadStudentWiseReportPublishesThrownExceptionAndStopsLoading() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        Mockito.`when`(repository.getStudentWiseReport(null, null, null, null, null))
            .thenThrow(IllegalArgumentException("student query crashed"))
        val viewModel = ReportsViewModel(repository)

        viewModel.loadStudentWiseReport()

        assertEquals("student query crashed", viewModel.error.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun loadSubjectWiseReportPublishesReportsAndForwardsFilters() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        val start = Timestamp(Date(5_000L))
        val end = Timestamp(Date(6_000L))
        val reports = listOf(
            ReportsRepository.SubjectAttendanceReport("Math", 10, 30, 27, 90.0)
        )
        Mockito.`when`(
            repository.getSubjectWiseReport("BCA", "4th Semester", start, end)
        ).thenReturn(Result.success(reports))
        val viewModel = ReportsViewModel(repository)

        viewModel.loadSubjectWiseReport("BCA", "4th Semester", start, end)

        assertEquals(reports, viewModel.subjectReports.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).getSubjectWiseReport("BCA", "4th Semester", start, end)
    }

    @Test
    fun loadSubjectWiseReportUsesDefaultMessageForFailureWithoutMessage() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        Mockito.`when`(repository.getSubjectWiseReport(null, null, null, null))
            .thenReturn(Result.failure(IllegalStateException()))
        val viewModel = ReportsViewModel(repository)

        viewModel.loadSubjectWiseReport()

        assertEquals("Failed to load subject report", viewModel.error.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun loadDefaultersListPublishesReportsAndForwardsCriteria() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        val defaulters = listOf(
            ReportsRepository.StudentAttendanceReport(
                "student-2",
                "Ravi",
                "ENR-2",
                "BCA",
                "4th Semester",
                20,
                12,
                8,
                60.0
            )
        )
        Mockito.`when`(repository.getDefaultersList(70.0, "BCA", "4th Semester"))
            .thenReturn(Result.success(defaulters))
        val viewModel = ReportsViewModel(repository)

        viewModel.loadDefaultersList(70.0, "BCA", "4th Semester")

        assertEquals(defaulters, viewModel.studentReports.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).getDefaultersList(70.0, "BCA", "4th Semester")
    }

    @Test
    fun loadTopPerformersPublishesReportsAndForwardsLimit() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        val topPerformers = listOf(
            ReportsRepository.StudentAttendanceReport(
                "student-3",
                "Maya",
                "ENR-3",
                "BCA",
                "4th Semester",
                20,
                20,
                0,
                100.0
            )
        )
        Mockito.`when`(repository.getTopPerformers(3, "BCA", "4th Semester"))
            .thenReturn(Result.success(topPerformers))
        val viewModel = ReportsViewModel(repository)

        viewModel.loadTopPerformers(3, "BCA", "4th Semester")

        assertEquals(topPerformers, viewModel.studentReports.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).getTopPerformers(3, "BCA", "4th Semester")
    }

    @Test
    fun applyFiltersAndRefreshReuseResolvedDateRange() = runTest {
        val repository = Mockito.mock(ReportsRepository::class.java)
        val start = Timestamp(Date(7_000L))
        val end = Timestamp(Date(8_000L))
        val initial = ReportsRepository.AttendanceSummary(10, 7, 3, 0, 70.0)
        val refreshed = ReportsRepository.AttendanceSummary(10, 8, 2, 0, 80.0)
        Mockito.`when`(repository.getDateRange(ReportsRepository.DateRangeType.LAST_MONTH))
            .thenReturn(start to end)
        Mockito.`when`(repository.getAttendanceSummaryByCourse("BCA", "Math", start, end))
            .thenReturn(Result.success(initial), Result.success(refreshed))
        val viewModel = ReportsViewModel(repository)

        viewModel.applyFilters(
            "BCA",
            "Math",
            "4th Semester",
            ReportsRepository.DateRangeType.LAST_MONTH
        )
        assertEquals(initial, viewModel.attendanceSummary.value)
        assertEquals(
            ReportsViewModel.FilterData("BCA", "Math", "4th Semester", start, end),
            viewModel.getCurrentFilters()
        )

        viewModel.refreshReports()

        assertEquals(refreshed, viewModel.attendanceSummary.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).getDateRange(ReportsRepository.DateRangeType.LAST_MONTH)
        Mockito.verify(repository, Mockito.times(2))
            .getAttendanceSummaryByCourse("BCA", "Math", start, end)
    }
}
