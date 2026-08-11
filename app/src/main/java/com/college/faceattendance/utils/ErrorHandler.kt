package com.college.faceattendance.utils

import com.google.firebase.crashlytics.FirebaseCrashlytics
import timber.log.Timber

object ErrorHandler {
    fun report(error: Throwable, context: String = "Application error") {
        Timber.e(error, context)
        runCatching { FirebaseCrashlytics.getInstance().recordException(error) }
    }

    fun userMessage(error: Throwable): String {
        return when {
            error.message?.contains("network", ignoreCase = true) == true ->
                "Network error. Check your connection and try again."
            error.message?.contains("timeout", ignoreCase = true) == true ->
                "The request timed out. Please try again."
            else -> "Something went wrong. Please try again."
        }
    }
}
