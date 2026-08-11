package com.college.faceattendance.viewmodels

import android.app.Application
import androidx.lifecycle.Observer
import com.college.faceattendance.TestMainDispatcherRule
import com.college.faceattendance.models.Student
import com.college.faceattendance.repositories.StudentRepository
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class StudentViewModelTest {
    @get:Rule
    val mainDispatcherRule = TestMainDispatcherRule()

    private lateinit var application: Application
    private lateinit var repository: StudentRepository
    private lateinit var viewModel: StudentViewModel

    @Before
    fun setUp() {
        application = Mockito.mock(Application::class.java)
        repository = Mockito.mock(StudentRepository::class.java)
        viewModel = StudentViewModel(application, repository)
    }

    @Test
    fun loadsStudentsAndPublishesList() = runTest {
        val students = listOf(Student(studentId = "student-1", fullName = "Asha"))
        Mockito.`when`(repository.getAllStudents()).thenReturn(Result.success(students))

        viewModel.loadAllStudents()

        assertEquals(students, viewModel.students.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).getAllStudents()
    }

    @Test
    fun reportsLoadFailureAndClearsPreviouslyLoadedStudents() = runTest {
        val students = listOf(Student(studentId = "student-1", fullName = "Asha"))
        Mockito.`when`(repository.getAllStudents())
            .thenReturn(
                Result.success(students),
                Result.failure(IllegalStateException("students unavailable"))
            )

        viewModel.loadAllStudents()
        viewModel.loadAllStudents()

        assertEquals(emptyList<Student>(), viewModel.students.value)
        assertEquals(
            StudentViewModel.StudentState.Error("students unavailable"),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun createsStudentAndPublishesCreatedStudent() = runTest {
        val request = Student(fullName = "Asha")
        val created = request.copy(studentId = "student-1")
        Mockito.`when`(repository.createStudent(request, "secret"))
            .thenReturn(Result.success(created))

        viewModel.createStudent(request, "secret")

        assertEquals(
            StudentViewModel.StudentState.StudentCreated(created),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).createStudent(request, "secret")
    }

    @Test
    fun reportsCreateFailure() = runTest {
        val student = Student(fullName = "Asha")
        Mockito.`when`(repository.createStudent(student, "secret"))
            .thenReturn(Result.failure(IllegalStateException("duplicate enrollment")))

        viewModel.createStudent(student, "secret")

        assertEquals(
            StudentViewModel.StudentState.Error("duplicate enrollment"),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun loadsStudentById() = runTest {
        val student = Student(studentId = "student-1", fullName = "Asha")
        Mockito.`when`(repository.getStudentById("student-1"))
            .thenReturn(Result.success(student))

        viewModel.getStudentById("student-1")

        assertEquals(
            StudentViewModel.StudentState.StudentLoaded(student),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).getStudentById("student-1")
    }

    @Test
    fun reportsStudentLookupFailure() = runTest {
        Mockito.`when`(repository.getStudentById("missing"))
            .thenReturn(Result.failure(IllegalArgumentException("Student not found")))

        viewModel.getStudentById("missing")

        assertEquals(
            StudentViewModel.StudentState.Error("Student not found"),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun handlesExceptionThrownWhileLoadingStudent() = runTest {
        Mockito.`when`(repository.getStudentById("student-1"))
            .thenThrow(IllegalStateException("backend unavailable"))

        viewModel.getStudentById("student-1")

        assertEquals(
            StudentViewModel.StudentState.Error("backend unavailable"),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun loadsStudentsForCourseAndSemester() = runTest {
        val students = listOf(
            Student(studentId = "student-1", fullName = "Asha", course = "BCA", semester = "4")
        )
        Mockito.`when`(repository.getStudentsByCourseAndSemester("BCA", "4"))
            .thenReturn(Result.success(students))

        viewModel.loadStudentsByCourseAndSemester("BCA", "4")

        assertEquals(students, viewModel.students.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).getStudentsByCourseAndSemester("BCA", "4")
    }

    @Test
    fun reportsCourseLoadFailureAndPublishesEmptyList() = runTest {
        Mockito.`when`(repository.getStudentsByCourseAndSemester("BCA", "4"))
            .thenReturn(Result.failure(IllegalStateException("course unavailable")))

        viewModel.loadStudentsByCourseAndSemester("BCA", "4")

        assertEquals(emptyList<Student>(), viewModel.students.value)
        assertEquals(
            StudentViewModel.StudentState.Error("course unavailable"),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun searchesStudentsAndPublishesMatches() = runTest {
        val matches = listOf(Student(studentId = "student-1", fullName = "Asha"))
        Mockito.`when`(repository.searchStudents("Ash"))
            .thenReturn(Result.success(matches))

        viewModel.searchStudents("Ash")

        assertEquals(matches, viewModel.students.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).searchStudents("Ash")
    }

    @Test
    fun searchFailurePublishesEmptyList() = runTest {
        Mockito.`when`(repository.searchStudents("missing"))
            .thenReturn(Result.failure(IllegalStateException("search unavailable")))

        viewModel.searchStudents("missing")

        assertEquals(emptyList<Student>(), viewModel.students.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun searchExceptionPublishesEmptyListAndStopsLoading() = runTest {
        Mockito.`when`(repository.searchStudents("Asha"))
            .thenThrow(IllegalStateException("search crashed"))

        viewModel.searchStudents("Asha")

        assertEquals(emptyList<Student>(), viewModel.students.value)
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun emptySearchLoadsAllStudentsWithoutCallingSearch() = runTest {
        val students = listOf(Student(studentId = "student-1", fullName = "Asha"))
        Mockito.`when`(repository.getAllStudents()).thenReturn(Result.success(students))

        viewModel.searchStudents("")

        assertEquals(students, viewModel.students.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).getAllStudents()
        Mockito.verify(repository, Mockito.never()).searchStudents("")
    }

    @Test
    fun updatesStudentAndPublishesSuccess() = runTest {
        val student = Student(studentId = "student-1", fullName = "Asha Sharma")
        Mockito.`when`(repository.updateStudent(student)).thenReturn(Result.success(Unit))

        viewModel.updateStudent(student)

        assertEquals(StudentViewModel.StudentState.StudentUpdated, viewModel.studentState.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).updateStudent(student)
    }

    @Test
    fun reportsUpdateFailure() = runTest {
        val student = Student(studentId = "student-1", fullName = "Asha")
        Mockito.`when`(repository.updateStudent(student))
            .thenReturn(Result.failure(IllegalStateException("update rejected")))

        viewModel.updateStudent(student)

        assertEquals(
            StudentViewModel.StudentState.Error("update rejected"),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
    }

    @Test
    fun deletesStudentAndReloadsRemainingStudents() = runTest {
        val remaining = listOf(Student(studentId = "student-2", fullName = "Ravi"))
        Mockito.`when`(repository.deleteStudent("student-1")).thenReturn(Result.success(Unit))
        Mockito.`when`(repository.getAllStudents()).thenReturn(Result.success(remaining))

        viewModel.deleteStudent("student-1")

        assertEquals(StudentViewModel.StudentState.StudentDeleted, viewModel.studentState.value)
        assertEquals(remaining, viewModel.students.value)
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository).deleteStudent("student-1")
        Mockito.verify(repository).getAllStudents()
    }

    @Test
    fun deleteFailureDoesNotReloadStudents() = runTest {
        Mockito.`when`(repository.deleteStudent("student-1"))
            .thenReturn(Result.failure(IllegalStateException("delete rejected")))

        viewModel.deleteStudent("student-1")

        assertEquals(
            StudentViewModel.StudentState.Error("delete rejected"),
            viewModel.studentState.value
        )
        assertEquals(false, viewModel.loading.value)
        Mockito.verify(repository, Mockito.never()).getAllStudents()
    }

    @Test
    fun observeStudentsPublishesEachFlowEmission() = runTest {
        val first = listOf(Student(studentId = "student-1", fullName = "Asha"))
        val second = first + Student(studentId = "student-2", fullName = "Ravi")
        Mockito.`when`(repository.observeAllStudents()).thenReturn(flowOf(first, second))
        val observed = mutableListOf<List<Student>>()
        val observer = Observer<List<Student>> { observed.add(it) }

        viewModel.students.observeForever(observer)
        try {
            viewModel.observeStudents()

            assertEquals(listOf(first, second), observed)
            Mockito.verify(repository).observeAllStudents()
        } finally {
            viewModel.students.removeObserver(observer)
        }
    }

    @Test
    fun observeStudentsReportsFlowException() = runTest {
        Mockito.`when`(repository.observeAllStudents()).thenReturn(
            flow {
                throw IllegalStateException("listener failed")
            }
        )

        viewModel.observeStudents()

        assertEquals(
            StudentViewModel.StudentState.Error("listener failed"),
            viewModel.studentState.value
        )
    }
}
