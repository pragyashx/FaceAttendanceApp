package com.college.faceattendance.utils

import android.content.Context
import android.util.Size
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import timber.log.Timber
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Helper class for CameraX operations
 * Handles camera setup, preview, and image capture
 */
class CameraHelper(private val context: Context) {
    
    private var imageCapture: ImageCapture? = null
    private var imageAnalysis: ImageAnalysis? = null
    private var camera: Camera? = null
    private var cameraProvider: ProcessCameraProvider? = null
    
    private val cameraExecutor: ExecutorService = Executors.newSingleThreadExecutor()
    
    companion object {
        private const val PREVIEW_WIDTH = 1280
        private const val PREVIEW_HEIGHT = 720
    }
    
    /**
     * Start camera with preview and analysis
     */
    fun startCamera(
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        imageAnalyzer: ImageAnalysis.Analyzer,
        onCameraReady: () -> Unit = {}
    ) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        
        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                
                // Setup preview
                val preview = Preview.Builder()
                    .setTargetResolution(Size(PREVIEW_WIDTH, PREVIEW_HEIGHT))
                    .build()
                    .also {
                        it.setSurfaceProvider(previewView.surfaceProvider)
                    }
                
                // Setup image capture
                imageCapture = ImageCapture.Builder()
                    .setTargetResolution(Size(PREVIEW_WIDTH, PREVIEW_HEIGHT))
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build()
                
                // Setup image analysis
                imageAnalysis = ImageAnalysis.Builder()
                    .setTargetResolution(Size(PREVIEW_WIDTH, PREVIEW_HEIGHT))
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor, imageAnalyzer)
                    }
                
                // Select back camera
                val cameraSelector = CameraSelector.DEFAULT_FRONT_CAMERA
                
                // Unbind all use cases before rebinding
                cameraProvider?.unbindAll()
                
                // Bind use cases to camera
                camera = cameraProvider?.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageCapture,
                    imageAnalysis
                )
                
                Timber.d("Camera started successfully")
                onCameraReady()
            } catch (e: Exception) {
                Timber.e(e, "Failed to start camera")
            }
        }, ContextCompat.getMainExecutor(context))
    }
    
    /**
     * Capture image from camera
     */
    fun captureImage(
        onImageCaptured: (ImageProxy) -> Unit,
        onError: (Exception) -> Unit
    ) {
        val imageCapture = imageCapture ?: run {
            Timber.e("ImageCapture not initialized")
            onError(Exception("Camera not ready"))
            return
        }
        
        imageCapture.takePicture(
            cameraExecutor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) {
                    Timber.d("Image captured successfully")
                    onImageCaptured(image)
                }
                
                override fun onError(exception: ImageCaptureException) {
                    Timber.e(exception, "Image capture failed")
                    onError(exception)
                }
            }
        )
    }
    
    /**
     * Enable/disable torch (flashlight)
     */
    fun setTorchEnabled(enabled: Boolean) {
        camera?.cameraControl?.enableTorch(enabled)
        Timber.d("Torch ${if (enabled) "enabled" else "disabled"}")
    }
    
    /**
     * Get camera info
     */
    fun getCameraInfo(): CameraInfo? {
        return camera?.cameraInfo
    }
    
    /**
     * Check if camera has torch
     */
    fun hasTorch(): Boolean {
        return camera?.cameraInfo?.hasFlashUnit() ?: false
    }
    
    /**
     * Focus camera on touch
     */
    fun focusOnTouch(x: Float, y: Float, width: Int, height: Int) {
        val factory = previewView.meteringPointFactory
        val point = factory.createPoint(x, y)
        
        val action = FocusMeteringAction.Builder(point)
            .setAutoCancelDuration(3, java.util.concurrent.TimeUnit.SECONDS)
            .build()
        
        camera?.cameraControl?.startFocusAndMetering(action)
        Timber.d("Focus on touch: ($x, $y)")
    }
    
    private lateinit var previewView: PreviewView
    
    fun setPreviewView(view: PreviewView) {
        previewView = view
    }
    
    /**
     * Stop camera and release resources
     */
    fun stopCamera() {
        cameraProvider?.unbindAll()
        camera = null
        imageCapture = null
        imageAnalysis = null
        Timber.d("Camera stopped")
    }
    
    /**
     * Shutdown executor
     */
    fun shutdown() {
        stopCamera()
        cameraExecutor.shutdown()
        Timber.d("CameraHelper shutdown")
    }
}
