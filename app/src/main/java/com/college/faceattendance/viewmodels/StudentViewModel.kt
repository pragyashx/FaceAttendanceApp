package com.college.faceattendance.viewmodels

import android.app.Application
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.college.faceattendance.models.Student
import com.college.faceattendance.repositories.StudentRepository
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * ViewModel for Student operations
 */
class StudentViewModel(
    application: Application,
    private val studentRepository: StudentRepository = StudentRepository(application)
) : AndroidViewModel(application) {
    
    private val _studentState = MutableLiveData<StudentState>()
    val studentState: LiveData<StudentState> = _studentState
    
    private val _students = MutableLiveData<List<Student>>()
    val students: LiveData<List<Student>> = _students
    
    private val _loading = MutableLiveData<Boolean>()
    val loading: LiveData<Boolean> = _loading
    
    /**
     * Create new student
     */
    fun createStudent(student: Student, password: String) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = studentRepository.createStudent(student, password)
                
                if (result.isSuccess) {
                    val newStudent = result.getOrNull()!!
                    _studentState.value = StudentState.StudentCreated(newStudent)
                    Timber.d("Student created successfully")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to create student"
                    _studentState.value = StudentState.Error(error)
                    Timber.e("Failed to create student: $error")
                }
            } catch (e: Exception) {
                _studentState.value = StudentState.Error(e.message ?: "Unknown error")
                Timber.e(e, "Exception creating student")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Get student by ID
     */
    fun getStudentById(studentId: String) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = studentRepository.getStudentById(studentId)
                
                if (result.isSuccess) {
                    val student = result.getOrNull()!!
                    _studentState.value = StudentState.StudentLoaded(student)
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Student not found"
                    _studentState.value = StudentState.Error(error)
                }
            } catch (e: Exception) {
                _studentState.value = StudentState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Load all students
     */
    fun loadAllStudents() {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = studentRepository.getAllStudents()
                
                if (result.isSuccess) {
                    _students.value = result.getOrNull() ?: emptyList()
                    Timber.d("Loaded ${_students.value?.size} students")
                } else {
                    _students.value = emptyList()
                    val error = result.exceptionOrNull()?.message ?: "Failed to load students"
                    _studentState.value = StudentState.Error(error)
                }
            } catch (e: Exception) {
                _students.value = emptyList()
                _studentState.value = StudentState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Load students by course and semester
     */
    fun loadStudentsByCourseAndSemester(course: String, semester: String) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = studentRepository.getStudentsByCourseAndSemester(course, semester)
                
                if (result.isSuccess) {
                    _students.value = result.getOrNull() ?: emptyList()
                } else {
                    _students.value = emptyList()
                    val error = result.exceptionOrNull()?.message ?: "Failed to load students"
                    _studentState.value = StudentState.Error(error)
                }
            } catch (e: Exception) {
                _students.value = emptyList()
                _studentState.value = StudentState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Search students
     */
    fun searchStudents(query: String) {
        if (query.isEmpty()) {
            loadAllStudents()
            return
        }
        
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = studentRepository.searchStudents(query)
                
                if (result.isSuccess) {
                    _students.value = result.getOrNull() ?: emptyList()
                } else {
                    _students.value = emptyList()
                }
            } catch (e: Exception) {
                _students.value = emptyList()
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Update student
     */
    fun updateStudent(student: Student) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = studentRepository.updateStudent(student)
                
                if (result.isSuccess) {
                    _studentState.value = StudentState.StudentUpdated
                    Timber.d("Student updated successfully")
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to update student"
                    _studentState.value = StudentState.Error(error)
                }
            } catch (e: Exception) {
                _studentState.value = StudentState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Delete student
     */
    fun deleteStudent(studentId: String) {
        _loading.value = true
        
        viewModelScope.launch {
            try {
                val result = studentRepository.deleteStudent(studentId)
                
                if (result.isSuccess) {
                    _studentState.value = StudentState.StudentDeleted
                    Timber.d("Student deleted successfully")
                    // Reload students list
                    loadAllStudents()
                } else {
                    val error = result.exceptionOrNull()?.message ?: "Failed to delete student"
                    _studentState.value = StudentState.Error(error)
                }
            } catch (e: Exception) {
                _studentState.value = StudentState.Error(e.message ?: "Unknown error")
            } finally {
                _loading.value = false
            }
        }
    }
    
    /**
     * Observe students with real-time updates
     */
    fun observeStudents() {
        viewModelScope.launch {
            try {
                studentRepository.observeAllStudents().collectLatest { studentList ->
                    _students.value = studentList
                    Timber.d("Students updated: ${studentList.size} students")
                }
            } catch (e: Exception) {
                Timber.e(e, "Error observing students")
                _studentState.value = StudentState.Error(e.message ?: "Unknown error")
            }
        }
    }
    
    /**
     * Student state sealed class
     */
    sealed class StudentState {
        data class StudentCreated(val student: Student) : StudentState()
        data class StudentLoaded(val student: Student) : StudentState()
        object StudentUpdated : StudentState()
        object StudentDeleted : StudentState()
        data class Error(val message: String) : StudentState()
    }
}
