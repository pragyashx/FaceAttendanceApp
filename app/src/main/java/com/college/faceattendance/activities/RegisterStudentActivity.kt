package com.college.faceattendance.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.college.faceattendance.databinding.ActivityRegisterStudentBinding
import timber.log.Timber

class RegisterStudentActivity : AppCompatActivity() {
    private lateinit var binding: ActivityRegisterStudentBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterStudentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupListeners()
        loadData()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupListeners() {
        // Profile photo capture
        binding.fabCapturePhoto.setOnClickListener {
            Toast.makeText(this, "Photo capture - to be implemented in Phase 4", Toast.LENGTH_SHORT).show()
        }

        // Register button
        binding.btnRegister.setOnClickListener {
            if (validateInput()) {
                registerStudent()
            }
        }
    }

    private fun loadData() {
        // Load courses
        val courses = arrayOf("B.Tech CSE", "B.Tech ECE", "B.Tech ME", "MCA", "MBA")
        // Adapter setup will be in Phase 4

        // Load semesters
        val semesters = arrayOf("Semester 1", "Semester 2", "Semester 3", "Semester 4", "Semester 5", "Semester 6", "Semester 7", "Semester 8")
        // Adapter setup will be in Phase 4
    }

    private fun validateInput(): Boolean {
        val name = binding.etFullName.text.toString().trim()
        val enrollment = binding.etEnrollment.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val confirmPassword = binding.etConfirmPassword.text.toString()

        if (name.isEmpty()) {
            binding.etFullName.error = "Name is required"
            return false
        }

        if (enrollment.isEmpty()) {
            binding.etEnrollment.error = "Enrollment number is required"
            return false
        }

        if (password.length < 6) {
            binding.etPassword.error = "Password must be at least 6 characters"
            return false
        }

        if (password != confirmPassword) {
            binding.etConfirmPassword.error = "Passwords do not match"
            return false
        }

        return true
    }

    private fun registerStudent() {
        // Registration logic will be implemented in Phase 4
        Toast.makeText(this, "Student registration - Phase 4", Toast.LENGTH_SHORT).show()
        Timber.d("Student registration initiated")
    }
}
