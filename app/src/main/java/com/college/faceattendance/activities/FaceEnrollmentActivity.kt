package com.college.faceattendance.activities

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityFaceEnrollmentBinding
import com.college.faceattendance.utils.FaceDetectionHelper
import com.college.faceattendance.utils.FaceRecognitionHelper
import com.college.faceattendance.utils.FirebaseHelper
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.mlkit.vision.face.Face
import timber.log.Timber
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Face Enrollment Activity
 * Captures 5 face images from different angles for student enrollment
 */
class FaceEnrollmentActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFaceEnrollmentBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var faceDetectionHelper: FaceDetectionHelper
    private lateinit var faceRecognitionHelper: FaceRecognitionHelper
    private lateinit var firebaseHelper: FirebaseHelper

    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var preview: Preview? = null
    private var imageAnalyzer: ImageAnalysis? = null

    private val capturedFaces = mutableListOf<Bitmap>()
    private val capturedEmbeddings = mutableListOf<FloatArray>()
    private var isProcessing = false
    private var faceDetected = false

    private var studentId: String? = null
    private val maxCaptures = 5

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
    }

    // Camera permission launcher
    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            startCamera()
        } else {
            showPermissionDeniedDialog()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityFaceEnrollmentBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get student ID from intent
        studentId = intent.getStringExtra(EXTRA_STUDENT_ID)
        if (studentId == null) {
            Toast.makeText(this, "Error: Student ID not provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Initialize components
        cameraExecutor = Executors.newSingleThreadExecutor()
        faceDetectionHelper = FaceDetectionHelper(this)
        faceRecognitionHelper = FaceRecognitionHelper(this)
        firebaseHelper = FirebaseHelper.getInstance()

        // Setup UI
        setupToolbar()
        setupListeners()
        updateProgress()

        // Request camera permission
        if (checkCameraPermission()) {
            startCamera()
        } else {
            requestCameraPermission()
        }
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.setDisplayShowHomeEnabled(true)
        binding.toolbar.setNavigationOnClickListener {
            onBackPressed()
        }
    }

    private fun setupListeners() {
        binding.btnCancel.setOnClickListener {
            showCancelConfirmDialog()
        }
    }

    private fun checkCameraPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun requestCameraPermission() {
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun showPermissionDeniedDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Camera Permission Required")
            .setMessage("Camera permission is required for face enrollment. Please grant permission in settings.")
            .setPositiveButton("OK") { _, _ ->
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                bindCameraUseCases(cameraProvider)
            } catch (e: Exception) {
                Timber.e(e, "Failed to start camera")
                Toast.makeText(this, "Failed to start camera", Toast.LENGTH_SHORT).show()
                finish()
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun bindCameraUseCases(cameraProvider: ProcessCameraProvider) {
        // Preview use case
        preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(binding.cameraPreview.surfaceProvider)
            }

        // Image capture use case
        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(binding.cameraPreview.display.rotation)
            .build()

        // Image analysis use case for face detection
        imageAnalyzer = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also {
                it.setAnalyzer(cameraExecutor) { imageProxy ->
                    processCameraFrame(imageProxy)
                }
            }

        // Select front camera
        val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

        try {
            // Unbind all use cases before rebinding
            cameraProvider.unbindAll()

            // Bind use cases to camera
            camera = cameraProvider.bindToLifecycle(
                this,
                cameraSelector,
                preview,
                imageCapture,
                imageAnalyzer
            )

        } catch (e: Exception) {
            Timber.e(e, "Failed to bind camera use cases")
            Toast.makeText(this, "Failed to bind camera", Toast.LENGTH_SHORT).show()
        }
    }

    @androidx.annotation.OptIn(markerClass = [ExperimentalGetImage::class])
    private fun processCameraFrame(imageProxy: ImageProxy) {
        if (isProcessing || capturedFaces.size >= maxCaptures) {
            imageProxy.close()
            return
        }

        faceDetectionHelper.detectFacesInImageProxy(imageProxy, object :
            FaceDetectionHelper.FaceDetectionCallback {
            override fun onFaceDetected(faces: List<Face>) {
                if (faces.isNotEmpty()) {
                    val face = faces[0]
                    val imageWidth = imageProxy.width
                    val imageHeight = imageProxy.height

                    if (faceDetectionHelper.isFaceWellPositioned(face, imageWidth, imageHeight)) {
                        runOnUiThread {
                            showFaceDetectionIndicator(true)
                            faceDetected = true

                            // Auto-capture after short delay if face is centered
                            if (!isProcessing) {
                                binding.cameraPreview.postDelayed({
                                    if (faceDetected && !isProcessing) {
                                        captureFaceImage()
                                    }
                                }, 500)
                            }
                        }
                    } else {
                        runOnUiThread {
                            showFaceDetectionIndicator(false)
                            faceDetected = false
                        }
                    }
                } else {
                    runOnUiThread {
                        showFaceDetectionIndicator(false)
                        faceDetected = false
                    }
                }
            }

            override fun onFaceDetectionFailed(e: Exception) {
                Timber.e(e, "Face detection failed")
                runOnUiThread {
                    showFaceDetectionIndicator(false)
                    faceDetected = false
                }
            }
        })
    }

    private fun showFaceDetectionIndicator(detected: Boolean) {
        binding.faceDetectionIndicator.visibility = if (detected) View.VISIBLE else View.INVISIBLE
        
        if (detected) {
            binding.instructionText.text = "Hold still..."
            binding.instructionText.setTextColor(ContextCompat.getColor(this, R.color.success_green))
        } else {
            binding.instructionText.text = getString(R.string.face_enrollment_instruction)
            binding.instructionText.setTextColor(ContextCompat.getColor(this, R.color.text_secondary))
        }
    }

    private fun captureFaceImage() {
        if (isProcessing || capturedFaces.size >= maxCaptures) {
            return
        }

        isProcessing = true
        showLoading(true, "Capturing face...")

        imageCapture?.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(imageProxy: ImageProxy) {
                    try {
                        // Convert ImageProxy to Bitmap
                        val bitmap = imageProxyToBitmap(imageProxy)
                        
                        // Process captured face
                        processCapturedFace(bitmap)
                        
                    } catch (e: Exception) {
                        Timber.e(e, "Failed to process captured image")
                        runOnUiThread {
                            showLoading(false)
                            isProcessing = false
                            Toast.makeText(
                                this@FaceEnrollmentActivity,
                                "Failed to capture face",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    } finally {
                        imageProxy.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Timber.e(exception, "Image capture failed")
                    runOnUiThread {
                        showLoading(false)
                        isProcessing = false
                        Toast.makeText(
                            this@FaceEnrollmentActivity,
                            "Failed to capture image",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        )
    }

    private fun processCapturedFace(bitmap: Bitmap) {
        try {
            // Detect face in captured image
            faceDetectionHelper.detectFacesInBitmap(bitmap, object :
                FaceDetectionHelper.FaceDetectionCallback {
                override fun onFaceDetected(faces: List<Face>) {
                    if (faces.isEmpty()) {
                        runOnUiThread {
                            showLoading(false)
                            isProcessing = false
                            Toast.makeText(
                                this@FaceEnrollmentActivity,
                                "No face detected",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return
                    }

                    val face = faces[0]
                    
                    // Crop face from bitmap
                    val croppedFace = faceRecognitionHelper.cropFace(bitmap, face)
                    if (croppedFace == null) {
                        runOnUiThread {
                            showLoading(false)
                            isProcessing = false
                            Toast.makeText(
                                this@FaceEnrollmentActivity,
                                "Failed to crop face",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return
                    }

                    // Extract embedding
                    val embedding = faceRecognitionHelper.extractEmbedding(croppedFace)
                    if (embedding == null) {
                        runOnUiThread {
                            showLoading(false)
                            isProcessing = false
                            Toast.makeText(
                                this@FaceEnrollmentActivity,
                                "Failed to extract face features",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        return
                    }

                    // Add to captured faces
                    capturedFaces.add(croppedFace)
                    capturedEmbeddings.add(embedding)

                    runOnUiThread {
                        showLoading(false)
                        isProcessing = false
                        updateProgress()
                        
                        // Play success sound/vibration (optional)
                        
                        // Check if enrollment complete
                        if (capturedFaces.size >= maxCaptures) {
                            completeEnrollment()
                        }
                    }
                }

                override fun onFaceDetectionFailed(e: Exception) {
                    Timber.e(e, "Face detection failed on captured image")
                    runOnUiThread {
                        showLoading(false)
                        isProcessing = false
                        Toast.makeText(
                            this@FaceEnrollmentActivity,
                            "Face detection failed",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            })

        } catch (e: Exception) {
            Timber.e(e, "Failed to process face")
            runOnUiThread {
                showLoading(false)
                isProcessing = false
                Toast.makeText(this, "Failed to process face", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun updateProgress() {
        val progress = capturedFaces.size
        binding.progressText.text = getString(R.string.face_enrollment_progress, progress)
        binding.progressBar.progress = (progress * 100) / maxCaptures
    }

    private fun completeEnrollment() {
        showLoading(true, "Saving face data...")

        // Average all embeddings
        val averagedEmbedding = faceRecognitionHelper.averageEmbeddings(capturedEmbeddings)
        
        if (averagedEmbedding == null) {
            showLoading(false)
            Toast.makeText(this, "Failed to process face embeddings", Toast.LENGTH_SHORT).show()
            return
        }

        // Upload face images and save embeddings to Firebase
        studentId?.let { id ->
            firebaseHelper.saveFaceEnrollment(
                id,
                capturedFaces,
                faceRecognitionHelper.convertArrayToList(averagedEmbedding)
            ) { success, error ->
                runOnUiThread {
                    showLoading(false)
                    
                    if (success) {
                        showEnrollmentSuccessDialog()
                    } else {
                        Toast.makeText(
                            this,
                            "Failed to save face data: ${error ?: "Unknown error"}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
        }
    }

    private fun showEnrollmentSuccessDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Success!")
            .setMessage(getString(R.string.face_enrollment_complete))
            .setPositiveButton("OK") { _, _ ->
                setResult(RESULT_OK)
                finish()
            }
            .setCancelable(false)
            .show()
    }

    private fun showCancelConfirmDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Cancel Enrollment?")
            .setMessage("Face enrollment is not complete. Do you want to cancel?")
            .setPositiveButton("Yes") { _, _ ->
                setResult(RESULT_CANCELED)
                finish()
            }
            .setNegativeButton("No", null)
            .show()
    }

    private fun showLoading(show: Boolean, message: String? = null) {
        binding.loadingOverlay.visibility = if (show) View.VISIBLE else View.GONE
        message?.let {
            binding.loadingText.text = it
        }
    }

    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        val buffer = imageProxy.planes[0].buffer
        val bytes = ByteArray(buffer.remaining())
        buffer.get(bytes)
        
        val bitmap = android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        
        // Rotate bitmap if needed (front camera is usually mirrored)
        val matrix = Matrix()
        matrix.postRotate(imageProxy.imageInfo.rotationDegrees.toFloat())
        matrix.postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f) // Mirror for front camera
        
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
        faceDetectionHelper.close()
        faceRecognitionHelper.close()
    }

    override fun onBackPressed() {
        if (capturedFaces.size > 0 && capturedFaces.size < maxCaptures) {
            showCancelConfirmDialog()
        } else {
            super.onBackPressed()
        }
    }
}
