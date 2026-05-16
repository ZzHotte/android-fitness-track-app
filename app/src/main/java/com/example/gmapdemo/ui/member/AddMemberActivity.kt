package com.example.gmapdemo.ui.member

import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.gmapdemo.databinding.ActivityAddMemberBinding
import com.example.gmapdemo.utils.PrefManager
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class AddMemberActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAddMemberBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityAddMemberBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true)
            actionBar.title = "Add Member"
        }

        // Initialize Firebase
        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        binding.buttonAddMember.setOnClickListener {
            addMember()
        }
    }

    private fun addMember() {
        val memberEmail = binding.editTextMemberEmail.text.toString().trim()

        if (memberEmail.isEmpty()) {
            binding.editTextMemberEmail.error = "Email is required"
            binding.editTextMemberEmail.requestFocus()
            return
        }

        if (!Patterns.EMAIL_ADDRESS.matcher(memberEmail).matches()) {
            binding.editTextMemberEmail.error = "Please enter a valid email"
            binding.editTextMemberEmail.requestFocus()
            return
        }

        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        if (memberEmail == PrefManager.getInstance(this).getUserEmail()){
            Toast.makeText(this, "Cannot invite self", Toast.LENGTH_SHORT).show()
            return
        }

        firestore.collection("users")
            .whereEqualTo("email", memberEmail)
            .get()
            .addOnSuccessListener { documents ->
                if (documents.isEmpty) {
                    binding.textViewResult.text = "User not registered"
                    return@addOnSuccessListener
                }

                val memberDoc = documents.documents[0]
                val memberId = memberDoc.id

                checkOrCreateFamily(currentUser.uid, memberId)
            }
            .addOnFailureListener { e ->
                binding.textViewResult.text = "Query Failed: ${e.message}"
            }
    }

    private fun checkOrCreateFamily(inviterId: String, memberId: String) {
        // Check if the invitee is already in a family, if not, create a new family
        firestore.collection("users").document(inviterId)
            .get()
            .addOnSuccessListener { document ->
                val currentFamilyId = document.getString("familyId") ?: ""

                if (currentFamilyId.isEmpty()) {
                    createNewFamily(inviterId, memberId)
                } else {
                    sendInvitation(inviterId, memberId, currentFamilyId)
                }
            }
            .addOnFailureListener { e ->
                binding.textViewResult.text = "Get invitee's family information failed: ${e.message}"
            }
    }

    private fun createNewFamily(inviterId: String, memberId: String) {
        val familyData = hashMapOf(
            "familyName" to "family${System.currentTimeMillis()}",
            "members" to listOf(inviterId)
        )

        firestore.collection("families")
            .add(familyData)
            .addOnSuccessListener { familyDoc ->
                val newFamilyId = familyDoc.id

                // Update the inviter's familyId
                firestore.collection("users").document(inviterId)
                    .update("familyId", newFamilyId)
                    .addOnSuccessListener {
                        sendInvitation(inviterId, memberId, newFamilyId)
                    }
                    .addOnFailureListener { e ->
                        binding.textViewResult.text = "Failed to update family: ${e.message}"
                    }
            }
            .addOnFailureListener { e ->
                binding.textViewResult.text = "Failed to create new family: ${e.message}"
            }
    }

    private fun sendInvitation(inviterId: String, memberId: String, familyId: String) {
        val invitationData = hashMapOf(
            "inviterId" to inviterId,
            "memberId" to memberId,
            "familyId" to familyId,
            "status" to "pending"
        )

        firestore.collection("invitations")
            .add(invitationData)
            .addOnSuccessListener {
                binding.textViewResult.text = "Invitation sent"
                Toast.makeText(this, "Invitation sent", Toast.LENGTH_SHORT).show()
                finish() // Close the current Activity
            }
            .addOnFailureListener { e ->
                binding.textViewResult.text = "Failed to send invitation: ${e.message}"
            }
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            android.R.id.home -> {
                finish()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}