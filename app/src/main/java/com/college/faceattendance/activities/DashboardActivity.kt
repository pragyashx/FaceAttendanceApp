package com.college.faceattendance.activities

import android.Manifest
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.college.faceattendance.databinding.ActivityDashboardBinding
import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.FirebaseHelper
import com.college.faceattendance.utils.NetworkHelper
import timber.log.Timber

/**
 * Dashboard Activity
 * Main hub for teachers and students
 */
class DashboardActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityDashboardBinding
    private lateinit var sharedPreferences: SharedPreferences
    private var networkCallback: android.net.ConnectivityManager.NetworkCallback? = null
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) Timber.w("Notification permission was not granted")
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        sharedPreferences = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
        
        setupToolbar()
        setupQuickActions()
        loadDashboardData()
        requestNotificationPermissionIfNeeded()
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                showExitConfirmation()
            }
        })
        intent.getStringExtra("notification_body")?.takeIf { it.isNotBlank() }?.let {
            Toast.makeText(this, it, Toast.LENGTH_LONG).show()
        }
    }
    
    /**
     * Setup toolbar
     */
    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        
        binding.toolbar.setNavigationOnClickListener {
            // Open navigation drawer - will be implemented in Phase 3
            binding.drawerLayout.open()
        }
    }
    
    /**
     * Setup quick action card click listeners
     */
    private fun setupQuickActions() {
        // Take Attendance
        binding.cardTakeAttendance.setOnClickListener {
            startActivity(Intent(this, TakeAttendanceActivity::class.java))
        }
        
        // Add Student
        binding.cardAddStudent.setOnClickListener {
            startActivity(Intent(this, RegisterStudentActivity::class.java))
        }
        
        // Student List
        binding.cardStudentList.setOnClickListener {
            startActivity(Intent(this, StudentListActivity::class.java))
        }
        
        // Attendance History
        binding.cardAttendanceHistory.setOnClickListener {
            startActivity(Intent(this, AttendanceHistoryActivity::class.java))
        }
        
        // Reports
        binding.cardReports.setOnClickListener {
            startActivity(Intent(this, ReportsActivity::class.java))
        }
        
        // Settings
        binding.cardSettings.setOnClickListener {
            startActivity(Intent(this, ProfileSettingsActivity::class.java))
        }
    }
    
    /**
     * Load dashboard data
     */
    private fun loadDashboardData() {
        val userId = sharedPreferences.getString(Constants.PREF_USER_ID, "")
        val userRole = sharedPreferences.getString(Constants.PREF_USER_ROLE, "")
        
        Timber.d("Dashboard loaded for user: $userId, role: $userRole")
        
        // For now, display placeholder data
        binding.tvUserName.text = "Hello, Teacher"
        binding.tvTotalStudents.text = "42"
        binding.tvPresentCount.text = "38"
        binding.tvAbsentCount.text = "4"
    }

    override fun onStart() {
        super.onStart()
        updateNetworkIndicator(NetworkHelper.isNetworkAvailable(this))
        networkCallback = NetworkHelper.registerNetworkCallback(
            context = this,
            onAvailable = { runOnUiThread { updateNetworkIndicator(true) } },
            onLost = { runOnUiThread { updateNetworkIndicator(false) } }
        )
    }

    override fun onStop() {
        networkCallback?.let { NetworkHelper.unregisterNetworkCallback(this, it) }
        networkCallback = null
        super.onStop()
    }

    private fun updateNetworkIndicator(isOnline: Boolean) {
        binding.offlineBanner.visibility = if (isOnline) android.view.View.GONE else android.view.View.VISIBLE
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            sharedPreferences.getBoolean(Constants.PREF_NOTIFICATIONS_ENABLED, true) &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    
    /**
     * Show exit confirmation dialog
     */
    private fun showExitConfirmation() {
        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Exit App")
            .setMessage("Are you sure you want to exit?")
            .setPositiveButton("Yes") { _, _ ->
                finish()
            }
            .setNegativeButton("No", null)
            .show()
    }
}
