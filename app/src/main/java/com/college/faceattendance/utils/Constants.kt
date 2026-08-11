package com.college.faceattendance.utils

/**
 * Constants used throughout the application
 */
object Constants {
    
    // Firebase Collections
    const val COLLECTION_USERS = "users"
    const val COLLECTION_STUDENTS = "students"
    const val COLLECTION_ATTENDANCE = "attendance"
    const val COLLECTION_COURSES = "courses"
    const val COLLECTION_SUBJECTS = "subjects"
    const val COLLECTION_NOTIFICATIONS = "notifications"
    const val COLLECTION_NOTIFICATION_REQUESTS = "notification_requests"
    const val COLLECTION_ATTENDANCE_SESSIONS = "attendance_sessions"
    
    // SharedPreferences
    const val PREF_NAME = "FaceAttendancePrefs"
    const val PREF_USER_ID = "user_id"
    const val PREF_USER_ROLE = "user_role"
    const val PREF_USER_NAME = "user_name"
    const val PREF_REMEMBER_ME = "remember_me"
    const val PREF_IS_LOGGED_IN = "is_logged_in"
    const val PREF_NOTIFICATIONS_ENABLED = "notifications_enabled"
    const val PREF_NOTIFICATION_SOUND = "notification_sound"
    const val PREF_LOW_ATTENDANCE_ALERTS = "low_attendance_alerts"
    const val PREF_THEME = "theme"
    const val PREF_FCM_TOKEN = "fcm_token"
    
    // Face Recognition
    const val FACE_RECOGNITION_THRESHOLD = 0.70f // 70% similarity
    const val FACE_EMBEDDING_SIZE = 512
    const val FACE_IMAGE_SIZE = 160 // FaceNet input size
    const val FACE_ENROLLMENT_COUNT = 5
    
    // Request Codes
    const val REQUEST_CAMERA_PERMISSION = 100
    const val REQUEST_STORAGE_PERMISSION = 101
    const val REQUEST_LOCATION_PERMISSION = 102
    const val REQUEST_IMAGE_CAPTURE = 200
    
    // Intent Extras
    const val EXTRA_STUDENT_ID = "student_id"
    const val EXTRA_SESSION_ID = "session_id"
    const val EXTRA_COURSE = "course"
    const val EXTRA_SUBJECT = "subject"
    const val EXTRA_SEMESTER = "semester"
    const val EXTRA_ATTENDANCE_DATA = "attendance_data"
    const val EXTRA_NOTIFICATION_ID = "notification_id"
    
    // Firebase Storage Paths
    const val STORAGE_PROFILE_IMAGES = "profile_images"
    const val STORAGE_FACE_IMAGES = "face_images"
    
    // Date/Time Formats
    const val DATE_FORMAT = "dd MMM yyyy"
    const val TIME_FORMAT = "hh:mm a"
    const val DATE_TIME_FORMAT = "dd MMM yyyy, hh:mm a"
    
    // Notification Channels
    const val CHANNEL_ID_ATTENDANCE = "attendance_channel"
    const val CHANNEL_ID_ALERTS = "alerts_channel"
    const val CHANNEL_NAME_ATTENDANCE = "Attendance Notifications"
    const val CHANNEL_NAME_ALERTS = "Alert Notifications"

    // Notification types
    const val NOTIFICATION_TYPE_ATTENDANCE = "attendance_marked"
    const val NOTIFICATION_TYPE_LOW_ATTENDANCE = "low_attendance_alert"
    const val NOTIFICATION_TYPE_ANNOUNCEMENT = "announcement"
    
    // Courses (Default)
    val DEFAULT_COURSES = listOf("BCA", "MCA", "B.Tech", "M.Tech", "BBA", "MBA")
    
    // Semesters
    val SEMESTERS = listOf("1st Semester", "2nd Semester", "3rd Semester", "4th Semester", 
                           "5th Semester", "6th Semester", "7th Semester", "8th Semester")
}
