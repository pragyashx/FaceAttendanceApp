package com.college.faceattendance.activities

import android.os.Bundle
import android.view.View
import android.widget.ArrayAdapter
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.college.faceattendance.adapters.AttendanceHistoryAdapter
import com.college.faceattendance.databinding.ActivityAttendanceHistoryBinding
import com.college.faceattendance.models.Attendance
import com.college.faceattendance.repositories.AttendanceRepository
import com.college.faceattendance.utils.FirebaseHelper
import kotlinx.coroutines.launch
import timber.log.Timber
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class AttendanceHistoryActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAttendanceHistoryBinding
    private lateinit var adapter: AttendanceHistoryAdapter
    private val repository by lazy { AttendanceRepository(this) }
    private var allRecords: List<Attendance> = emptyList()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAttendanceHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupFilters()
        loadData()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = AttendanceHistoryAdapter { }
        binding.recyclerView.adapter = adapter
    }

    private fun loadData() {
        val studentId = FirebaseHelper.getCurrentUserId().ifBlank { null }
        binding.progressBar.visibility = View.VISIBLE
        lifecycleScope.launch {
            val result = repository.getAttendanceByFilters(studentId = studentId)
            binding.progressBar.visibility = View.GONE
            allRecords = result.getOrNull().orEmpty()
            populateFilters()
            applyFilters()
            result.exceptionOrNull()?.let { Timber.w(it, "Showing cached attendance history") }
        }
    }

    private fun setupFilters() {
        binding.actvSubject.setOnItemClickListener { _, _, _, _ -> applyFilters() }
        binding.actvMonth.setOnItemClickListener { _, _, _, _ -> applyFilters() }
    }

    private fun applyFilters() {
        val subject = binding.actvSubject.text.toString()
        val month = binding.actvMonth.text.toString()
        var filtered = allRecords
        if (subject.isNotBlank() && subject != getString(com.college.faceattendance.R.string.attendance_history_filter_subject)) {
            filtered = filtered.filter { it.subject == subject }
        }
        if (month.isNotBlank() && month != getString(com.college.faceattendance.R.string.attendance_history_filter_month)) {
            val format = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
            filtered = filtered.filter { format.format(it.date.toDate()) == month }
        }
        adapter.submitList(filtered)
        binding.emptyState.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun populateFilters() {
        val subjects = listOf(getString(com.college.faceattendance.R.string.attendance_history_filter_subject)) +
            allRecords.map { it.subject }.filter { it.isNotBlank() }.distinct().sorted()
        val months = listOf(getString(com.college.faceattendance.R.string.attendance_history_filter_month)) +
            allRecords.map {
                SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(it.date.toDate())
            }.distinct()
        binding.actvSubject.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, subjects))
        binding.actvMonth.setAdapter(ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, months))
    }
}
