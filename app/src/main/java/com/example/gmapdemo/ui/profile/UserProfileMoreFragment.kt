package com.example.gmapdemo.ui.profile

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.util.Log
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast

import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.navigation.fragment.findNavController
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

class UserProfileMoreFragment : Fragment() {
    private var _binding: FragmentUserProfileMoreBinding? = null
    private val binding get() = _binding!!
    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var imageUri: Uri? = null
    private var currentPhotoPath: String = ""
    private val TAG = "UserProfileMoreFragment"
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

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentUserProfileMoreBinding.inflate(inflater, container, false)
        return binding.root
    }


    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        firestore = FirebaseFirestore.getInstance()
        storage = FirebaseStorage.getInstance()

        // Load the current user's profile
        loadUserProfile()

        // Set click events
        binding.buttonChangeAvatar.setOnClickListener {
            showImagePickerOptions()
        }

        binding.buttonUpdateProfile.setOnClickListener {
            saveUserProfile()
        }

        binding.buttonBack.setOnClickListener {
            findNavController().navigateUp()
        }

    }

    private fun showImagePickerOptions() {
        // Provide options for selecting an image: take a photo or select from the gallery
        val options = arrayOf("Take a photo", "Select from gallery")
        val builder = android.app.AlertDialog.Builder(requireContext())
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
        if (takePictureIntent.resolveActivity(requireContext().packageManager) != null) {
            // Create a file to save the photo
            var photoFile: File? = null
            try {
                photoFile = createImageFile()
            } catch (ex: IOException) {
                // An error occurred while creating the file
                Toast.makeText(requireContext(), "Failed to create image file", Toast.LENGTH_SHORT).show()
            }

            // If the file was successfully created
            if (photoFile != null) {
                val photoURI: Uri = FileProvider.getUriForFile(
                    requireContext(),
                    "${requireContext().packageName}.fileprovider",
                    photoFile
                )
                imageUri = photoURI
                takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, photoURI)
                takePictureLauncher.launch(takePictureIntent)
            }
        } else {
            Toast.makeText(requireContext(), "No camera app available", Toast.LENGTH_SHORT).show()
        }
    }

    @Throws(IOException::class)
    private fun createImageFile(): File {
        // Create a unique file name
        val timeStamp: String = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val storageDir: File? = requireContext().getExternalFilesDir(Environment.DIRECTORY_PICTURES)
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
            Toast.makeText(requireContext(), "User not logged in", Toast.LENGTH_SHORT).show()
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
                    Toast.makeText(requireContext(), "User profile not found", Toast.LENGTH_SHORT).show()
                }
            }
            .addOnFailureListener { exception ->
                Toast.makeText(requireContext(), "Failed to load user profile: ${exception.message}", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Error loading user profile", exception)
            }
    }

    private fun saveUserProfile() {
        val currentUser = FirebaseAuth.getInstance().currentUser
        if (currentUser == null) {
            Toast.makeText(requireContext(), "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        val userId = currentUser.uid

        val name = binding.editTextName.text.toString().trim()
        val phone = binding.editTextMobileNumber.text.toString().trim()
        val email = binding.editTextEmail.text.toString().trim()
        val address = binding.editTextAddress.text.toString().trim()


        val userProfile: MutableMap<String, Any?> = mutableMapOf(
            "name" to name,
            "phone" to phone,
            "email" to email,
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
                    Toast.makeText(requireContext(), "Failed to upload avatar: ${exception.message}", Toast.LENGTH_SHORT).show()
                    Log.e(TAG, "Error uploading avatar", exception)
                    findNavController().navigate(R.id.nav_profile) // 使用目标 Fragment 的 ID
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
                Toast.makeText(requireContext(), "Profile saved successfully", Toast.LENGTH_SHORT).show()

                findNavController().navigate(R.id.nav_profile) // 使用目标 Fragment 的 ID

            }
            .addOnFailureListener { exception ->
                Toast.makeText(requireContext(), "Failed to save profile: ${exception.message}", Toast.LENGTH_SHORT).show()
                Log.e(TAG, "Error saving user profile", exception)
                findNavController().navigate(R.id.nav_profile) // 使用目标 Fragment 的 ID
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
