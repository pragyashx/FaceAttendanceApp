package com.college.faceattendance.utils

import kotlinx.coroutines.delay
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout

object RetryHelper {
    suspend fun <T> withRetry(
        maxAttempts: Int = 3,
        initialDelayMs: Long = 500,
        timeoutMs: Long = 15_000,
        operation: suspend () -> T
    ): T {
        var attempt = 0
        var delayMs = initialDelayMs
        while (true) {
            try {
                return withTimeout(timeoutMs) { operation() }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                attempt++
                if (attempt >= maxAttempts) throw error
                delay(delayMs)
                delayMs = (delayMs * 2).coerceAtMost(8_000)
            }
        }
    }
}
