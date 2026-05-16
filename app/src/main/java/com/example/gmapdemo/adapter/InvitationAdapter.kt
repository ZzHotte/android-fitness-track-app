package com.example.gmapdemo.ui.member

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.gmapdemo.databinding.ItemInvitationBinding
import com.google.firebase.firestore.FirebaseFirestore

class InvitationAdapter(
    private val onInvitationClick: (String) -> Unit
) : RecyclerView.Adapter<InvitationAdapter.InvitationViewHolder>() {

    private var invitations: List<Pair<String, String>> = emptyList()  // List of (invitationId, inviterId)

    fun submitList(list: List<Pair<String, String>>) {
        invitations = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InvitationViewHolder {
        val binding = ItemInvitationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return InvitationViewHolder(binding)
    }

    override fun onBindViewHolder(holder: InvitationViewHolder, position: Int) {
        val (invitationId, inviterId) = invitations[position]
        holder.bind(invitationId, inviterId)
    }

    override fun getItemCount(): Int = invitations.size

    inner class InvitationViewHolder(private val binding: ItemInvitationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(invitationId: String, inviterId: String) {
            // Obtain the inviter's information.
            FirebaseFirestore.getInstance().collection("users").document(inviterId)
                .get()
                .addOnSuccessListener { document ->
                    val inviterName = document.getString("name") ?: "Unknown User"
                    binding.textViewInviterName.text = "Invite from: $inviterName"
                }


            if (true) {
                // Directly set the TextView content using the inviter ID from the simulated data.
                binding.textViewInviterName.text = "Invite from: $inviterId"
            }

            // Click event
            binding.root.setOnClickListener {
                onInvitationClick(invitationId)
            }
        }
    }
}