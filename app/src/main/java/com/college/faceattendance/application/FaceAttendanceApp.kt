package com.college.faceattendance.application

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import com.college.faceattendance.utils.NetworkHelper
import com.college.faceattendance.utils.OfflineAttendanceSyncWorker
import com.college.faceattendance.utils.NotificationHelper
import com.college.faceattendance.utils.OfflineSyncManager
import com.college.faceattendance.utils.ErrorHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * Application class for initialization
 */
class FaceAttendanceApp : Application() {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    
    override fun onCreate() {
        super.onCreate()
        
        // Initialize Timber for logging
        if (com.college.faceattendance.BuildConfig.DEBUG) {
            Timber.plant(Timber.DebugTree())
        }
        when (getSharedPreferences(com.college.faceattendance.utils.Constants.PREF_NAME, MODE_PRIVATE)
            .getString(com.college.faceattendance.utils.Constants.PREF_THEME, "system")) {
            "dark" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            "light" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
        val systemExceptionHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            ErrorHandler.report(error, "Uncaught application exception")
            systemExceptionHandler?.uncaughtException(thread, error)
        }

        NotificationHelper.createNotificationChannels(this)
        OfflineAttendanceSyncWorker.schedule(this)
        syncOfflineAttendance()
        NetworkHelper.registerNetworkCallback(
            context = this,
            onAvailable = { syncOfflineAttendance() },
            onLost = { Timber.d("Network connection lost") }
        )
        
        Timber.d("FaceAttendanceApp initialized")
    }
    
    private fun syncOfflineAttendance() {
        applicationScope.launch {
            val synced = OfflineSyncManager(this@FaceAttendanceApp).syncPendingAttendance()
            if (synced > 0) Timber.i("Synced $synced offline attendance records")
            if (OfflineSyncManager(this@FaceAttendanceApp).pendingCount() > 0) {
                OfflineAttendanceSyncWorker.schedule(this@FaceAttendanceApp)
            }
        }
    }
}
