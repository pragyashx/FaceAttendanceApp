package com.college.faceattendance.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.college.faceattendance.BuildConfig
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityLoginBinding
import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.ValidationHelper
import com.college.faceattendance.viewmodels.LoginViewModel
import com.google.android.material.textfield.TextInputEditText
import timber.log.Timber

/**
 * Login Activity
 * Handles user authentication
 */
class LoginActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()
    private lateinit var sharedPreferences: SharedPreferences
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        sharedPreferences = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)

        if (BuildConfig.DEBUG) {
            binding.etEmail.setText(LoginViewModel.DEMO_ENROLLMENT)
            binding.etPassword.setText(LoginViewModel.DEMO_PASSWORD)
        }
        
        setupObservers()
        setupClickListeners()
    }
    
    /**
     * Setup observers for LiveData
     */
    private fun setupObservers() {
        viewModel.loading.observe(this) { isLoading ->
            showLoading(isLoading)
        }
        
        viewModel.loginState.observe(this) { state ->
            when (state) {
                is LoginViewModel.LoginState.Success -> {
                    // Save login state
                    saveLoginState(state.user.userId, state.user.role, state.user.name)
                    
                    // Navigate to Dashboard
                    navigateToDashboard()
                }
                is LoginViewModel.LoginState.Error -> {
                    showError(state.message)
                }
                is LoginViewModel.LoginState.PasswordResetSent -> {
                    showMessage("Password reset email sent. Please check your inbox.")
                }
            }
        }
    }
    
    /**
     * Setup click listeners
     */
    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            handleLogin()
        }
        
        binding.tvForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }
    }
    
    /**
     * Handle login button click
     */
    private fun handleLogin() {
        val email = binding.etEmail.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()
        
        // Validate inputs
        if (!validateInputs(email, password)) {
            return
        }
        
        // Perform login
        // For now, we'll use email format as: enrollmentNumber@college.com
        val formattedEmail = if (email.contains("@")) email else "$email@faceattendance.com"
        
        viewModel.login(formattedEmail, password)
    }
    
    /**
     * Validate input fields
     */
    private fun validateInputs(email: String, password: String): Boolean {
        if (!ValidationHelper.isNotEmpty(email)) {
            binding.tilEmail.error = ValidationHelper.getEmptyFieldError()
            return false
        } else {
            binding.tilEmail.error = null
        }
        
        if (!ValidationHelper.isNotEmpty(password)) {
            binding.tilPassword.error = ValidationHelper.getEmptyFieldError()
            return false
        } else {
            binding.tilPassword.error = null
        }
        
        return true
    }
    
    /**
     * Show forgot password dialog
     */
    private fun showForgotPasswordDialog() {
        val dialogView = layoutInflater.inflate(R.layout.dialog_forgot_password, null)
        val etEmail = dialogView.findViewById<TextInputEditText>(R.id.etEmail)
        
        AlertDialog.Builder(this)
            .setTitle("Reset Password")
            .setMessage("Enter your email address to receive password reset link")
            .setView(dialogView)
            .setPositiveButton("Send") { dialog, _ ->
                val email = etEmail.text.toString().trim()
                if (ValidationHelper.isNotEmpty(email)) {
                    val formattedEmail = if (email.contains("@")) email else "$email@faceattendance.com"
                    viewModel.sendPasswordReset(formattedEmail)
                } else {
                    showError("Please enter email address")
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                dialog.dismiss()
            }
            .show()
    }
    
    /**
     * Save login state to SharedPreferences
     */
    private fun saveLoginState(userId: String, role: String, name: String) {
        val rememberMe = binding.cbRememberMe.isChecked
        
        sharedPreferences.edit().apply {
            putBoolean(Constants.PREF_IS_LOGGED_IN, true)
            putBoolean(Constants.PREF_REMEMBER_ME, rememberMe)
            putString(Constants.PREF_USER_ID, userId)
            putString(Constants.PREF_USER_ROLE, role)
            putString(Constants.PREF_USER_NAME, name)
            apply()
        }
        
        Timber.d("Login state saved - Remember me: $rememberMe")
    }
    
    /**
     * Navigate to Dashboard
     */
    private fun navigateToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
    
    /**
     * Show loading state
     */
    private fun showLoading(isLoading: Boolean) {
        binding.progressBar.visibility = if (isLoading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled = !isLoading
    }
    
    /**
     * Show error message
     */
    private fun showError(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
        Timber.e("Error: $message")
    }
    
    /**
     * Show success message
     */
    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }
}
