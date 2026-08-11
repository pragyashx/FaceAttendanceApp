package com.college.faceattendance.utils

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class FaceEmbeddingMathTest {
    @Test
    fun averagesEmbeddings() {
        val result = FaceEmbeddingMath.average(
            listOf(floatArrayOf(1f, 3f), floatArrayOf(3f, 5f))
        )

        assertArrayEquals(floatArrayOf(2f, 4f), result!!, 0.0001f)
    }

    @Test
    fun rejectsMismatchedEmbeddingSizes() {
        assertThrows(IllegalArgumentException::class.java) {
            FaceEmbeddingMath.average(listOf(floatArrayOf(1f), floatArrayOf(1f, 2f)))
        }
        assertThrows(IllegalArgumentException::class.java) {
            FaceEmbeddingMath.cosineSimilarity(floatArrayOf(1f), floatArrayOf(1f, 2f))
        }
    }

    @Test
    fun calculatesNormalizedCosineSimilarity() {
        assertEquals(1f, FaceEmbeddingMath.cosineSimilarity(floatArrayOf(1f, 0f), floatArrayOf(2f, 0f)), 0.0001f)
        assertEquals(0f, FaceEmbeddingMath.cosineSimilarity(floatArrayOf(1f, 0f), floatArrayOf(-1f, 0f)), 0.0001f)
        assertEquals(0f, FaceEmbeddingMath.cosineSimilarity(floatArrayOf(0f), floatArrayOf(0f)), 0.0001f)
    }
}
