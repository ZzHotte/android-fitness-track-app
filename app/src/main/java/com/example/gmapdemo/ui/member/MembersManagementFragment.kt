package com.example.gmapdemo.ui.member

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.gmapdemo.bean.User
import com.example.gmapdemo.databinding.FragmentMembersManagementBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class MembersManagementFragment : Fragment() {

    private var _binding: FragmentMembersManagementBinding? = null
    private val binding get() = _binding!!

    private lateinit var firestore: FirebaseFirestore
    private lateinit var auth: FirebaseAuth
    private lateinit var membersAdapter: MembersAdapter
    private val membersList = mutableListOf<User>()
    private val REQUEST_CODE_INVITATION_LIST = 1002


    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        _binding = FragmentMembersManagementBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        firestore = FirebaseFirestore.getInstance()
        auth = FirebaseAuth.getInstance()

        membersAdapter = MembersAdapter(membersList, { user ->
            removeMember(user)
        }, { user -> onItemClick(user) })
        binding.recyclerViewMembers.apply {
            layoutManager = LinearLayoutManager(context)
            adapter = membersAdapter
        }

        binding.fabAddMember.setOnClickListener {
            val intent = Intent(requireContext(), AddMemberActivity::class.java)
            startActivity(intent)
        }

        binding.tvInvitationList.setOnClickListener {
            val intent = Intent(requireContext(), InvitationListActivity::class.java)
            startActivityForResult(intent,REQUEST_CODE_INVITATION_LIST)
        }

        binding.buttonBack.setOnClickListener {
            findNavController().navigateUp()
        }

        val nightModeFlags = resources.configuration.uiMode and
                Configuration.UI_MODE_NIGHT_MASK

        val arrowColor = when (nightModeFlags) {
            Configuration.UI_MODE_NIGHT_YES -> ContextCompat.getColor(requireContext(), android.R.color.white)
            Configuration.UI_MODE_NIGHT_NO -> ContextCompat.getColor(requireContext(), android.R.color.black)
            else -> ContextCompat.getColor(requireContext(), android.R.color.black)
        }
        binding.buttonBack.setColorFilter(arrowColor)


        refreshFamilyMembers()


        // [Testing Purpose] Generate mock members
        // generateMockMembers()
    }

    private fun checkForPendingInvitations() {
        val currentUser = auth.currentUser ?: return

        firestore.collection("invitations")
            .whereEqualTo("memberId", currentUser.uid)
            .whereEqualTo("status", "pending")
            .get()
            .addOnSuccessListener { querySnapshot ->
                val pendingInvitationsCount = querySnapshot.size()
                if (pendingInvitationsCount > 0) {
                    binding.tvUnreadInvitations.apply {
                        text = pendingInvitationsCount.toString()
                        visibility = View.VISIBLE
                    }
                } else {
                    binding.tvUnreadInvitations.visibility = View.GONE
                }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Failed to get invitation: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    override fun onResume() {
        super.onResume()
        checkForPendingInvitations()
    }

    private fun refreshFamilyMembers() {
        val currentUser = auth.currentUser
        if (currentUser == null) {
            Toast.makeText(context, "User not logged in", Toast.LENGTH_SHORT).show()
            return
        }

        firestore.collection("users").document(currentUser.uid).get()
            .addOnSuccessListener { userDoc ->
                val familyId = userDoc.getString("familyId") ?: ""
                if (familyId.isEmpty()) {
                    Toast.makeText(context, "You have not joined any families", Toast.LENGTH_SHORT).show()
                    membersList.clear()
                    membersAdapter.notifyDataSetChanged()
                    return@addOnSuccessListener
                }

                firestore.collection("families").document(familyId).get()
                    .addOnSuccessListener { familyDoc ->
                        if (familyDoc.exists()) {
                            val members = familyDoc.get("members") as? List<*>
                            membersList.clear()
                            membersAdapter.notifyDataSetChanged()
                            if (members != null) {
                                for (memberId in members) {
                                    if (memberId is String) {
                                        firestore.collection("users").document(memberId).get()
                                            .addOnSuccessListener { memberDoc ->
                                                val uid = memberDoc.getString("uid") ?: ""
                                                val name = memberDoc.getString("name") ?: "Unknown"
                                                val email = memberDoc.getString("email") ?: "Unknown"
                                                val user = User(uid, name, email)
                                                if (uid != currentUser.uid) {
                                                    membersList.add(user)
                                                    membersAdapter.notifyDataSetChanged()
                                                }
                                            }
                                            .addOnFailureListener { e ->
                                                Toast.makeText(
                                                    context,
                                                    "Failed to get member information: ${e.message}",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                    }
                                }
                            } else {
                                Toast.makeText(context, "Family members list is empty", Toast.LENGTH_SHORT)
                                    .show()
                                membersAdapter.notifyDataSetChanged()
                            }
                        } else {
                            Toast.makeText(context, "Family data not available", Toast.LENGTH_SHORT).show()
                            membersList.clear()
                            membersAdapter.notifyDataSetChanged()
                        }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(
                            context,
                            "Failed to search family members: ${e.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                        Log.e("MembersManagement", "Error fetching family document", e)
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Failed to fetch user information: ${e.message}", Toast.LENGTH_SHORT).show()
            }
    }

    private fun removeMember(user: User) {
        AlertDialog.Builder(requireContext())
            .setTitle("Remove Member")
            .setMessage("Are you sure to remove ${user.name} from the family?")
            .setPositiveButton("Confirm") { dialog, which ->
                proceedToRemoveMember(user)
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun proceedToRemoveMember(user: User) {
        val currentUser = auth.currentUser ?: return

        firestore.collection("users").document(currentUser.uid).get()
            .addOnSuccessListener { userDoc ->
                val familyId = userDoc.getString("familyId") ?: ""
                if (familyId.isEmpty()) {
                    Toast.makeText(context, "You have not joined any families", Toast.LENGTH_SHORT).show()
                    return@addOnSuccessListener
                }

                firestore.collection("families").document(familyId)
                    .update("members", FieldValue.arrayRemove(user.uid))
                    .addOnSuccessListener {
                        firestore.collection("users").document(user.uid)
                            .update("familyId", "")
                            .addOnSuccessListener {
                                Toast.makeText(context, "Member removed from family", Toast.LENGTH_SHORT).show()
                                refreshFamilyMembers()
                            }
                            .addOnFailureListener { e ->
                                Toast.makeText(
                                    context,
                                    "Failed to update member: ${e.message}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(context, "Failed to remove from family: ${e.message}", Toast.LENGTH_SHORT)
                            .show()
                    }
            }
            .addOnFailureListener { e ->
                Toast.makeText(context, "Fail to get current family ID: ${e.message}", Toast.LENGTH_SHORT)
                    .show()
            }
    }

    private fun onItemClick(user: User) {
        val intent = Intent(requireContext(),MemberRecordActivity::class.java)
        intent.putExtra("userId",user.uid);
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_INVITATION_LIST) {
            if (resultCode == Activity.RESULT_OK) {
                val isMemberAdded = data?.getBooleanExtra("isMemberAdded", false) ?: false
                if (isMemberAdded) {
                    refreshFamilyMembers()
                }
            }
        }
    }


    private fun generateMockMembers() {
        // Clear existing list
        membersList.clear()

        // Generate simulated data
        for (i in 1..5) {
            val user = User(
                uid = "user_$i",
                name = "Test User $i",
                email = "testuser$i@example.com"
            )
            membersList.add(user)
        }

        // The adapter data has changed.
        membersAdapter.notifyDataSetChanged()
    }
}