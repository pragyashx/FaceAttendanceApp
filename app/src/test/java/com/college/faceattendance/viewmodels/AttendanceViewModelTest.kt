package com.college.faceattendance.viewmodels

import android.app.Application
import com.college.faceattendance.TestMainDispatcherRule
import com.college.faceattendance.models.Attendance
import com.college.faceattendance.models.AttendanceSession
import com.college.faceattendance.models.Student
import com.college.faceattendance.repositories.AttendanceRepository
import com.google.firebase.Timestamp
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito
import java.util.Date

class AttendanceViewModelTest {
    @get:Rule
    val mainDispatcherRule = TestMainDispatcherRule()

    private lateinit var application: Application
    private lateinit var repository: AttendanceRepository
    private lateinit var viewModel: AttendanceViewModel

    @Before
    fun setUp() {
        application = Mockito.mock(Application::class.java)
        repository = Mockito.mock(AttendanceRepository::class.java)
        viewModel = AttendanceViewModel(application, repository)
    }

    @Test
    fun createsAttendanceSessionAndPublishesSession() = runTest {
        val session = attendanceSession()
        Mockito.`when`(
            repository.createAttendanceSession(
                "teacher-1", "Ms Rao", "BCA", "Mathematics", "4th Semester"
            )
        ).thenReturn(Result.success(session))

        viewModel.createAttendanceSession(
            "teacher-1", "Ms Rao", "BCA", "Mathematics", "4th Semester"
        )

        assertEquals(
            AttendanceViewModel.AttendanceState.SessionCreated(session),
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun reportsCreateSessionFailure() = runTest {
        Mockito.`when`(
            repository.createAttendanceSession(
                "teacher-1", "Ms Rao", "BCA", "Mathematics", "4th Semester"
            )
        ).thenReturn(Result.failure(IllegalStateException("session already active")))

        viewModel.createAttendanceSession(
            "teacher-1", "Ms Rao", "BCA", "Mathematics", "4th Semester"
        )

        assertEquals(
            AttendanceViewModel.AttendanceState.Error("session already active"),
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun reportsCreateSessionException() = runTest {
        Mockito.`when`(
            repository.createAttendanceSession(
                "teacher-1", "Ms Rao", "BCA", "Mathematics", "4th Semester"
            )
        ).thenThrow(IllegalStateException("repository unavailable"))

        viewModel.createAttendanceSession(
            "teacher-1", "Ms Rao", "BCA", "Mathematics", "4th Semester"
        )

        assertEquals(
            AttendanceViewModel.AttendanceState.Error("repository unavailable"),
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun marksAttendanceAndPublishesRecord() = runTest {
        val student = student()
        val attendance = attendance()
        Mockito.`when`(
            repository.markAttendance(student, "session-1", "teacher-1", "teacher", 0.91f, "device")
        ).thenReturn(Result.success(attendance))

        viewModel.markAttendance(student, "session-1", "teacher-1", "teacher", 0.91f, "device")

        assertEquals(
            AttendanceViewModel.AttendanceState.AttendanceMarked(attendance),
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun reportsMarkAttendanceFailure() = runTest {
        val student = student()
        Mockito.`when`(
            repository.markAttendance(student, "session-1", "teacher-1", "teacher", 0.91f, "device")
        ).thenReturn(Result.failure(IllegalArgumentException("attendance already marked")))

        viewModel.markAttendance(student, "session-1", "teacher-1", "teacher", 0.91f, "device")

        assertEquals(
            AttendanceViewModel.AttendanceState.Error("attendance already marked"),
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun checksWhetherStudentWasAlreadyMarked() = runTest {
        Mockito.`when`(repository.isStudentMarkedToday("student-1", "Mathematics"))
            .thenReturn(Result.success(true))

        viewModel.checkStudentMarkedToday("student-1", "Mathematics")

        assertEquals(
            AttendanceViewModel.AttendanceState.StudentAlreadyMarked(true),
            viewModel.attendanceState.value
        )
    }

    @Test
    fun checkExceptionDoesNotReplaceLastMarkedStatus() = runTest {
        Mockito.`when`(repository.isStudentMarkedToday("student-1", "Mathematics"))
            .thenReturn(Result.success(false))
            .thenThrow(IllegalStateException("check unavailable"))

        viewModel.checkStudentMarkedToday("student-1", "Mathematics")
        viewModel.checkStudentMarkedToday("student-1", "Mathematics")

        assertEquals(
            AttendanceViewModel.AttendanceState.StudentAlreadyMarked(false),
            viewModel.attendanceState.value
        )
    }

    @Test
    fun loadsAttendanceForStudent() = runTest {
        val records = listOf(attendance())
        Mockito.`when`(repository.getAttendanceForStudent("student-1"))
            .thenReturn(Result.success(records))

        viewModel.loadAttendanceForStudent("student-1")

        assertEquals(records, viewModel.attendanceRecords.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun clearsAttendanceAndReportsStudentLoadFailure() = runTest {
        val records = listOf(attendance())
        Mockito.`when`(repository.getAttendanceForStudent("student-1"))
            .thenReturn(Result.success(records))
            .thenReturn(Result.failure(IllegalStateException("records unavailable")))

        viewModel.loadAttendanceForStudent("student-1")
        viewModel.loadAttendanceForStudent("student-1")

        assertEquals(emptyList<Attendance>(), viewModel.attendanceRecords.value)
        assertEquals(
            AttendanceViewModel.AttendanceState.Error("records unavailable"),
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun loadsAttendanceByFiltersAndForwardsFilters() = runTest {
        val startDate = Timestamp(Date(1_000L))
        val endDate = Timestamp(Date(2_000L))
        val records = listOf(attendance())
        Mockito.`when`(
            repository.getAttendanceByFilters("student-1", "Mathematics", startDate, endDate)
        ).thenReturn(Result.success(records))

        viewModel.loadAttendanceByFilters("student-1", "Mathematics", startDate, endDate)

        assertEquals(records, viewModel.attendanceRecords.value)
        Mockito.verify(repository)
            .getAttendanceByFilters("student-1", "Mathematics", startDate, endDate)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun publishesEmptyFilteredAttendance() = runTest {
        Mockito.`when`(repository.getAttendanceByFilters(null, null, null, null))
            .thenReturn(Result.success(emptyList()))

        viewModel.loadAttendanceByFilters()

        assertEquals(emptyList<Attendance>(), viewModel.attendanceRecords.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun clearsAttendanceAndReportsFilterException() = runTest {
        Mockito.`when`(repository.getAttendanceByFilters(null, "Mathematics", null, null))
            .thenReturn(Result.success(listOf(attendance())))
            .thenThrow(IllegalStateException("filter query failed"))

        viewModel.loadAttendanceByFilters(subject = "Mathematics")
        viewModel.loadAttendanceByFilters(subject = "Mathematics")

        assertEquals(emptyList<Attendance>(), viewModel.attendanceRecords.value)
        assertEquals(
            AttendanceViewModel.AttendanceState.Error("filter query failed"),
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun completesSession() = runTest {
        Mockito.`when`(repository.completeSession("session-1"))
            .thenReturn(Result.success(Unit))

        viewModel.completeSession("session-1")

        assertEquals(
            AttendanceViewModel.AttendanceState.SessionCompleted,
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun reportsCompleteSessionFailure() = runTest {
        Mockito.`when`(repository.completeSession("session-1"))
            .thenReturn(Result.failure(IllegalStateException("session missing")))

        viewModel.completeSession("session-1")

        assertEquals(
            AttendanceViewModel.AttendanceState.Error("session missing"),
            viewModel.attendanceState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun loadsAllSessions() = runTest {
        val sessions = listOf(attendanceSession())
        Mockito.`when`(repository.getAllSessions()).thenReturn(Result.success(sessions))

        viewModel.loadAllSessions()

        assertEquals(sessions, viewModel.sessions.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun clearsSessionsWhenLoadFails() = runTest {
        Mockito.`when`(repository.getAllSessions())
            .thenReturn(Result.success(listOf(attendanceSession())))
            .thenReturn(Result.failure(IllegalStateException("sessions unavailable")))

        viewModel.loadAllSessions()
        viewModel.loadAllSessions()

        assertEquals(emptyList<AttendanceSession>(), viewModel.sessions.value)
        assertNull(viewModel.attendanceState.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun clearsSessionsWhenRepositoryThrows() = runTest {
        Mockito.`when`(repository.getAllSessions())
            .thenReturn(Result.success(listOf(attendanceSession())))
            .thenThrow(IllegalStateException("sessions query failed"))

        viewModel.loadAllSessions()
        viewModel.loadAllSessions()

        assertEquals(emptyList<AttendanceSession>(), viewModel.sessions.value)
        assertEquals(false, viewModel.loading.value)
    }

    private fun student() = Student(studentId = "student-1", fullName = "Asha")

    private fun attendance() = Attendance(
        attendanceId = "attendance-1",
        studentId = "student-1",
        studentName = "Asha",
        subject = "Mathematics"
    )

    private fun attendanceSession() = AttendanceSession(
        sessionId = "session-1",
        teacherId = "teacher-1",
        teacherName = "Ms Rao",
        course = "BCA",
        subject = "Mathematics",
        semester = "4th Semester"
    )
}
