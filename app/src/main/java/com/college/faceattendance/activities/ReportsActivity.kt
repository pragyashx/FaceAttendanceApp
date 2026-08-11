package com.college.faceattendance.activities

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.ViewModelProvider
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityReportsBinding
import com.college.faceattendance.repositories.ReportsRepository
import com.college.faceattendance.utils.ExcelExportHelper
import com.college.faceattendance.utils.PdfExportHelper
import com.college.faceattendance.viewmodels.ReportsViewModel
import com.github.mikephil.charting.animation.Easing
import com.github.mikephil.charting.data.PieData
import com.github.mikephil.charting.data.PieDataSet
import com.github.mikephil.charting.data.PieEntry
import com.github.mikephil.charting.formatter.PercentFormatter
import timber.log.Timber

class ReportsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityReportsBinding
    private lateinit var viewModel: ReportsViewModel
    
    private val courses = listOf("All Courses", "Computer Science", "Information Technology", "Electronics", "Mechanical")
    private val subjects = mutableListOf("All Subjects")
    
    private var selectedCourse: String? = null
    private var selectedSubject: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityReportsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        viewModel = ViewModelProvider(this)[ReportsViewModel::class.java]

        setupToolbar()
        setupChart()
        setupFilters()
        setupListeners()
        observeViewModel()
        
        // Load initial data
        loadData()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }
    
    private fun setupChart() {
        binding.pieChart.apply {
            // Configure chart
            setUsePercentValues(true)
            description.isEnabled = false
            setExtraOffsets(10f, 10f, 10f, 10f)
            
            dragDecelerationFrictionCoef = 0.95f
            
            // Enable hole (donut chart)
            isDrawHoleEnabled = true
            setHoleColor(Color.WHITE)
            holeRadius = 58f
            transparentCircleRadius = 61f
            
            // Center text
            setDrawCenterText(true)
            centerText = "Attendance\nSummary"
            setCenterTextSize(16f)
            setCenterTextColor(getColor(R.color.text_primary))
            
            // Rotation
            rotationAngle = 0f
            isRotationEnabled = true
            isHighlightPerTapEnabled = true
            
            // Legend
            legend.isEnabled = true
            legend.textSize = 12f
            legend.textColor = getColor(R.color.text_primary)
            
            // Entry label
            setEntryLabelColor(Color.WHITE)
            setEntryLabelTextSize(12f)
            
            // Animation
            animateY(1400, Easing.EaseInOutQuad)
        }
    }
    
    private fun setupFilters() {
        // Course filter
        val courseAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, courses)
        binding.actvCourse.setAdapter(courseAdapter)
        binding.actvCourse.setText(courses[0], false)
        
        binding.actvCourse.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            selectedCourse = if (position == 0) null else courses[position]
            
            // Update subjects based on course
            updateSubjects(selectedCourse)
            
            // Reload data
            loadData()
        }
        
        // Subject filter
        val subjectAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, subjects)
        binding.actvSubject.setAdapter(subjectAdapter)
        binding.actvSubject.setText(subjects[0], false)
        
        binding.actvSubject.onItemClickListener = AdapterView.OnItemClickListener { _, _, position, _ ->
            selectedSubject = if (position == 0) null else subjects[position]
            
            // Reload data
            loadData()
        }
    }
    
    private fun updateSubjects(course: String?) {
        subjects.clear()
        subjects.add("All Subjects")
        
        // Add subjects based on selected course
        when (course) {
            "Computer Science", "Information Technology" -> {
                subjects.addAll(listOf("Data Structures", "Algorithms", "Database Management", 
                    "Operating Systems", "Computer Networks", "Software Engineering"))
            }
            "Electronics" -> {
                subjects.addAll(listOf("Digital Electronics", "Analog Circuits", "Microprocessors",
                    "Communication Systems", "Control Systems"))
            }
            "Mechanical" -> {
                subjects.addAll(listOf("Thermodynamics", "Fluid Mechanics", "Machine Design",
                    "Manufacturing Processes", "Strength of Materials"))
            }
            else -> {
                subjects.addAll(listOf("Data Structures", "Algorithms", "Database Management",
                    "Digital Electronics", "Thermodynamics"))
            }
        }
        
        val subjectAdapter = ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, subjects)
        binding.actvSubject.setAdapter(subjectAdapter)
        binding.actvSubject.setText(subjects[0], false)
    }

    private fun setupListeners() {
        binding.btnExport.setOnClickListener {
            showExportDialog()
        }
    }
    
    private fun observeViewModel() {
        // Observe attendance summary
        viewModel.attendanceSummary.observe(this) { summary ->
            updateUI(summary)
            updateChart(summary)
        }
        
        // Observe loading state
        viewModel.loading.observe(this) { isLoading ->
            binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        }
        
        // Observe errors
        viewModel.error.observe(this) { error ->
            if (error.isNotEmpty()) {
                Toast.makeText(this, error, Toast.LENGTH_SHORT).show()
            }
        }
        
        // Observe export success
        viewModel.exportSuccess.observe(this) { message ->
            if (message.isNotEmpty()) {
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun loadData() {
        Timber.d("Loading reports data - Course: $selectedCourse, Subject: $selectedSubject")
        viewModel.loadAttendanceSummary(
            course = selectedCourse,
            subject = selectedSubject
        )
    }
    
    private fun updateUI(summary: ReportsRepository.AttendanceSummary) {
        binding.tvPresentCount.text = summary.presentCount.toString()
        binding.tvAbsentCount.text = summary.absentCount.toString()
    }
    
    private fun updateChart(summary: ReportsRepository.AttendanceSummary) {
        val entries = ArrayList<PieEntry>()
        
        // Add data to chart
        if (summary.presentCount > 0) {
            entries.add(PieEntry(summary.presentCount.toFloat(), "Present"))
        }
        if (summary.absentCount > 0) {
            entries.add(PieEntry(summary.absentCount.toFloat(), "Absent"))
        }
        if (summary.lateCount > 0) {
            entries.add(PieEntry(summary.lateCount.toFloat(), "Late"))
        }
        
        // If no data, show placeholder
        if (entries.isEmpty()) {
            entries.add(PieEntry(1f, "No Data"))
        }
        
        val dataSet = PieDataSet(entries, "Attendance")
        
        // Colors
        val colors = ArrayList<Int>()
        if (summary.presentCount > 0) colors.add(getColor(R.color.success_green))
        if (summary.absentCount > 0) colors.add(getColor(R.color.error_red))
        if (summary.lateCount > 0) colors.add(getColor(R.color.warning_orange))
        
        if (entries.size == 1 && entries[0].label == "No Data") {
            colors.clear()
            colors.add(getColor(R.color.background_gray))
        }
        
        dataSet.colors = colors
        
        // Data set styling
        dataSet.valueTextSize = 14f
        dataSet.valueTextColor = Color.WHITE
        dataSet.sliceSpace = 3f
        dataSet.selectionShift = 5f
        
        val data = PieData(dataSet)
        data.setValueFormatter(PercentFormatter(binding.pieChart))
        data.setValueTextSize(14f)
        data.setValueTextColor(Color.WHITE)
        
        // Update center text with percentage
        val percentage = String.format("%.1f%%", summary.attendancePercentage)
        binding.pieChart.centerText = "Attendance\n$percentage"
        
        binding.pieChart.data = data
        binding.pieChart.invalidate()
        
        // Animate
        binding.pieChart.animateY(1400, Easing.EaseInOutQuad)
    }
    
    private fun showExportDialog() {
        val options = arrayOf("Export as Excel", "Export as PDF", "Cancel")
        
        AlertDialog.Builder(this)
            .setTitle("Export Report")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> exportAsExcel()
                    1 -> exportAsPDF()
                    2 -> dialog.dismiss()
                }
            }
            .show()
    }
    
    private fun exportAsExcel() {
        Toast.makeText(this, "Exporting as Excel...", Toast.LENGTH_SHORT).show()
        
        // Get current data
        viewModel.loadStudentWiseReport(
            course = selectedCourse,
            subject = selectedSubject
        )
        
        viewModel.studentReports.observe(this) { reports ->
            try {
                val fileName = ExcelExportHelper.exportAttendanceReport(
                    context = this,
                    reports = reports,
                    course = selectedCourse ?: "All Courses",
                    subject = selectedSubject ?: "All Subjects"
                )
                
                if (fileName != null) {
                    Toast.makeText(this, "Excel exported: $fileName", Toast.LENGTH_LONG).show()
                } else {
                    Toast.makeText(this, "Failed to export Excel", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                Timber.e(e, "Failed to export Excel")
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }
    
    private fun exportAsPDF() {
        Toast.makeText(this, "Exporting as PDF...", Toast.LENGTH_SHORT).show()
        
        // Get current data
        viewModel.loadStudentWiseReport(
            course = selectedCourse,
            subject = selectedSubject
        )
        
        viewModel.studentReports.observe(this) { reports ->
            viewModel.attendanceSummary.observe(this) { summary ->
                try {
                    val fileName = PdfExportHelper.exportAttendanceReport(
                        context = this,
                        reports = reports,
                        summary = summary,
                        course = selectedCourse ?: "All Courses",
                        subject = selectedSubject ?: "All Subjects"
                    )
                    
                    if (fileName != null) {
                        Toast.makeText(this, "PDF exported: $fileName", Toast.LENGTH_LONG).show()
                    } else {
                        Toast.makeText(this, "Failed to export PDF", Toast.LENGTH_SHORT).show()
                    }
                } catch (e: Exception) {
                    Timber.e(e, "Failed to export PDF")
                    Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}
