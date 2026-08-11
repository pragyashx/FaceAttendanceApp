package com.college.faceattendance.activities

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityChangePasswordBinding
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Activity for changing user password
 * Requires current password verification before allowing password change
 */
class ChangePasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityChangePasswordBinding
    private val auth = FirebaseAuth.getInstance()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityChangePasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupListeners()
    }

    private fun setupToolbar() {
        supportActionBar?.apply {
            title = "Change Password"
            setDisplayHomeAsUpEnabled(true)
        }
    }

    private fun setupListeners() {
        binding.btnChangePassword.setOnClickListener {
            changePassword()
        }

        binding.btnCancel.setOnClickListener {
            finish()
        }
    }

    /**
     * Validate password inputs and change password
     */
    private fun changePassword() {
        val currentPassword = binding.etCurrentPassword.text.toString().trim()
        val newPassword = binding.etNewPassword.text.toString().trim()
        val confirmPassword = binding.etConfirmPassword.text.toString().trim()

        // Clear previous errors
        binding.tilCurrentPassword.error = null
        binding.tilNewPassword.error = null
        binding.tilConfirmPassword.error = null

        // Validate current password
        if (currentPassword.isEmpty()) {
            binding.tilCurrentPassword.error = "Current password is required"
            return
        }

        // Validate new password
        if (newPassword.isEmpty()) {
            binding.tilNewPassword.error = "New password is required"
            return
        }

        if (newPassword.length < 6) {
            binding.tilNewPassword.error = "Password must be at least 6 characters"
            return
        }

        // Validate confirm password
        if (confirmPassword.isEmpty()) {
            binding.tilConfirmPassword.error = "Please confirm your new password"
            return
        }

        if (newPassword != confirmPassword) {
            binding.tilConfirmPassword.error = "Passwords do not match"
            return
        }

        // Check if new password is same as current password
        if (currentPassword == newPassword) {
            binding.tilNewPassword.error = "New password must be different from current password"
            return
        }

        // All validations passed, proceed with password change
        showLoading(true)

        lifecycleScope.launch {
            try {
                val currentUser = auth.currentUser
                if (currentUser == null) {
                    Toast.makeText(
                        this@ChangePasswordActivity,
                        "User not authenticated",
                        Toast.LENGTH_SHORT
                    ).show()
                    showLoading(false)
                    finish()
                    return@launch
                }

                val email = currentUser.email
                if (email == null) {
                    Toast.makeText(
                        this@ChangePasswordActivity,
                        "User email not found",
                        Toast.LENGTH_SHORT
                    ).show()
                    showLoading(false)
                    return@launch
                }

                // Re-authenticate user with current password
                val credential = EmailAuthProvider.getCredential(email, currentPassword)
                currentUser.reauthenticate(credential).await()

                Timber.d("User re-authenticated successfully")

                // Update password
                currentUser.updatePassword(newPassword).await()

                Timber.d("Password updated successfully")

                Toast.makeText(
                    this@ChangePasswordActivity,
                    "Password changed successfully",
                    Toast.LENGTH_LONG
                ).show()

                showLoading(false)
                finish()

            } catch (e: Exception) {
                Timber.e(e, "Failed to change password")
                showLoading(false)

                // Handle specific error cases
                val errorMessage = when {
                    e.message?.contains("password is invalid", ignoreCase = true) == true -> {
                        binding.tilCurrentPassword.error = "Current password is incorrect"
                        "Current password is incorrect"
                    }
                    e.message?.contains("network", ignoreCase = true) == true -> {
                        "Network error. Please check your connection and try again"
                    }
                    e.message?.contains("too-many-requests", ignoreCase = true) == true -> {
                        "Too many attempts. Please try again later"
                    }
                    else -> {
                        "Failed to change password: ${e.message}"
                    }
                }

                Toast.makeText(
                    this@ChangePasswordActivity,
                    errorMessage,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    /**
     * Show/hide loading indicator
     */
    private fun showLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnChangePassword.isEnabled = !loading
        binding.btnCancel.isEnabled = !loading
        binding.etCurrentPassword.isEnabled = !loading
        binding.etNewPassword.isEnabled = !loading
        binding.etConfirmPassword.isEnabled = !loading
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
