package com.college.faceattendance.utils

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RetryHelperTest {
    @Test
    fun retriesTransientFailuresAndReturnsResult() = runTest {
        var attempts = 0

        val result = RetryHelper.withRetry(maxAttempts = 3, initialDelayMs = 0, timeoutMs = 1_000) {
            attempts++
            if (attempts < 3) error("temporary")
            "success"
        }

        assertEquals("success", result)
        assertEquals(3, attempts)
    }

    @Test(expected = IllegalStateException::class)
    fun throwsAfterMaximumAttempts() = runTest {
        RetryHelper.withRetry(maxAttempts = 2, initialDelayMs = 0, timeoutMs = 1_000) {
            error("permanent")
        }
    }
}
