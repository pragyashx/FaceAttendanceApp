package com.college.faceattendance.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.college.faceattendance.databinding.ActivityTakeAttendanceBinding
import com.college.faceattendance.models.Course
import com.college.faceattendance.repositories.AttendanceRepository
import com.college.faceattendance.repositories.CourseRepository
import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.DateTimeHelper
import com.college.faceattendance.utils.FirebaseHelper
import kotlinx.coroutines.launch
import timber.log.Timber

class TakeAttendanceActivity : AppCompatActivity() {
    private lateinit var binding: ActivityTakeAttendanceBinding
    private val courseRepository = CourseRepository()
    private val attendanceRepository by lazy { AttendanceRepository(this) }
    private var courses: List<Course> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityTakeAttendanceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupListeners()
        loadData()
        updateDateTime()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupListeners() {
        binding.actvCourse.setOnItemClickListener { _, _, position, _ ->
            val selectedCourse = binding.actvCourse.adapter?.getItem(position)?.toString().orEmpty()
            lifecycleScope.launch { loadSubjects(selectedCourse) }
        }
        binding.actvSemester.setOnItemClickListener { _, _, _, _ ->
            lifecycleScope.launch { loadSubjects(binding.actvCourse.text.toString()) }
        }
        binding.btnStartAttendance.setOnClickListener {
            if (validateSelection()) {
                startAttendanceSession()
            }
        }
    }

    private fun loadData() {
        lifecycleScope.launch {
            courses = courseRepository.getAllCourses().getOrNull().orEmpty()
            val courseNames = courses.map { it.courseName }.filter { it.isNotBlank() }
                .ifEmpty { Constants.DEFAULT_COURSES }
            binding.actvCourse.setAdapter(dropdownAdapter(courseNames))
            binding.actvSemester.setAdapter(dropdownAdapter(Constants.SEMESTERS))
            if (courseNames.isNotEmpty()) loadSubjects(courseNames.first())
        }
    }

    private suspend fun loadSubjects(course: String) {
        if (course.isBlank()) return
        val selectedSemester = binding.actvSemester.text.toString().ifBlank { Constants.SEMESTERS.first() }
        val subjectNames = courseRepository.getSubjectsByCourseAndSemester(course, selectedSemester)
            .getOrNull()
            ?.map { it.subjectName }
            ?.filter { it.isNotBlank() }
            .orEmpty()
            .ifEmpty {
                courses.firstOrNull { it.courseName == course }?.subjects.orEmpty()
            }
            .ifEmpty {
                listOf("Data Structures", "Algorithms", "Computer Networks", "Operating Systems")
            }
        binding.actvSubject.setAdapter(dropdownAdapter(subjectNames))
    }

    private fun dropdownAdapter(items: List<String>) = ArrayAdapter(
        this,
        android.R.layout.simple_dropdown_item_1line,
        items
    )

    private fun updateDateTime() {
        val currentDateTime = DateTimeHelper.getCurrentDateTime()
        binding.tvDateTime.text = currentDateTime
    }

    private fun validateSelection(): Boolean {
        var valid = true
        if (binding.actvCourse.text.toString().isBlank()) {
            binding.actvCourse.error = "Select a course"
            valid = false
        }
        if (binding.actvSubject.text.toString().isBlank()) {
            binding.actvSubject.error = "Select a subject"
            valid = false
        }
        if (binding.actvSemester.text.toString().isBlank()) {
            binding.actvSemester.error = "Select a semester"
            valid = false
        }
        return valid
    }

    private fun startAttendanceSession() {
        val teacherId = FirebaseHelper.getCurrentUserId()
        if (teacherId.isBlank()) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnStartAttendance.isEnabled = false
        lifecycleScope.launch {
            val result = attendanceRepository.createAttendanceSession(
                teacherId = teacherId,
                teacherName = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
                    .getString(Constants.PREF_USER_NAME, "Teacher").orEmpty(),
                course = binding.actvCourse.text.toString(),
                subject = binding.actvSubject.text.toString(),
                semester = binding.actvSemester.text.toString()
            )
            binding.progressBar.visibility = View.GONE
            binding.btnStartAttendance.isEnabled = true
            val session = result.getOrNull()
            if (session == null) {
                Toast.makeText(
                    this@TakeAttendanceActivity,
                    result.exceptionOrNull()?.message ?: "Unable to start attendance",
                    Toast.LENGTH_LONG
                ).show()
                return@launch
            }

            startActivity(Intent(this@TakeAttendanceActivity, FaceScanningActivity::class.java).apply {
                putExtra(FaceScanningActivity.EXTRA_SESSION_ID, session.sessionId)
                putExtra(FaceScanningActivity.EXTRA_COURSE_ID, session.course)
                putExtra(FaceScanningActivity.EXTRA_SUBJECT_ID, session.subject)
                putExtra(FaceScanningActivity.EXTRA_SEMESTER, session.semester)
            })
            Timber.d("Attendance session started: ${session.sessionId}")
        }
    }
}
