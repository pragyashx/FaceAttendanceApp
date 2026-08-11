package com.college.faceattendance.viewmodels

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.viewModelScope
import com.college.faceattendance.models.Student
import com.college.faceattendance.repositories.StudentRepository
import com.college.faceattendance.utils.FaceRecognitionHelper
import kotlinx.coroutines.launch

/** Coordinates loading enrolled students and making a recognition decision. */
class FaceRecognitionViewModel(
    application: Application,
    private val studentRepository: StudentRepository = StudentRepository(application),
    private val matcher: FaceMatcher = FaceRecognitionHelperMatcher(application)
) : AndroidViewModel(application) {
    private val _state = MutableLiveData<RecognitionState>()
    val state: LiveData<RecognitionState> = _state

    private var enrolledStudents: List<Student> = emptyList()

    fun loadEnrolledStudents(course: String, semester: String) {
        _state.value = RecognitionState.Loading
        viewModelScope.launch {
            val result = studentRepository.getEnrolledStudents(course, semester)
            if (result.isSuccess) {
                enrolledStudents = result.getOrNull().orEmpty()
                _state.value = RecognitionState.StudentsLoaded(enrolledStudents.size)
            } else {
                _state.value = RecognitionState.Error(
                    result.exceptionOrNull()?.message ?: "Failed to load enrolled students"
                )
            }
        }
    }

    fun recognize(embedding: FloatArray) {
        if (enrolledStudents.isEmpty()) {
            _state.value = RecognitionState.Error("No enrolled students found")
            return
        }

        val result = matcher.findMatch(embedding, enrolledStudents)
        _state.value = if (result.isMatch && result.student != null) {
            RecognitionState.MatchFound(result.student, result.confidence)
        } else {
            RecognitionState.NoMatch(result.confidence)
        }
    }

    override fun onCleared() {
        matcher.close()
        super.onCleared()
    }

    interface FaceMatcher {
        fun findMatch(embedding: FloatArray, students: List<Student>): Match
        fun close() = Unit
    }

    data class Match(val student: Student?, val confidence: Float, val isMatch: Boolean)

    private class FaceRecognitionHelperMatcher(application: Application) : FaceMatcher {
        private val helper = FaceRecognitionHelper(application)

        override fun findMatch(embedding: FloatArray, students: List<Student>): Match {
            val result = helper.findMatch(embedding, students)
            return Match(result.matchedStudent, result.confidence, result.isMatch)
        }

        override fun close() = helper.close()
    }

    sealed class RecognitionState {
        object Loading : RecognitionState()
        data class StudentsLoaded(val count: Int) : RecognitionState()
        data class MatchFound(val student: Student, val confidence: Float) : RecognitionState()
        data class NoMatch(val confidence: Float) : RecognitionState()
        data class Error(val message: String) : RecognitionState()
    }
}
