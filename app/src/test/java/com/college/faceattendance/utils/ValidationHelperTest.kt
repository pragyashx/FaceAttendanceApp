package com.college.faceattendance.utils

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidationHelperTest {
    @Test
    fun validatesRequiredFieldsAndPasswords() {
        assertTrue(ValidationHelper.isNotEmpty("value"))
        assertFalse(ValidationHelper.isNotEmpty("   "))
        assertTrue(ValidationHelper.isValidPassword("secret"))
        assertFalse(ValidationHelper.isValidPassword("short"))
        assertTrue(ValidationHelper.doPasswordsMatch("secret", "secret"))
        assertFalse(ValidationHelper.doPasswordsMatch("secret", "different"))
    }

    @Test
    fun validatesEmailEnrollmentAndPhoneFormats() {
        assertTrue(ValidationHelper.isValidEmail("teacher@example.com"))
        assertFalse(ValidationHelper.isValidEmail("not-an-email"))
        assertTrue(ValidationHelper.isValidEnrollmentNumber("ENR-1001"))
        assertFalse(ValidationHelper.isValidEnrollmentNumber("123"))
        assertTrue(ValidationHelper.isValidPhoneNumber("+919876543210"))
        assertFalse(ValidationHelper.isValidPhoneNumber("phone-number"))
    }
}
