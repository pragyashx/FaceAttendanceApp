package com.college.faceattendance.activities

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityAppSettingsBinding
import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.FirebaseHelper
import com.college.faceattendance.utils.NotificationHelper
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber

class AppSettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityAppSettingsBinding
    private val preferences by lazy { getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE) }
    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            binding.switchNotifications.isChecked = false
            binding.switchNotificationSound.isEnabled = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAppSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.profile_app_settings)

        binding.spinnerTheme.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            resources.getStringArray(R.array.theme_options)
        )
        loadSettings()
        binding.btnSaveSettings.setOnClickListener { saveSettings() }
        binding.switchNotifications.setOnCheckedChangeListener { _, enabled ->
            binding.switchNotificationSound.isEnabled = enabled
            if (enabled) requestNotificationPermissionIfNeeded()
        }
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun loadSettings() {
        binding.switchNotifications.isChecked = preferences.getBoolean(Constants.PREF_NOTIFICATIONS_ENABLED, true) &&
            NotificationHelper.areNotificationsEnabled(this)
        binding.switchNotificationSound.isChecked = preferences.getBoolean(Constants.PREF_NOTIFICATION_SOUND, true)
        binding.switchLowAttendance.isChecked = preferences.getBoolean(Constants.PREF_LOW_ATTENDANCE_ALERTS, true)
        binding.switchNotificationSound.isEnabled = binding.switchNotifications.isChecked
        binding.spinnerTheme.setSelection(
            resources.getStringArray(R.array.theme_values).indexOf(preferences.getString(Constants.PREF_THEME, "system"))
                .coerceAtLeast(0)
        )
    }

    private fun saveSettings() {
        val themeValues = resources.getStringArray(R.array.theme_values)
        val selectedTheme = themeValues[binding.spinnerTheme.selectedItemPosition]
        preferences.edit()
            .putBoolean(Constants.PREF_NOTIFICATIONS_ENABLED, binding.switchNotifications.isChecked)
            .putBoolean(Constants.PREF_NOTIFICATION_SOUND, binding.switchNotificationSound.isChecked)
            .putBoolean(Constants.PREF_LOW_ATTENDANCE_ALERTS, binding.switchLowAttendance.isChecked)
            .putString(Constants.PREF_THEME, selectedTheme)
            .apply()

        val userId = FirebaseHelper.getCurrentUserId()
        if (userId.isNotBlank()) {
            lifecycleScope.launch {
                runCatching {
                    FirebaseHelper.getUsersCollection().document(userId).set(
                        mapOf(
                            "notificationsEnabled" to binding.switchNotifications.isChecked,
                            "notificationSound" to binding.switchNotificationSound.isChecked,
                            "lowAttendanceAlerts" to binding.switchLowAttendance.isChecked,
                            "theme" to selectedTheme
                        ),
                        SetOptions.merge()
                    ).await()
                }.onFailure { Timber.w(it, "Unable to sync settings to Firestore") }
            }
        }

        AppCompatDelegate.setDefaultNightMode(
            when (selectedTheme) {
                "dark" -> AppCompatDelegate.MODE_NIGHT_YES
                "light" -> AppCompatDelegate.MODE_NIGHT_NO
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
        Toast.makeText(this, R.string.settings_saved, Toast.LENGTH_SHORT).show()
        if (!binding.switchNotifications.isChecked) {
            com.college.faceattendance.utils.NotificationHelper.cancelAllNotifications(this)
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
