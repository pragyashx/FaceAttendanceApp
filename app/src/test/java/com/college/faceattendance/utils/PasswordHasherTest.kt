package com.college.faceattendance.utils

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PasswordHasherTest {
    @Test
    fun producesStableSha256WithoutStoringPlaintext() {
        val hash = PasswordHasher.sha256("password")

        assertEquals(
            "5e884898da28047151d0e56f8dc6292773603d0d6aabbdd62a11ef721d1542d8",
            hash
        )
        assertNotEquals("password", hash)
        assertEquals(hash, PasswordHasher.sha256("password"))
    }
}
