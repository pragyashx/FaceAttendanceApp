package com.college.faceattendance.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.college.faceattendance.databinding.ActivitySplashBinding
import com.college.faceattendance.utils.Constants
import com.college.faceattendance.utils.FirebaseHelper
import timber.log.Timber

/**
 * Splash screen activity
 * Shows branding and checks login status
 */
class SplashActivity : AppCompatActivity() {
    
    private lateinit var binding: ActivitySplashBinding
    private lateinit var sharedPreferences: SharedPreferences
    
    companion object {
        private const val SPLASH_DELAY = 2500L // 2.5 seconds
    }
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)
        
        sharedPreferences = getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
        
        // Navigate after delay
        Handler(Looper.getMainLooper()).postDelayed({
            checkLoginStatus()
        }, SPLASH_DELAY)
    }
    
    /**
     * Check if user is logged in and navigate accordingly
     */
    private fun checkLoginStatus() {
        val isLoggedIn = sharedPreferences.getBoolean(Constants.PREF_IS_LOGGED_IN, false)
        val rememberMe = sharedPreferences.getBoolean(Constants.PREF_REMEMBER_ME, false)
        val isFirebaseLoggedIn = FirebaseHelper.isUserLoggedIn()
        
        Timber.d("Login status - Prefs: $isLoggedIn, RememberMe: $rememberMe, Firebase: $isFirebaseLoggedIn")
        
        if (isLoggedIn && rememberMe && isFirebaseLoggedIn) {
            // User is logged in, navigate to Dashboard
            navigateToDashboard()
        } else {
            // User is not logged in, navigate to Login
            navigateToLogin()
        }
    }
    
    /**
     * Navigate to Login screen
     */
    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        startActivity(intent)
        finish()
    }
    
    /**
     * Navigate to Dashboard screen
     */
    private fun navigateToDashboard() {
        val intent = Intent(this, DashboardActivity::class.java)
        startActivity(intent)
        finish()
    }
}
