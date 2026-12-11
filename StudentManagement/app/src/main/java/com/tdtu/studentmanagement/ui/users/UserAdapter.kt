package com.tdtu.studentmanagement.ui.users

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.tdtu.studentmanagement.data.AppUser
import com.tdtu.studentmanagement.data.Roles
import com.tdtu.studentmanagement.databinding.ItemUserBinding
import com.tdtu.studentmanagement.util.ImageUtil
import com.tdtu.studentmanagement.util.showRole
import com.tdtu.studentmanagement.util.showStatus
import com.tdtu.studentmanagement.util.visible

class UserAdapter(
    private val onClick: (AppUser) -> Unit,
    private val onHistory: (AppUser) -> Unit,
    private val onDelete: (AppUser) -> Unit
) : ListAdapter<AppUser, UserAdapter.VH>(DIFF) {

    class VH(val b: ItemUserBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemUserBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val u = getItem(position)
        val b = holder.b
        ImageUtil.loadAvatar(b.imgAvatar, u.avatarBase64)
        b.tvName.text = u.name.ifBlank { "(no name)" }
        b.tvEmail.text = u.email
        b.tvDetail.text = listOfNotNull(
            if (u.age > 0) "${u.age} years old" else null,
            u.phone.ifBlank { null }
        ).joinToString(" · ")
        b.tvRole.showRole(u.role)
        b.tvStatus.showStatus(u.status)

        b.btnDelete.visible(u.role != Roles.ADMIN) // admin accounts cannot be deleted
        b.root.setOnClickListener { onClick(u) }
        b.btnHistory.setOnClickListener { onHistory(u) }
        b.btnDelete.setOnClickListener { onDelete(u) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AppUser>() {
            override fun areItemsTheSame(a: AppUser, b: AppUser) = a.uid == b.uid
            override fun areContentsTheSame(a: AppUser, b: AppUser) = a == b
        }
    }
}