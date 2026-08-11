package com.college.faceattendance.activities

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.bumptech.glide.Glide
import com.college.faceattendance.R
import com.college.faceattendance.databinding.ActivityEditProfileBinding
import com.college.faceattendance.utils.Constants
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber
import java.io.File

/**
 * Activity for editing user profile
 * Allows users to update name, email, phone, and profile photo
 */
class EditProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEditProfileBinding
    private val firestore = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()
    private val auth = FirebaseAuth.getInstance()
    
    private var currentPhotoUri: Uri? = null
    private var selectedPhotoUri: Uri? = null
    private var userId: String? = null

    // Activity result launcher for gallery
    private val galleryLauncher = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri?.let {
            selectedPhotoUri = it
            Glide.with(this)
                .load(it)
                .placeholder(R.drawable.ic_person)
                .into(binding.ivProfilePhoto)
        }
    }

    // Activity result launcher for camera
    private val cameraLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            currentPhotoUri?.let { uri ->
                selectedPhotoUri = uri
                Glide.with(this)
                    .load(uri)
                    .placeholder(R.drawable.ic_person)
                    .into(binding.ivProfilePhoto)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEditProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupListeners()
        loadUserProfile()
    }

    private fun setupToolbar() {
        supportActionBar?.apply {
            title = "Edit Profile"
            setDisplayHomeAsUpEnabled(true)
        }
    }

    private fun setupListeners() {
        binding.btnChangePhoto.setOnClickListener {
            showPhotoOptionsDialog()
        }

        binding.btnSaveProfile.setOnClickListener {
            saveProfileChanges()
        }
    }

    /**
     * Load current user profile data
     */
    private fun loadUserProfile() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not authenticated", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        userId = currentUser.uid
        showLoading(true)

        lifecycleScope.launch {
            try {
                val userDoc = firestore.collection("users")
                    .document(userId!!)
                    .get()
                    .await()

                if (userDoc.exists()) {
                    val name = userDoc.getString("name") ?: ""
                    val email = userDoc.getString("email") ?: ""
                    val phone = userDoc.getString("phoneNumber")
                        ?: userDoc.getString("phone")
                        ?: ""
                    val photoUrl = userDoc.getString("profileImageUrl")
                        ?: userDoc.getString("photoUrl")
                        ?: ""

                    binding.etFullName.setText(name)
                    binding.etEmail.setText(email)
                    binding.etPhone.setText(phone)

                    if (photoUrl.isNotEmpty()) {
                        Glide.with(this@EditProfileActivity)
                            .load(photoUrl)
                            .placeholder(R.drawable.ic_person)
                            .into(binding.ivProfilePhoto)
                    }
                } else {
                    Toast.makeText(this@EditProfileActivity, "User profile not found", Toast.LENGTH_SHORT).show()
                }

                showLoading(false)
            } catch (e: Exception) {
                Timber.e(e, "Failed to load user profile")
                Toast.makeText(this@EditProfileActivity, "Failed to load profile: ${e.message}", Toast.LENGTH_SHORT).show()
                showLoading(false)
            }
        }
    }

    /**
     * Show dialog to select photo source (camera or gallery)
     */
    private fun showPhotoOptionsDialog() {
        val options = arrayOf("Take Photo", "Choose from Gallery", "Cancel")
        AlertDialog.Builder(this)
            .setTitle("Change Profile Photo")
            .setItems(options) { dialog, which ->
                when (which) {
                    0 -> checkCameraPermissionAndTakePhoto()
                    1 -> openGallery()
                    2 -> dialog.dismiss()
                }
            }
            .show()
    }

    /**
     * Check camera permission and take photo
     */
    private fun checkCameraPermissionAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) 
            == PackageManager.PERMISSION_GRANTED) {
            takePhoto()
        } else {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                CAMERA_PERMISSION_CODE
            )
        }
    }

    /**
     * Open camera to take photo
     */
    private fun takePhoto() {
        try {
            val photoFile = File.createTempFile(
                "profile_${System.currentTimeMillis()}",
                ".jpg",
                cacheDir
            )

            currentPhotoUri = FileProvider.getUriForFile(
                this,
                "${packageName}.fileprovider",
                photoFile
            )

            val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply {
                putExtra(MediaStore.EXTRA_OUTPUT, currentPhotoUri)
            }

            cameraLauncher.launch(intent)
        } catch (e: Exception) {
            Timber.e(e, "Failed to take photo")
            Toast.makeText(this, "Failed to open camera", Toast.LENGTH_SHORT).show()
        }
    }

    /**
     * Open gallery to select photo
     */
    private fun openGallery() {
        galleryLauncher.launch("image/*")
    }

    /**
     * Save profile changes
     */
    private fun saveProfileChanges() {
        val name = binding.etFullName.text.toString().trim()
        val email = binding.etEmail.text.toString().trim()
        val phone = binding.etPhone.text.toString().trim()

        // Validate inputs
        if (name.isEmpty()) {
            binding.tilFullName.error = "Name is required"
            return
        }

        if (email.isEmpty()) {
            binding.tilEmail.error = "Email is required"
            return
        }

        if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            binding.tilEmail.error = "Invalid email format"
            return
        }

        showLoading(true)

        lifecycleScope.launch {
            try {
                // Upload new photo if selected
                var photoUrl: String? = null
                if (selectedPhotoUri != null) {
                    photoUrl = uploadProfilePhoto(selectedPhotoUri!!)
                }

                // Update the Auth email before persisting the canonical profile fields.
                val currentUser = auth.currentUser
                if (currentUser?.email != email) {
                    currentUser?.updateEmail(email)?.await()
                }

                val updates = mutableMapOf<String, Any>(
                    "name" to name,
                    "email" to email,
                    "phoneNumber" to phone
                )

                if (photoUrl != null) {
                    updates["profileImageUrl"] = photoUrl
                }

                firestore.collection("users")
                    .document(userId!!)
                    .set(updates, com.google.firebase.firestore.SetOptions.merge())
                    .await()

                getSharedPreferences(Constants.PREF_NAME, MODE_PRIVATE)
                    .edit()
                    .putString(Constants.PREF_USER_NAME, name)
                    .apply()

                Toast.makeText(this@EditProfileActivity, "Profile updated successfully", Toast.LENGTH_SHORT).show()
                showLoading(false)
                finish()
            } catch (e: Exception) {
                Timber.e(e, "Failed to save profile")
                Toast.makeText(this@EditProfileActivity, "Failed to save profile: ${e.message}", Toast.LENGTH_SHORT).show()
                showLoading(false)
            }
        }
    }

    /**
     * Upload profile photo to Firebase Storage
     */
    private suspend fun uploadProfilePhoto(uri: Uri): String {
        return try {
            val storageRef = storage.reference
                .child(Constants.STORAGE_PROFILE_IMAGES)
                .child(userId ?: throw IllegalStateException("User is not authenticated"))
                .child("${System.currentTimeMillis()}.jpg")

            val uploadTask = storageRef.putFile(uri).await()
            val downloadUrl = storageRef.downloadUrl.await()
            
            downloadUrl.toString()
        } catch (e: Exception) {
            Timber.e(e, "Failed to upload photo")
            throw e
        }
    }

    /**
     * Show/hide loading indicator
     */
    private fun showLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSaveProfile.isEnabled = !loading
        binding.btnChangePhoto.isEnabled = !loading
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == CAMERA_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                takePhoto()
            } else {
                Toast.makeText(this, "Camera permission is required", Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    companion object {
        private const val CAMERA_PERMISSION_CODE = 1001
    }
}
