package com.college.faceattendance.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Rect;

import androidx.annotation.NonNull;
import androidx.camera.core.ImageProxy;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.face.Face;
import com.google.mlkit.vision.face.FaceDetection;
import com.google.mlkit.vision.face.FaceDetector;
import com.google.mlkit.vision.face.FaceDetectorOptions;

import java.util.List;

import timber.log.Timber;

/**
 * Helper class for ML Kit Face Detection
 * Detects faces in images and provides face bounding boxes
 */
public class FaceDetectionHelper {
    
    private final FaceDetector faceDetector;
    
    /**
     * Interface for face detection callbacks
     */
    public interface FaceDetectionCallback {
        void onFaceDetected(List<Face> faces);
        void onFaceDetectionFailed(Exception e);
    }
    
    /**
     * Constructor - Initialize face detector
     */
    public FaceDetectionHelper(Context context) {
        // Configure face detector options
        FaceDetectorOptions options = new FaceDetectorOptions.Builder()
                .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
                .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
                .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
                .setMinFaceSize(0.15f) // Minimum face size (15% of image)
                .enableTracking() // Enable face tracking
                .build();
        
        faceDetector = FaceDetection.getClient(options);
        Timber.d("FaceDetectionHelper initialized");
    }
    
    /**
     * Detect faces in bitmap image
     */
    public void detectFacesInBitmap(@NonNull Bitmap bitmap, @NonNull FaceDetectionCallback callback) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        
        Task<List<Face>> result = faceDetector.process(image)
                .addOnSuccessListener(faces -> {
                    Timber.d("Detected %d faces in bitmap", faces.size());
                    callback.onFaceDetected(faces);
                })
                .addOnFailureListener(e -> {
                    Timber.e(e, "Face detection failed");
                    callback.onFaceDetectionFailed(e);
                });
    }
    
    /**
     * Detect faces in ImageProxy (from CameraX)
     */
    @androidx.camera.core.ExperimentalGetImage
    public void detectFacesInImageProxy(@NonNull ImageProxy imageProxy, @NonNull FaceDetectionCallback callback) {
        InputImage image = InputImage.fromMediaImage(
                imageProxy.getImage(),
                imageProxy.getImageInfo().getRotationDegrees()
        );
        
        faceDetector.process(image)
                .addOnSuccessListener(faces -> {
                    Timber.d("Detected %d faces in frame", faces.size());
                    callback.onFaceDetected(faces);
                })
                .addOnFailureListener(e -> {
                    Timber.e(e, "Face detection failed");
                    callback.onFaceDetectionFailed(e);
                })
                .addOnCompleteListener(task -> imageProxy.close());
    }
    
    /**
     * Check if face is well-positioned for enrollment/recognition
     */
    public boolean isFaceWellPositioned(Face face, int imageWidth, int imageHeight) {
        Rect boundingBox = face.getBoundingBox();
        
        // Check if face is large enough (at least 20% of image width)
        float faceWidth = boundingBox.width();
        float minWidth = imageWidth * 0.20f;
        
        if (faceWidth < minWidth) {
            Timber.d("Face too small: %f < %f", faceWidth, minWidth);
            return false;
        }
        
        // Check if face is centered (within 30% of center)
        float faceCenterX = boundingBox.centerX();
        float imageCenterX = imageWidth / 2f;
        float xOffset = Math.abs(faceCenterX - imageCenterX);
        
        if (xOffset > imageWidth * 0.30f) {
            Timber.d("Face not centered: offset = %f", xOffset);
            return false;
        }
        
        // Check face confidence (if available)
        Float trackingId = face.getTrackingId() != null ? (float) face.getTrackingId() : null;
        if (trackingId == null || trackingId < 0) {
            Timber.d("Face tracking not available");
            // Still allow if other criteria met
        }
        
        Timber.d("Face is well-positioned");
        return true;
    }
    
    /**
     * Detect eye blink for anti-spoofing
     */
    public boolean detectEyeBlink(Face face) {
        Float leftEyeOpenProb = face.getLeftEyeOpenProbability();
        Float rightEyeOpenProb = face.getRightEyeOpenProbability();
        
        if (leftEyeOpenProb == null || rightEyeOpenProb == null) {
            Timber.d("Eye open probability not available");
            return false;
        }
        
        // Eyes are considered closed if probability < 0.3
        boolean leftEyeClosed = leftEyeOpenProb < 0.3f;
        boolean rightEyeClosed = rightEyeOpenProb < 0.3f;
        
        boolean blinkDetected = leftEyeClosed && rightEyeClosed;
        Timber.d("Blink detected: %b (L: %.2f, R: %.2f)", blinkDetected, leftEyeOpenProb, rightEyeOpenProb);
        
        return blinkDetected;
    }
    
    /**
     * Close face detector
     */
    public void close() {
        if (faceDetector != null) {
            faceDetector.close();
            Timber.d("FaceDetector closed");
        }
    }
}
