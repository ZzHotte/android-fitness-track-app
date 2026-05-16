package com.example.gmapdemo.ui.member

import android.content.Intent
import android.os.Bundle
import android.view.MenuItem
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gmapdemo.databinding.ActivityInvitationListBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class InvitationListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInvitationListBinding
    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var invitationAdapter: InvitationAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInvitationListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set up the ActionBar and enable the back button.
        val actionBar = supportActionBar
        if (actionBar != null) {
            actionBar.setDisplayHomeAsUpEnabled(true)  // Show return button
            actionBar.title = "Invitation List"  // Set Title
        }

        // Initialize Firebase
        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        setupRecyclerView()
        loadInvitations()

        // [Testing Purpose] Simulate and generate invitation data
        // generateMockInvitations()
    }

    private fun generateMockInvitations() {
        // Simulated invitation data
        val mockInvitationList = listOf(
            "invitation_1" to "inviter_1",
            "invitation_2" to "inviter_2",
            "invitation_3" to "inviter_3",
            "invitation_4" to "inviter_4",
            "invitation_5" to "inviter_5"
        )

        // Hide 'No invitations available' text and update the adapter.
        binding.textViewNoInvitations.visibility = View.GONE
        invitationAdapter.submitList(mockInvitationList)
    }

    companion object {
        const val REQUEST_CODE_CONFIRM_JOIN = 1001
    }

    private fun setupRecyclerView() {
        binding.recyclerViewInvitations.layoutManager = LinearLayoutManager(this)
        invitationAdapter = InvitationAdapter { invitationId ->
            // After clicking invite, enter the confirmation page.
            val intent = Intent(this, ConfirmJoinFamilyActivity::class.java)
            intent.putExtra("INVITATION_ID", invitationId)
            startActivityForResult(intent,REQUEST_CODE_CONFIRM_JOIN)
        }
        binding.recyclerViewInvitations.adapter = invitationAdapter
    }

    private fun loadInvitations() {
        invitationAdapter.submitList(emptyList())
        val currentUserId = auth.currentUser?.uid

        if (currentUserId != null) {
            firestore.collection("invitations")
                .whereEqualTo("memberId", currentUserId)  // Query all invitations sent to the current user.
                .whereEqualTo("status", "pending")        // Only show pending invitations.
                .get()
                .addOnSuccessListener { documents ->
                    if (documents.isEmpty) {
                        // If there are no invitations, display 'No invitations available' text.
                        binding.textViewNoInvitations.visibility = View.VISIBLE
                    } else {
                        binding.textViewNoInvitations.visibility = View.GONE
                        val invitationList = documents.map {
                            it.id to (it.getString("inviterId") ?: "Unknown")  // Provide default value "Unknown" if inviterId is null.
                        }
                        invitationAdapter.submitList(invitationList)
                    }
                }
                .addOnFailureListener { e ->
                    Toast.makeText(this, "Failed to load invitation: ${e.message}", Toast.LENGTH_SHORT).show()
                }
        } else {
            Toast.makeText(this, "User not logged in", Toast.LENGTH_SHORT).show()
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

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_CONFIRM_JOIN) {
            if (resultCode == RESULT_OK || resultCode == RESULT_CANCELED) {
                // If the user makes a choice, close the current page.
                val resultIntent = Intent()
                resultIntent.putExtra("isMemberAdded", resultCode == RESULT_OK)
                setResult(RESULT_OK, resultIntent)
                finish()
            }
        }
    }


}