package com.college.faceattendance.utils

import java.security.MessageDigest

/** Password hashing used for the legacy student credential record. */
object PasswordHasher {
    fun sha256(password: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(password.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }
    }
}
