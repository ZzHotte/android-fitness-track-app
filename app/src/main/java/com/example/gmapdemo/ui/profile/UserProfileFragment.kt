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
import androidx.core.content.FileProvider
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import com.bumptech.glide.Glide
import com.example.gmapdemo.LoginActivity
import com.example.gmapdemo.R
import com.example.gmapdemo.bean.User
import com.example.gmapdemo.databinding.FragmentUserProfileBinding
import com.example.gmapdemo.ui.record.TrackDetailActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.storage.FirebaseStorage
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

class UserProfileFragment : Fragment() {

    private var _binding: FragmentUserProfileBinding? = null
    private val binding get() = _binding!!

    private lateinit var firestore: FirebaseFirestore
    private lateinit var storage: FirebaseStorage
    private var imageUri: Uri? = null
    private var currentPhotoPath: String = ""

    private val TAG = "UserProfileFragment"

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
        _binding = FragmentUserProfileBinding.inflate(inflater, container, false)
        return binding.root
    }

    // Execute logout operation
    private fun logout() {
        FirebaseAuth.getInstance().signOut()
        // Clear the user email saved in PrefManager
        // prefManager.clear()
        // Jump back to the login page.
        val intent = Intent(requireContext(), LoginActivity::class.java)
        startActivity(intent)

    }

    // Show logout confirmation dialog
    private fun showLogoutConfirmationDialog() {
        AlertDialog.Builder(requireContext())
            .setTitle("")
            .setMessage("Are you sure you want to log out？")
            .setPositiveButton("Yes,logout") { dialog, _ ->
                // Execute logout operation
                logout()
                dialog.dismiss()
            }
            .setNegativeButton("Cancel") { dialog, _ ->
                // User chooses not to log out
                dialog.dismiss()
            }
            .show()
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

        binding.linearLinkFamilyAccount.setOnClickListener {
            findNavController().navigate(R.id.nav_member,
                null,
                NavOptions.Builder()
                    .setPopUpTo(R.id.nav_profile, false)
                    .setEnterAnim(android.R.anim.slide_in_left)
                    .setExitAnim(android.R.anim.slide_out_right)
                    .setPopEnterAnim(android.R.anim.slide_in_left)
                    .setPopExitAnim(android.R.anim.slide_out_right)
                    .build()
            )

        }


        // Add click event for the logout button.
        binding.linearLogout.setOnClickListener {
            showLogoutConfirmationDialog()
        }

        // Add a Profile click event to jump to the target Fragment.
        binding.linearProfile.setOnClickListener {
            findNavController().navigate(R.id.UserProfileMoreFragment,
                null,
                NavOptions.Builder()
                    .setPopUpTo(R.id.nav_profile, false)
                    .setEnterAnim(android.R.anim.slide_in_left)
                    .setExitAnim(android.R.anim.slide_out_right)
                    .setPopEnterAnim(android.R.anim.slide_in_left)
                    .setPopExitAnim(android.R.anim.slide_out_right)
                    .build()
            )

            //val intent = Intent(requireContext(), UserProfileMoreActivity::class.java)
            //startActivity(intent)
        }

        // Update user profile from FireStore
        //binding.userBirtdate.text = "N/A"
        //binding.userEmail.text =  "12345@google.com"
        //binding.userName.text =  "jack"

        // Update user profile from FireStore
        //binding.userBirtdate.text = "N/A"
        binding.userEmail.text =  "N/A"
        binding.userName.text =  "N/A"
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
                        if (user.avatarUrl.isNotEmpty()) {
                            Glide.with(this)
                                .load(user.avatarUrl)
                                .into(binding.imageViewAvatar)
                        }

                        // Update user profile from Firestore
                        //binding.userBirtdate.text = "N/A"
                        binding.userEmail.text = user.email
                        binding.userName.text = user.name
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

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
