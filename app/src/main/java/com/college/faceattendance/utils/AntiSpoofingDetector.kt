package com.college.faceattendance.utils

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mlkit.vision.face.Face
import timber.log.Timber
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Anti-Spoofing Detector for liveness detection
 * Detects printed photos, screen replays, and other spoofing attempts
 */
class AntiSpoofingDetector {
    
    private var previousFaceX: Float = 0f
    private var previousFaceY: Float = 0f
    private var movementDetected = false
    private var blinkDetected = false
    private var blinkCount = 0
    
    private val eyeClosedThreshold = 0.3f
    private val movementThreshold = 0.05f // 5% of face width
    
    companion object {
        private const val MIN_BLINKS_REQUIRED = 1
        private const val MIN_MOVEMENT_REQUIRED = 0.05f
        private const val TEXTURE_VARIANCE_THRESHOLD = 20.0
    }
    
    /**
     * Check if face is live (not a photo or video)
     * @return true if live, false if spoofing detected
     */
    fun checkLiveness(face: Face, faceBitmap: Bitmap): LivenessResult {
        val checks = mutableListOf<String>()
        var score = 0
        
        // 1. Eye Blink Detection
        val blinkResult = detectEyeBlink(face)
        if (blinkResult) {
            checks.add("Blink detected")
            score += 30
        } else {
            checks.add("No blink")
        }
        
        // 2. Motion Detection
        val motionResult = detectMotion(face)
        if (motionResult) {
            checks.add("Motion detected")
            score += 30
        } else {
            checks.add("No motion")
        }
        
        // 3. Texture Analysis
        val textureResult = analyzeTexture(faceBitmap)
        if (textureResult) {
            checks.add("Valid texture")
            score += 40
        } else {
            checks.add("Invalid texture (possible photo)")
        }
        
        val isLive = score >= 60 // At least 2 out of 3 checks must pass
        
        Timber.d("Liveness check: score=$score, checks=$checks, isLive=$isLive")
        
        return LivenessResult(
            isLive = isLive,
            confidence = score / 100f,
            checks = checks
        )
    }
    
    /**
     * Detect eye blink
     */
    private fun detectEyeBlink(face: Face): Boolean {
        val leftEyeOpenProb = face.leftEyeOpenProbability
        val rightEyeOpenProb = face.rightEyeOpenProbability
        
        if (leftEyeOpenProb == null || rightEyeOpenProb == null) {
            Timber.d("Eye open probability not available")
            return false
        }
        
        // Check if eyes are closed
        val eyesClosed = leftEyeOpenProb < eyeClosedThreshold && rightEyeOpenProb < eyeClosedThreshold
        
        if (eyesClosed) {
            if (!blinkDetected) {
                blinkCount++
                blinkDetected = true
                Timber.d("Blink detected! Count: $blinkCount")
            }
        } else {
            blinkDetected = false
        }
        
        return blinkCount >= MIN_BLINKS_REQUIRED
    }
    
    /**
     * Detect face motion/movement
     */
    private fun detectMotion(face: Face): Boolean {
        val boundingBox = face.boundingBox
        val currentX = boundingBox.exactCenterX()
        val currentY = boundingBox.exactCenterY()
        
        if (previousFaceX == 0f && previousFaceY == 0f) {
            // First frame, initialize position
            previousFaceX = currentX
            previousFaceY = currentY
            return false
        }
        
        // Calculate movement delta
        val deltaX = abs(currentX - previousFaceX)
        val deltaY = abs(currentY - previousFaceY)
        
        // Calculate movement relative to face size
        val faceWidth = boundingBox.width().toFloat()
        val relativeMovement = sqrt((deltaX.pow(2) + deltaY.pow(2))) / faceWidth
        
        if (relativeMovement > movementThreshold) {
            movementDetected = true
            Timber.d("Motion detected: relativeMovement=%.4f", relativeMovement)
        }
        
        // Update previous position
        previousFaceX = currentX
        previousFaceY = currentY
        
        return movementDetected && relativeMovement >= MIN_MOVEMENT_REQUIRED
    }
    
    /**
     * Analyze texture to detect printed photos
     */
    private fun analyzeTexture(faceBitmap: Bitmap): Boolean {
        try {
            // Calculate variance of pixel values
            val variance = calculatePixelVariance(faceBitmap)
            
            // Printed photos typically have lower variance
            val isValidTexture = variance > TEXTURE_VARIANCE_THRESHOLD
            
            Timber.d("Texture analysis: variance=%.2f, valid=$isValidTexture", variance)
            
            return isValidTexture
        } catch (e: Exception) {
            Timber.e(e, "Failed to analyze texture")
            return true // Assume valid if analysis fails
        }
    }
    
    /**
     * Calculate pixel variance (measure of texture complexity)
     */
    private fun calculatePixelVariance(bitmap: Bitmap): Double {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        
        // Convert to grayscale and calculate mean
        var sum = 0.0
        val grayscale = pixels.map { pixel ->
            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)
            val gray = (0.299 * r + 0.587 * g + 0.114 * b).toInt()
            sum += gray
            gray
        }
        
        val mean = sum / grayscale.size
        
        // Calculate variance
        var varianceSum = 0.0
        for (value in grayscale) {
            varianceSum += (value - mean).pow(2)
        }
        
        return varianceSum / grayscale.size
    }
    
    /**
     * Reset detector state
     */
    fun reset() {
        previousFaceX = 0f
        previousFaceY = 0f
        movementDetected = false
        blinkDetected = false
        blinkCount = 0
        Timber.d("AntiSpoofingDetector reset")
    }
    
    /**
     * Liveness detection result
     */
    data class LivenessResult(
        val isLive: Boolean,
        val confidence: Float,
        val checks: List<String>
    )
}
