package com.college.faceattendance.activities

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.college.faceattendance.databinding.ActivityAttendanceResultBinding
import com.college.faceattendance.utils.DateTimeHelper
import timber.log.Timber

class AttendanceResultActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAttendanceResultBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceResultBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupListeners()
        loadStudentData()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
    }

    private fun setupListeners() {
        binding.btnDone.setOnClickListener {
            finish()
        }
    }

    private fun loadStudentData() {
        val studentName = intent.getStringExtra("student_name").orEmpty()
        val enrollment = intent.getStringExtra("enrollment_number").orEmpty()
        val course = intent.getStringExtra("course").orEmpty()
        val semester = intent.getStringExtra("semester").orEmpty()
        val subject = intent.getStringExtra("subject").orEmpty()
        val photoUrl = intent.getStringExtra("profile_image_url").orEmpty()
        val offline = intent.getBooleanExtra("offline", false)

        binding.tvStudentName.text = studentName
        binding.tvEnrollment.text = "Enrollment No: $enrollment"
        binding.tvCourse.text = "$course - $semester"
        binding.tvSubject.text = subject.ifBlank { "-" }
        binding.tvDateTime.text = intent.getStringExtra("attendance_time")
            ?: DateTimeHelper.getCurrentDateTime()
        binding.tvSyncStatus.visibility = if (offline) View.VISIBLE else View.GONE
        if (photoUrl.isNotBlank()) {
            Glide.with(this).load(photoUrl).circleCrop().into(binding.ivStudentPhoto)
        }
        Timber.d("Loading student data for attendance result: $studentName")
    }
}
