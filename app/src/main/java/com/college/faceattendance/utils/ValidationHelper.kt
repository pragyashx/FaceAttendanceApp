package com.college.faceattendance.utils

/**
 * Helper class for form validation
 */
object ValidationHelper {
    
    /**
     * Validate if field is not empty
     */
    fun isNotEmpty(text: String): Boolean {
        return text.isNotBlank()
    }
    
    /**
     * Validate email format
     */
    fun isValidEmail(email: String): Boolean {
        return EMAIL_REGEX.matches(email)
    }
    
    /**
     * Validate password length (minimum 6 characters)
     */
    fun isValidPassword(password: String): Boolean {
        return password.length >= 6
    }
    
    /**
     * Check if passwords match
     */
    fun doPasswordsMatch(password: String, confirmPassword: String): Boolean {
        return password == confirmPassword
    }
    
    /**
     * Validate enrollment number format
     */
    fun isValidEnrollmentNumber(enrollmentNumber: String): Boolean {
        return enrollmentNumber.length >= 4
    }
    
    /**
     * Validate phone number format
     */
    fun isValidPhoneNumber(phone: String): Boolean {
        return phone.matches(Regex("^\\+?[0-9]{10,15}$"))
    }
    
    /**
     * Get error message for empty field
     */
    fun getEmptyFieldError(): String {
        return "This field is required"
    }
    
    /**
     * Get error message for invalid email
     */
    fun getInvalidEmailError(): String {
        return "Invalid email address"
    }
    
    /**
     * Get error message for invalid password
     */
    fun getInvalidPasswordError(): String {
        return "Password must be at least 6 characters"
    }
    
    /**
     * Get error message for password mismatch
     */
    fun getPasswordMismatchError(): String {
        return "Passwords do not match"
    }

    private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
}
