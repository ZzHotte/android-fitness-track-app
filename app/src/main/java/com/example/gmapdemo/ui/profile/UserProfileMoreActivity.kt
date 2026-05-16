package com.example.gmapdemo.ui.profile

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import android.view.MenuItem
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import com.bumptech.glide.Glide
import com.example.gmapdemo.LoginActivity
import com.example.gmapdemo.R
import com.example.gmapdemo.bean.User

import com.example.gmapdemo.databinding.FragmentUserProfileBinding
import com.example.gmapdemo.databinding.FragmentUserProfileMoreBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class UserProfileMoreActivity : AppCompatActivity() {

    private lateinit var binding: FragmentUserProfileMoreBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var imageUri: Uri? = null
    private var currentPhotoPath: String = ""
    private val TAG = "UserProfileMoreActivity"

    // ActivityResultLauncher for selecting an image
    private val selectImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            imageUri = it
            binding.imageViewAvatar.setImageURI(it)
        }
    }

    // ActivityResultLauncher for taking a photo
    private val takePictureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            // Image has been saved to the specified path
            imageUri?.let {
                Glide.with(this)
                    .load(it)
                    .into(binding.imageViewAvatar)
            }
        }
    }

    // Handle ActionBar back button click event
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {  // Check if it's the back button
                finish()  // Close current Activity and return
                true
            }

            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = FragmentUserProfileMoreBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        // Set up ActionBar and enable back button
        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true)  // Show back button
            actionBar.title = "Profile"  // Set title
        }


        // Load the current user's profile
        loadUserProfile()

        // Set click events
        binding.buttonChangeAvatar.setOnClickListener {
            showImagePickerOptions()
        }

        binding.buttonUpdateProfile.setOnClickListener {
            saveUserProfile()
        }
    }

    private fun showImagePickerOptions() {
        // Provide options for selecting an image: take a photo or select from the gallery
        val options = arrayOf("Take a photo", "Select from gallery")
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Choose Avatar Source")
        builder.setItems(options) { dialog, which ->
            when (which) {
                0 -> { // Take a photo
                    dispatchTakePictureIntent()
                }
                1 -> { // Select from gallery
                    selectImageFromGallery()
                }
            }
        }
        builder.show()
    }

    private fun selectImageFromGallery() {
        selectImageLauncher.launch("image/*")
    }

    private fun dispatchTakePictureIntent() {
        val takePictureIntent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        // Ensure that there's a camera app to handle the intent
        if (takePictureIntent.resolveActivity(packageManager) != null) {
            // Create a file to save the photo
            var photoFile: File? = null
            try {
                photoFile = createImageFile()
            } catch (ex: IOException) {
                // An error occurred while creating the file
                Toast.makeText(this, "Failed to create image file", Toast.LENGTH_SHORT).show()
            }

            // If the file was successfully created
            if (photoFile != null) {
                val photoURI: Uri = FileProvider.getUriForFile(
                    this,
                    "$packageName.fileprovider",
                    photoFile
                )
                imageUri = photoURI
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
                takePictureLauncher.launch(takePictureIntent)
            }
        } else {
            Toast.makeText(this, "No camera app available", Toast.LENGTH_SHORT).show()
        }
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        // Create a unique file name
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val storageDir: File? = getExternalFilesDir(Environment.DIRECTORY_PICTURES)
        return File.createTempFile(
            "JPEG_${timeStamp}_", /* Prefix */
            ".jpg", /* Suffix */
            storageDir /* Directory */
        ).apply {
            // Save the path for later use
            currentPhotoPath = absolutePath
        }
    }

    private fun loadUserProfile() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = currentUser.uid

        firestore.collection("users").document(userId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val userProfile = document.toObject(User::class.java)
                    userProfile?.let { user ->
                        binding.editTextName.setText(user.name)
                        binding.editTextEmail.setText(user.email)
                        binding.editTextAddress.setText(user.address)
                        binding.editTextMobileNumber.setText(user.phone)
                        if (user.avatarUrl.isNotEmpty()) {
                            Glide.with(this)
                                .load(user.avatarUrl)
                                .into(binding.imageViewAvatar)
                        }
                    }
                } else {
                    Toast.makeText(this, "User profile not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Failed to load user profile: ${exception.message}", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Error loading user profile", exception)
            }
    }

    private fun saveUserProfile() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = currentUser.uid

        val name = binding.editTextName.text.toString().trim()
        val email = binding.editTextEmail.text.toString().trim()
        val phone = binding.editTextMobileNumber.text.toString().trim()
        val address = binding.editTextAddress.text.toString().trim()

        val userProfile: MutableMap<String, Any?> = mutableMapOf(
            "name" to name,
            "email" to email,
            "phone" to phone,
            "address" to address
        )

        // If a new avatar is selected, upload it to Firebase Storage
        if (imageUri != null) {
            val storageRef = storage.reference.child("avatars/$userId/${UUID.randomUUID()}.jpg")
            storageRef.putFile(imageUri!!)
                .addOnSuccessListener {
                    // Get the download URL
                    storageRef.downloadUrl.addOnSuccessListener { uri ->
                        userProfile["avatarUrl"] = uri.toString()
                        // Save data to Firestore
                        saveDataToFirestore(userId, userProfile)
                    }
                }
                .addOnFailureListener { exception ->
                    Toast.makeText(this, "Failed to upload avatar: ${exception.message}", Toast.LENGTH_SHORT).show()
                    Log.e(TAG, "Error uploading avatar", exception)
                }
        } else {
            // If no new avatar is selected, directly save the data
            saveDataToFirestore(userId, userProfile)
        }
    }

    private fun saveDataToFirestore(userId: String, userProfile: MutableMap<String, Any?>) {
        firestore.collection("users").document(userId)
            .set(userProfile, SetOptions.merge())
            .addOnSuccessListener {
                Toast.makeText(this, "Profile saved successfully", Toast.LENGTH_SHORT).show()
                // Add logic to handle navigation back to profile screen if needed
            }
            .addOnFailureListener { exception ->
                Toast.makeText(this, "Failed to save profile: ${exception.message}", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Error saving user profile", exception)
            }
    }
}
