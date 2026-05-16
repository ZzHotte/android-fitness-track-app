package com.example.gmapdemo.ui.member;

import android.os.Bundle
import android.util.Log
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.gmapdemo.databinding.ActivityConfirmJoinFamilyBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class ConfirmJoinFamilyActivity : AppCompatActivity() {

    private lateinit var binding: ActivityConfirmJoinFamilyBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var familyId: String
    private lateinit var inviterName: String

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityConfirmJoinFamilyBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true)
            actionBar.title = "Confirm Join Family"
        }

        // Initialize Firebase
        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        val invitationId = intent.getStringExtra("INVITATION_ID") ?: ""

        loadInvitationDetails(invitationId)

        binding.buttonConfirm.setOnClickListener {
            confirmJoinFamily(invitationId)
        }

        binding.buttonDecline.setOnClickListener {
            declineJoinFamily(invitationId)
        }
    }

    private fun loadInvitationDetails(invitationId: String) {
        firestore.collection("invitations").document(invitationId)
            .get()
            .addOnSuccessListener { document ->
                if (document.exists()) {
                    val inviterId = document.getString("inviterId") ?: ""
                    familyId = document.getString("familyId") ?: ""

                    firestore.collection("users").document(inviterId)
                        .get()
                        .addOnSuccessListener { userDocument ->
                            if (userDocument.exists()) {
                                inviterName = userDocument.getString("name") ?: "Unknown User"
                                binding.textViewInvitationFrom.text = "Invite Forom: $inviterName"
                            } else {
                                binding.textViewInvitationFrom.text = "Invite from: Unknown User"
                            }
                        }
                } else {
                    Toast.makeText(this, "Invitation not exist", Toast.LENGTH_SHORT).show()
                    finish()
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to get invitation: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun confirmJoinFamily(invitationId: String) {
        val currentUserId = auth.currentUser?.uid

        if (currentUserId != null) {
            firestore.collection("families").document(familyId)
                .update("members", FieldValue.arrayUnion(currentUserId))
                .addOnSuccessListener {
                    // Update the current user's familyId
                    firestore.collection("users").document(currentUserId)
                        .update("familyId", familyId)
                        .addOnSuccessListener {
                            // Update the status of the invitation
                            updateInvitationStatus(invitationId)
                            Toast.makeText(this, "Join family success", Toast.LENGTH_SHORT).show()
                            setResult(RESULT_OK)
                            finish()
                        }
                        .addOnFailureListener { e ->
                            Toast.makeText(this, "Failed to update family ID: ${e.message}", Toast.LENGTH_SHORT).show()
                        }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to add member: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } else {
            Toast.makeText(this, "Current user did not login", Toast.LENGTH_SHORT).show()
        }

    }

    private fun updateInvitationStatus(invitationId: String) {
        // Update the invitations table, changing the invitation status to processed.
        firestore.collection("invitations").document(invitationId)
            .update("status", "accepted")
            .addOnSuccessListener {
            }
            .addOnFailureListener { e ->
                Log.e("ConfirmJoinFamily", "Failed to update invitation status: ${e.message}")
            }
    }

    private fun declineJoinFamily(invitationId: String) {
        // Update the invitations table, changing the invitation status to declined.
        firestore.collection("invitations").document(invitationId)
            .update("status", "declined")
            .addOnSuccessListener {
                Toast.makeText(this, "Declined", Toast.LENGTH_SHORT).show()
                setResult(RESULT_CANCELED)
                finish()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Failed to decline invitation: ${e.message}", Toast.LENGTH_SHORT).show()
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