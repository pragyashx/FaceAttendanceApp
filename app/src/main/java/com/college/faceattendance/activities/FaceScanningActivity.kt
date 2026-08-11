package com.college.faceattendance.activities

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Matrix
import android.graphics.Rect
import android.graphics.YuvImage
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.camera.core.*
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityFaceScanningBinding
import com.college.faceattendance.models.Student
import com.college.faceattendance.utils.FaceDetectionHelper
import com.college.faceattendance.utils.FaceRecognitionHelper
import com.college.faceattendance.utils.FirebaseHelper
import com.college.faceattendance.repositories.AttendanceRepository
import com.college.faceattendance.repositories.StudentRepository
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.mlkit.vision.face.Face
import kotlinx.coroutines.*
import timber.log.Timber
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.io.ByteArrayOutputStream

/**
 * Face Scanning Activity for Attendance Marking
 * Scans student face and marks attendance if recognized
 */
class FaceScanningActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFaceScanningBinding
    private lateinit var cameraExecutor: ExecutorService
    private lateinit var faceDetectionHelper: FaceDetectionHelper
    private lateinit var faceRecognitionHelper: FaceRecognitionHelper
    private lateinit var firebaseHelper: FirebaseHelper
    private val attendanceRepository by lazy { AttendanceRepository(this) }
    private val studentRepository by lazy { StudentRepository(this) }

    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var preview: Preview? = null
    private var imageAnalyzer: ImageAnalysis? = null

    private var isProcessing = false
    private var enrolledStudents = mutableListOf<Student>()
    
    private var sessionId: String? = null
    private var courseId: String? = null
    private var subjectId: String? = null
    private var semester: String? = null

    companion object {
        const val EXTRA_SESSION_ID = "session_id"
        const val EXTRA_COURSE_ID = "course_id"
        const val EXTRA_SUBJECT_ID = "subject_id"
        const val EXTRA_SEMESTER = "semester"
    }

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
        binding = ActivityFaceScanningBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Get session data from intent
        sessionId = intent.getStringExtra(EXTRA_SESSION_ID)
        courseId = intent.getStringExtra(EXTRA_COURSE_ID)
        subjectId = intent.getStringExtra(EXTRA_SUBJECT_ID)
        semester = intent.getStringExtra(EXTRA_SEMESTER)

        if (sessionId == null || courseId == null) {
            Toast.makeText(this, "Error: Session data not provided", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Initialize components
        cameraExecutor = Executors.newSingleThreadExecutor()
        faceDetectionHelper = FaceDetectionHelper(this)
        faceRecognitionHelper = FaceRecognitionHelper(this)
        firebaseHelper = FirebaseHelper.getInstance()

        // Setup UI
        setupListeners()
        
        // Load enrolled students
        loadEnrolledStudents()

        // Request camera permission
        if (checkCameraPermission()) {
            startCamera()
        } else {
            requestCameraPermission()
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
            .setMessage("Camera permission is required for face scanning.")
            .setPositiveButton("OK") { _, _ -> finish() }
            .setCancelable(false)
            .show()
    }

    private fun loadEnrolledStudents() {
        showProgress("Loading students...")
        lifecycleScope.launch {
            val result = studentRepository.getEnrolledStudents(courseId.orEmpty(), semester.orEmpty())
            enrolledStudents.clear()
            enrolledStudents.addAll(result.getOrNull().orEmpty())
            hideProgress()
            Timber.i("Loaded ${enrolledStudents.size} enrolled students")
            if (enrolledStudents.isEmpty()) {
                showMessage(
                    result.exceptionOrNull()?.message
                        ?: "No enrolled students found for this course/semester",
                    isError = true
                )
            }
        }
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
        // Preview
        preview = Preview.Builder()
            .build()
            .also {
                it.setSurfaceProvider(binding.cameraPreview.surfaceProvider)
            }

        // Image capture
        imageCapture = ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .setTargetRotation(binding.cameraPreview.display.rotation)
            .build()

        // Image analysis for face detection
        imageAnalyzer = ImageAnalysis.Builder()
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also {
                it.setAnalyzer(cameraExecutor) { imageProxy ->
                    processCameraFrame(imageProxy)
                }
            }

        // Front camera
        val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA

        try {
            cameraProvider.unbindAll()
            camera = cameraProvider.bindToLifecycle(
                this,
                cameraSelector,
                preview,
                imageCapture,
                imageAnalyzer
            )
        } catch (e: Exception) {
            Timber.e(e, "Failed to bind camera")
            Toast.makeText(this, "Failed to bind camera", Toast.LENGTH_SHORT).show()
        }
    }

    @androidx.annotation.OptIn(markerClass = [ExperimentalGetImage::class])
    private fun processCameraFrame(imageProxy: ImageProxy) {
        if (isProcessing) {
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
                        if (!isProcessing) {
                            isProcessing = true
                            captureFaceForRecognition()
                        }
                    }
                }
            }

            override fun onFaceDetectionFailed(e: Exception) {
                Timber.e(e, "Face detection failed")
            }
        })
    }

    private fun captureFaceForRecognition() {
        runOnUiThread {
            showProgress("Analyzing face...")
        }

        imageCapture?.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(imageProxy: ImageProxy) {
                    try {
                        val bitmap = imageProxyToBitmap(imageProxy)
                        recognizeFace(bitmap)
                    } catch (e: Exception) {
                        Timber.e(e, "Failed to process captured image")
                        runOnUiThread {
                            hideProgress()
                            isProcessing = false
                            showMessage("Failed to process face", isError = true)
                        }
                    } finally {
                        imageProxy.close()
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    Timber.e(exception, "Image capture failed")
                    runOnUiThread {
                        hideProgress()
                        isProcessing = false
                        showMessage("Failed to capture image", isError = true)
                    }
                }
            }
        )
    }

    private fun recognizeFace(bitmap: Bitmap) {
        // Detect face in captured image
        faceDetectionHelper.detectFacesInBitmap(bitmap, object :
            FaceDetectionHelper.FaceDetectionCallback {
            override fun onFaceDetected(faces: List<Face>) {
                if (faces.isEmpty()) {
                    runOnUiThread {
                        hideProgress()
                        isProcessing = false
                        showMessage("No face detected. Please try again.", isError = true)
                    }
                    return
                }

                val face = faces[0]
                
                // Extract embedding
                val embedding = faceRecognitionHelper.extractEmbeddingFromFace(bitmap, face)
                if (embedding == null) {
                    runOnUiThread {
                        hideProgress()
                        isProcessing = false
                        showMessage("Failed to extract face features", isError = true)
                    }
                    return
                }

                // Find matching student
                val matchResult = faceRecognitionHelper.findMatch(embedding, enrolledStudents)
                
                runOnUiThread {
                    hideProgress()
                    
                    if (matchResult.isMatch && matchResult.matchedStudent != null) {
                        // Match found - mark attendance
                        markAttendance(matchResult.matchedStudent, matchResult.confidence)
                    } else {
                        isProcessing = false
                        showMessage(
                            "No match found (confidence: ${String.format("%.1f%%", matchResult.confidence * 100)})",
                            isError = true
                        )
                        
                        // Allow retry after 2 seconds
                        binding.root.postDelayed({
                            hideMessage()
                        }, 2000)
                    }
                }
            }

            override fun onFaceDetectionFailed(e: Exception) {
                Timber.e(e, "Face detection failed")
                runOnUiThread {
                    hideProgress()
                    isProcessing = false
                    showMessage("Face detection failed", isError = true)
                }
            }
        })
    }

    private fun markAttendance(student: Student, confidence: Float) {
        showProgress("Marking attendance...")
        lifecycleScope.launch {
            val selectedSubject = subjectId.orEmpty()
            val alreadyMarked = attendanceRepository
                .isStudentMarkedToday(student.studentId, selectedSubject)
                .getOrNull() == true
            if (alreadyMarked) {
                hideProgress()
                isProcessing = false
                showMessage("Attendance is already marked for this subject today", isError = true)
                return@launch
            }

            val result = attendanceRepository.markAttendance(
                student = student,
                sessionId = sessionId.orEmpty(),
                markedBy = firebaseHelper.getCurrentUserId(),
                markedByRole = "teacher",
                faceMatchConfidence = confidence,
                deviceInfo = android.os.Build.MODEL,
                subject = selectedSubject
            )
            if (result.isSuccess) {
                Timber.i("Attendance marked successfully for ${student.studentId}")
                showAttendanceResult(student, confidence, offline = result.getOrThrow().offlineApplied)
            } else {
                hideProgress()
                isProcessing = false
                showMessage(
                    result.exceptionOrNull()?.message ?: "Failed to mark attendance",
                    isError = true
                )
            }
        }
    }

    private fun showAttendanceResult(student: Student, confidence: Float, offline: Boolean) {
        val intent = Intent(this, AttendanceResultActivity::class.java).apply {
            putExtra("student_name", student.fullName)
            putExtra("enrollment_number", student.enrollmentNumber)
            putExtra("course", student.course)
            putExtra("semester", student.semester)
            putExtra("subject", subjectId.orEmpty())
            putExtra("attendance_time", com.college.faceattendance.utils.DateTimeHelper.getCurrentDateTime())
            putExtra("profile_image_url", student.profileImageUrl)
            putExtra("confidence", confidence)
            putExtra("offline", offline)
        }
        startActivity(intent)
        finish()
    }

    private fun showProgress(message: String) {
        binding.scanningProgress.visibility = View.VISIBLE
        binding.progressText.visibility = View.VISIBLE
        binding.progressText.text = message
    }

    private fun hideProgress() {
        binding.scanningProgress.visibility = View.GONE
        binding.progressText.visibility = View.GONE
    }

    private fun showMessage(message: String, isError: Boolean) {
        binding.messageCard.visibility = View.VISIBLE
        binding.messageText.text = message
        binding.messageCard.setCardBackgroundColor(
            ContextCompat.getColor(
                this,
                if (isError) R.color.error_red else R.color.success_green
            )
        )
    }

    private fun hideMessage() {
        binding.messageCard.visibility = View.GONE
    }

    private fun showCancelConfirmDialog() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Cancel Scanning?")
            .setMessage("Do you want to stop face scanning?")
            .setPositiveButton("Yes") { _, _ -> finish() }
            .setNegativeButton("No", null)
            .show()
    }

    @androidx.annotation.OptIn(markerClass = [ExperimentalGetImage::class])
    private fun imageProxyToBitmap(imageProxy: ImageProxy): Bitmap {
        val bytes = if (imageProxy.format == ImageFormat.JPEG) {
            val buffer = imageProxy.planes[0].buffer.duplicate()
            ByteArray(buffer.remaining()).also { buffer.get(it) }
        } else {
            val image = imageProxy.image ?: throw IllegalStateException("Camera image is unavailable")
            val output = ByteArray(image.width * image.height * 3 / 2)
            copyPlane(image.planes[0], output, 0, 1, image.width, image.height)
            copyPlane(
                image.planes[2],
                output,
                image.width * image.height,
                2,
                image.width / 2,
                image.height / 2
            )
            copyPlane(
                image.planes[1],
                output,
                image.width * image.height + 1,
                2,
                image.width / 2,
                image.height / 2
            )
            val yuvImage = YuvImage(output, ImageFormat.NV21, image.width, image.height, null)
            ByteArrayOutputStream().use { stream ->
                check(yuvImage.compressToJpeg(Rect(0, 0, image.width, image.height), 100, stream)) {
                    "Unable to convert camera frame"
                }
                stream.toByteArray()
            }
        }

        val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: throw IllegalStateException("Unable to decode camera frame")
        
        val matrix = Matrix()
        matrix.postRotate(imageProxy.imageInfo.rotationDegrees.toFloat())
        matrix.postScale(-1f, 1f, bitmap.width / 2f, bitmap.height / 2f)
        
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun copyPlane(
        plane: android.media.Image.Plane,
        output: ByteArray,
        outputOffset: Int,
        outputPixelStride: Int,
        width: Int,
        height: Int
    ) {
        val buffer = plane.buffer.duplicate()
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val rowData = ByteArray(rowStride)

        repeat(height) { row ->
            val rowStart = row * rowStride
            val rowLength = minOf(rowStride, buffer.limit() - rowStart)
            buffer.position(rowStart)
            buffer.get(rowData, 0, rowLength)
            repeat(width) { column ->
                val inputIndex = column * pixelStride
                if (inputIndex < rowLength) {
                    val outputIndex = outputOffset + row * width * outputPixelStride + column * outputPixelStride
                    if (outputIndex < output.size) output[outputIndex] = rowData[inputIndex]
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::cameraExecutor.isInitialized) cameraExecutor.shutdown()
        if (::faceDetectionHelper.isInitialized) faceDetectionHelper.close()
        if (::faceRecognitionHelper.isInitialized) faceRecognitionHelper.close()
    }
}
