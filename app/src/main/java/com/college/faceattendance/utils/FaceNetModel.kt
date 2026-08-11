package com.college.faceattendance.utils

import android.content.Context
import android.graphics.Bitmap
import org.tensorflow.lite.Interpreter
import org.tensorflow.lite.support.common.FileUtil
import org.tensorflow.lite.support.common.ops.NormalizeOp
import org.tensorflow.lite.support.image.ImageProcessor
import org.tensorflow.lite.support.image.TensorImage
import org.tensorflow.lite.support.image.ops.ResizeOp
import timber.log.Timber
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * FaceNet model wrapper using TensorFlow Lite
 * Extracts 512-dimensional face embeddings
 */
class FaceNetModel(context: Context) {
    
    private var interpreter: Interpreter? = null
    private val imageProcessor: ImageProcessor
    
    companion object {
        private const val MODEL_FILE = "facenet.tflite"
        private const val INPUT_SIZE = 160 // FaceNet input size: 160x160
        private const val OUTPUT_SIZE = 512 // FaceNet embedding size
        private const val MEAN = 127.5f
        private const val STD = 128.0f
    }
    
    init {
        try {
            // Load TensorFlow Lite model
            val model = FileUtil.loadMappedFile(context, MODEL_FILE)
            
            // Configure interpreter options
            val options = Interpreter.Options().apply {
                setNumThreads(4) // Use 4 threads for better performance
                setUseNNAPI(false) // Disable NNAPI for now (can enable for hardware acceleration)
            }
            
            interpreter = Interpreter(model, options)
            
            // Configure image processor
            imageProcessor = ImageProcessor.Builder()
                .add(ResizeOp(INPUT_SIZE, INPUT_SIZE, ResizeOp.ResizeMethod.BILINEAR))
                .add(NormalizeOp(MEAN, STD))
                .build()
            
            Timber.d("FaceNet model loaded successfully")
        } catch (e: Exception) {
            Timber.e(e, "Failed to load FaceNet model")
            throw RuntimeException("Failed to load FaceNet model: ${e.message}")
        }
    }
    
    /**
     * Extract face embedding from bitmap
     * @param faceBitmap Cropped face image
     * @return 512-dimensional embedding vector
     */
    fun extractEmbedding(faceBitmap: Bitmap): FloatArray {
        try {
            // Preprocess image
            var tensorImage = TensorImage.fromBitmap(faceBitmap)
            tensorImage = imageProcessor.process(tensorImage)
            
            // Prepare input buffer
            val inputBuffer = tensorImage.buffer
            
            // Prepare output buffer
            val outputBuffer = ByteBuffer.allocateDirect(OUTPUT_SIZE * 4) // 4 bytes per float
            outputBuffer.order(ByteOrder.nativeOrder())
            
            // Run inference
            val startTime = System.currentTimeMillis()
            interpreter?.run(inputBuffer, outputBuffer)
            val inferenceTime = System.currentTimeMillis() - startTime
            
            Timber.d("Face embedding extracted in ${inferenceTime}ms")
            
            // Convert output buffer to float array
            outputBuffer.rewind()
            val embedding = FloatArray(OUTPUT_SIZE)
            outputBuffer.asFloatBuffer().get(embedding)
            
            // Normalize embedding (L2 normalization)
            return normalizeEmbedding(embedding)
        } catch (e: Exception) {
            Timber.e(e, "Failed to extract embedding")
            throw RuntimeException("Failed to extract embedding: ${e.message}")
        }
    }
    
    /**
     * Extract embeddings from multiple face images and average them
     * @param faceBitmaps List of face images
     * @return Averaged 512-dimensional embedding vector
     */
    fun extractAveragedEmbedding(faceBitmaps: List<Bitmap>): FloatArray {
        if (faceBitmaps.isEmpty()) {
            throw IllegalArgumentException("Face bitmaps list is empty")
        }
        
        // Extract embeddings for all faces
        val embeddings = faceBitmaps.map { extractEmbedding(it) }
        
        // Average embeddings
        val averagedEmbedding = FloatArray(OUTPUT_SIZE)
        for (i in 0 until OUTPUT_SIZE) {
            var sum = 0f
            for (embedding in embeddings) {
                sum += embedding[i]
            }
            averagedEmbedding[i] = sum / embeddings.size
        }
        
        // Normalize averaged embedding
        return normalizeEmbedding(averagedEmbedding)
    }
    
    /**
     * Normalize embedding using L2 normalization
     */
    private fun normalizeEmbedding(embedding: FloatArray): FloatArray {
        var sumSquares = 0f
        for (value in embedding) {
            sumSquares += value * value
        }
        
        val magnitude = kotlin.math.sqrt(sumSquares)
        
        return if (magnitude > 0) {
            FloatArray(embedding.size) { i -> embedding[i] / magnitude }
        } else {
            embedding
        }
    }
    
    /**
     * Calculate cosine similarity between two embeddings
     * @return Similarity score between 0 and 1 (higher is more similar)
     */
    fun calculateSimilarity(embedding1: FloatArray, embedding2: FloatArray): Float {
        return FaceEmbeddingMath.cosineSimilarity(embedding1, embedding2)
    }
    
    /**
     * Close interpreter and release resources
     */
    fun close() {
        interpreter?.close()
        interpreter = null
        Timber.d("FaceNet model closed")
    }
}
