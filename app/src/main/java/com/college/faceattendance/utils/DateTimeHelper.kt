package com.college.faceattendance.utils

import java.text.SimpleDateFormat
import java.util.*

/**
 * Helper class for date and time operations
 */
object DateTimeHelper {
    
    /**
     * Format date to readable string
     */
    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat(Constants.DATE_FORMAT, Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
    
    /**
     * Format time to readable string
     */
    fun formatTime(timestamp: Long): String {
        val sdf = SimpleDateFormat(Constants.TIME_FORMAT, Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
    
    /**
     * Format date and time to readable string
     */
    fun formatDateTime(timestamp: Long): String {
        val sdf = SimpleDateFormat(Constants.DATE_TIME_FORMAT, Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
    
    /**
     * Get current date string
     */
    fun getCurrentDate(): String {
        return formatDate(System.currentTimeMillis())
    }
    
    /**
     * Get current time string
     */
    fun getCurrentTime(): String {
        return formatTime(System.currentTimeMillis())
    }
    
    /**
     * Get current date and time string
     */
    fun getCurrentDateTime(): String {
        return formatDateTime(System.currentTimeMillis())
    }
    
    /**
     * Get day of week
     */
    fun getDayOfWeek(timestamp: Long): String {
        val sdf = SimpleDateFormat("EEEE", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
    
    /**
     * Get month name
     */
    fun getMonthName(timestamp: Long): String {
        val sdf = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }
}
