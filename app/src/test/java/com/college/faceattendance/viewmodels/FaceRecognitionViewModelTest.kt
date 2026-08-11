package com.college.faceattendance.viewmodels

import android.app.Application
import com.college.faceattendance.TestMainDispatcherRule
import com.college.faceattendance.models.Student
import com.college.faceattendance.repositories.StudentRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito

class FaceRecognitionViewModelTest {
    @get:Rule
    val mainDispatcherRule = TestMainDispatcherRule()

    @Test
    fun loadsStudentsAndPublishesMatch() = runTest {
        val application = Mockito.mock(Application::class.java)
        val repository = Mockito.mock(StudentRepository::class.java)
        val matcher = Mockito.mock(FaceRecognitionViewModel.FaceMatcher::class.java)
        val student = Student(studentId = "student-1", fullName = "Asha", faceEnrolled = true)
        Mockito.`when`(repository.getEnrolledStudents("BCA", "4th Semester"))
            .thenReturn(Result.success(listOf(student)))
        Mockito.`when`(matcher.findMatch(floatArrayOf(1f, 0f), listOf(student)))
            .thenReturn(FaceRecognitionViewModel.Match(student, 0.91f, true))
        val viewModel = FaceRecognitionViewModel(application, repository, matcher)

        viewModel.loadEnrolledStudents("BCA", "4th Semester")
        viewModel.recognize(floatArrayOf(1f, 0f))

        assertEquals(
            FaceRecognitionViewModel.RecognitionState.MatchFound(student, 0.91f),
            viewModel.state.value
        )
    }

    @Test
    fun rejectsRecognitionWhenNoStudentsAreLoaded() = runTest {
        val application = Mockito.mock(Application::class.java)
        val repository = Mockito.mock(StudentRepository::class.java)
        val matcher = Mockito.mock(FaceRecognitionViewModel.FaceMatcher::class.java)
        val viewModel = FaceRecognitionViewModel(application, repository, matcher)

        viewModel.recognize(floatArrayOf(1f, 0f))

        assertEquals(
            FaceRecognitionViewModel.RecognitionState.Error("No enrolled students found"),
            viewModel.state.value
        )
    }
}
