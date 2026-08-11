package com.college.faceattendance.utils

/** Pure operations used by enrollment and recognition. */
object FaceEmbeddingMath {
    fun average(embeddings: List<FloatArray>): FloatArray? {
        if (embeddings.isEmpty()) return null

        val size = embeddings.first().size
        require(embeddings.all { it.size == size }) { "Embeddings must have the same size" }

        val average = FloatArray(size)
        embeddings.forEach { embedding ->
            embedding.forEachIndexed { index, value -> average[index] += value }
        }
        average.indices.forEach { index -> average[index] = average[index] / embeddings.size }
        return average
    }

    fun cosineSimilarity(embedding1: FloatArray, embedding2: FloatArray): Float {
        require(embedding1.size == embedding2.size) { "Embeddings must have the same size" }

        var dotProduct = 0f
        var magnitude1 = 0f
        var magnitude2 = 0f
        embedding1.indices.forEach { index ->
            dotProduct += embedding1[index] * embedding2[index]
            magnitude1 += embedding1[index] * embedding1[index]
            magnitude2 += embedding2[index] * embedding2[index]
        }

        val denominator = kotlin.math.sqrt(magnitude1) * kotlin.math.sqrt(magnitude2)
        if (denominator == 0f) return 0f

        return ((dotProduct / denominator) + 1f) / 2f
    }
}
