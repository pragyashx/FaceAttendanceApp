package com.college.faceattendance.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.graphics.Rect;

import androidx.annotation.NonNull;

import com.college.faceattendance.models.Student;
import com.google.mlkit.vision.face.Face;

import java.util.ArrayList;
import java.util.List;

import timber.log.Timber;

/**
 * Helper class for face recognition operations
 * Combines face detection with FaceNet model for recognition
 */
public class FaceRecognitionHelper {
    
    private final Context context;
    private final FaceNetModel faceNetModel;
    private final float recognitionThreshold;
    
    /**
     * Face match result
     */
    public static class MatchResult {
        public final Student matchedStudent;
        public final float confidence;
        public final boolean isMatch;
        
        public MatchResult(Student matchedStudent, float confidence, boolean isMatch) {
            this.matchedStudent = matchedStudent;
            this.confidence = confidence;
            this.isMatch = isMatch;
        }
    }
    
    /**
     * Constructor
     */
    public FaceRecognitionHelper(@NonNull Context context) {
        this(context, Constants.FACE_RECOGNITION_THRESHOLD);
    }
    
    /**
     * Constructor with custom threshold
     */
    public FaceRecognitionHelper(@NonNull Context context, float threshold) {
        this.context = context;
        this.recognitionThreshold = threshold;
        this.faceNetModel = new FaceNetModel(context);
        
        Timber.d("FaceRecognitionHelper initialized with threshold: %.2f", threshold);
    }
    
    /**
     * Crop face from bitmap using bounding box
     */
    public Bitmap cropFace(@NonNull Bitmap bitmap, @NonNull Face face) {
        try {
            Rect boundingBox = face.getBoundingBox();
            
            // Add padding (10% on each side)
            int padding = (int) (boundingBox.width() * 0.1);
            int left = Math.max(0, boundingBox.left - padding);
            int top = Math.max(0, boundingBox.top - padding);
            int right = Math.min(bitmap.getWidth(), boundingBox.right + padding);
            int bottom = Math.min(bitmap.getHeight(), boundingBox.bottom + padding);
            
            int width = right - left;
            int height = bottom - top;
            
            if (width <= 0 || height <= 0) {
                Timber.e("Invalid crop dimensions: width=%d, height=%d", width, height);
                return null;
            }
            
            Bitmap croppedFace = Bitmap.createBitmap(bitmap, left, top, width, height);
            
            // Resize to square (FaceNet expects square input)
            int size = Math.min(width, height);
            Bitmap squareFace = Bitmap.createScaledBitmap(croppedFace, size, size, true);
            
            Timber.d("Face cropped successfully: %dx%d", size, size);
            return squareFace;
        } catch (Exception e) {
            Timber.e(e, "Failed to crop face");
            return null;
        }
    }
    
    /**
     * Extract face embedding from cropped face image
     */
    public float[] extractEmbedding(@NonNull Bitmap faceBitmap) {
        try {
            return faceNetModel.extractEmbedding(faceBitmap);
        } catch (Exception e) {
            Timber.e(e, "Failed to extract embedding");
            return null;
        }
    }
    
    /**
     * Extract face embedding from detected face in bitmap
     */
    public float[] extractEmbeddingFromFace(@NonNull Bitmap bitmap, @NonNull Face face) {
        Bitmap croppedFace = cropFace(bitmap, face);
        if (croppedFace == null) {
            return null;
        }
        
        return extractEmbedding(croppedFace);
    }
    
    /**
     * Calculate similarity between two embeddings
     */
    public float calculateSimilarity(@NonNull float[] embedding1, @NonNull float[] embedding2) {
        return faceNetModel.calculateSimilarity(embedding1, embedding2);
    }
    
    /**
     * Find matching student from a list of enrolled students
     */
    public MatchResult findMatch(@NonNull float[] faceEmbedding, @NonNull List<Student> enrolledStudents) {
        Student bestMatch = null;
        float highestSimilarity = 0f;
        
        for (Student student : enrolledStudents) {
            if (!student.getFaceEnrolled()) {
                continue; // Skip students without enrolled faces
            }
            
            List<Float> studentEmbeddings = student.getFaceEmbeddings();
            if (studentEmbeddings == null || studentEmbeddings.isEmpty()) {
                Timber.w("Student %s has no embeddings", student.getFullName());
                continue;
            }
            
            // Convert List<Float> to float[]
            float[] storedEmbedding = convertListToArray(studentEmbeddings);
            if (storedEmbedding.length != faceEmbedding.length) {
                Timber.w("Skipping student %s because embedding size is invalid", student.getFullName());
                continue;
            }
            
            // Calculate similarity
            float similarity;
            try {
                similarity = calculateSimilarity(faceEmbedding, storedEmbedding);
            } catch (IllegalArgumentException e) {
                Timber.w(e, "Skipping malformed embedding for student %s", student.getFullName());
                continue;
            }
            
            Timber.d("Student: %s, Similarity: %.4f", student.getFullName(), similarity);
            
            if (similarity > highestSimilarity) {
                highestSimilarity = similarity;
                bestMatch = student;
            }
        }
        
        boolean isMatch = highestSimilarity >= recognitionThreshold;
        
        if (isMatch) {
            Timber.i("Match found! Student: %s, Confidence: %.2f%%", 
                    bestMatch.getFullName(), highestSimilarity * 100);
        } else {
            Timber.w("No match found. Best similarity: %.4f (threshold: %.4f)", 
                    highestSimilarity, recognitionThreshold);
        }
        
        return new MatchResult(bestMatch, highestSimilarity, isMatch);
    }
    
    /**
     * Average multiple face embeddings
     */
    public float[] averageEmbeddings(@NonNull List<float[]> embeddings) {
        if (embeddings.isEmpty()) return null;
        return FaceEmbeddingMath.INSTANCE.average(embeddings);
    }
    
    /**
     * Convert List<Float> to float[]
     */
    private float[] convertListToArray(@NonNull List<Float> list) {
        float[] array = new float[list.size()];
        for (int i = 0; i < list.size(); i++) {
            array[i] = list.get(i);
        }
        return array;
    }
    
    /**
     * Convert float[] to List<Float>
     */
    public List<Float> convertArrayToList(@NonNull float[] array) {
        List<Float> list = new ArrayList<>();
        for (float value : array) {
            list.add(value);
        }
        return list;
    }
    
    /**
     * Rotate bitmap by angle
     */
    public Bitmap rotateBitmap(@NonNull Bitmap bitmap, float angle) {
        Matrix matrix = new Matrix();
        matrix.postRotate(angle);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }
    
    /**
     * Close and release resources
     */
    public void close() {
        if (faceNetModel != null) {
            faceNetModel.close();
        }
        Timber.d("FaceRecognitionHelper closed");
    }
}
