package com.college.faceattendance.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityProfileSettingsBinding
import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.FirebaseHelper
import com.google.firebase.firestore.FieldValue
import timber.log.Timber
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ProfileSettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivityProfileSettingsBinding
    private lateinit var sharedPreferences: SharedPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileSettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sharedPreferences = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)

        setupToolbar()
        setupListeners()
        loadUserData()
    }

    override fun onResume() {
        super.onResume()
        if (::binding.isInitialized) loadUserData()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun setupListeners() {
        binding.cardEditProfile.setOnClickListener {
            startActivity(Intent(this, EditProfileActivity::class.java))
        }

        binding.cardChangePassword.setOnClickListener {
            startActivity(Intent(this, ChangePasswordActivity::class.java))
        }

        binding.cardAppSettings.setOnClickListener {
            startActivity(Intent(this, AppSettingsActivity::class.java))
        }

        binding.cardHelp.setOnClickListener {
            startActivity(Intent(this, HelpSupportActivity::class.java))
        }

        binding.cardAbout.setOnClickListener {
            startActivity(Intent(this, AboutAppActivity::class.java))
        }

        binding.cardNotificationHistory.setOnClickListener {
            startActivity(Intent(this, NotificationHistoryActivity::class.java))
        }

        binding.cardLogout.setOnClickListener {
            showLogoutConfirmation()
        }
    }

    private fun loadUserData() {
        val userName = sharedPreferences.getString(Constants.PREF_USER_NAME, "User")
        val userRole = sharedPreferences.getString(Constants.PREF_USER_ROLE, "Teacher")
        val userId = sharedPreferences.getString(Constants.PREF_USER_ID, "")

        binding.tvUserName.text = userName
        binding.tvUserRole.text = userRole?.replaceFirstChar { it.uppercase() }
        binding.tvUserId.text = "ID: $userId"

        if (!userId.isNullOrBlank()) {
            lifecycleScope.launch {
                runCatching {
                    FirebaseHelper.getUsersCollection().document(userId).get().await()
                }.onSuccess { document ->
                    val photoUrl = document.getString("profileImageUrl")
                        ?: document.getString("photoUrl")
                    if (!photoUrl.isNullOrBlank()) {
                        Glide.with(this@ProfileSettingsActivity)
                            .load(photoUrl)
                            .placeholder(R.drawable.ic_student)
                            .error(R.drawable.ic_student)
                            .circleCrop()
                            .into(binding.ivProfilePhoto)
                    }
                }.onFailure { Timber.w(it, "Unable to load profile photo") }
            }
        }

        Timber.d("User profile loaded: $userName")
    }

    private fun showLogoutConfirmation() {
        AlertDialog.Builder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Yes") { _, _ ->
                logout()
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun logout() {
        val userId = FirebaseHelper.getCurrentUserId()
        lifecycleScope.launch {
            runCatching {
                if (userId.isNotBlank()) {
                    FirebaseHelper.getUsersCollection().document(userId)
                        .update("fcmToken", FieldValue.delete())
                        .await()
                }
            }.onFailure { Timber.w(it, "Unable to clear FCM token during logout") }

            sharedPreferences.edit().clear().apply()
            FirebaseHelper.signOut()

            val intent = Intent(this@ProfileSettingsActivity, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
            Toast.makeText(this@ProfileSettingsActivity, "Logged out successfully", Toast.LENGTH_SHORT).show()
            Timber.d("User logged out")
        }
    }
}
