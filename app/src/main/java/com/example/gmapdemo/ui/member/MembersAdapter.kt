package com.example.gmapdemo.ui.member;

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.example.gmapdemo.bean.User
import com.example.gmapdemo.databinding.ItemMemberBinding

class MembersAdapter(
    private val members: List<User>,
    private val onRemoveClick: (User) -> Unit,
    private val onItemClick: (User) -> Unit
) : RecyclerView.Adapter<MembersAdapter.MemberViewHolder>() {

    inner class MemberViewHolder(private val binding: ItemMemberBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(user: User) {
            binding.textViewMemberName.text = user.name
            binding.textViewMemberEmail.text = user.email

            binding.buttonRemoveMember.setOnClickListener {
                onRemoveClick(user)
            }
            binding.root.setOnClickListener{
                onItemClick(user)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val binding = ItemMemberBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MemberViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        holder.bind(members[position])
    }

    override fun getItemCount(): Int = members.size
}