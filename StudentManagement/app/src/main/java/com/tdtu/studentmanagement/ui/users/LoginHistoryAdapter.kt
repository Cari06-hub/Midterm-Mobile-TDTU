package com.tdtu.studentmanagement.ui.users

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.LoginRecord
import com.tdtu.studentmanagement.databinding.ItemLoginBinding
import com.tdtu.studentmanagement.util.DateUtil

class LoginHistoryAdapter : ListAdapter<LoginRecord, LoginHistoryAdapter.VH>(DIFF) {

    class VH(val b: ItemLoginBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemLoginBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val r = getItem(position)
        val b = holder.b
        val color = ContextCompat.getColor(b.root.context, if (r.success) R.color.success else R.color.danger)
        b.viewDot.backgroundTintList = ColorStateList.valueOf(color)
        b.tvTime.text = DateUtil.formatTimestamp(r.time)
        b.tvDevice.text = r.device.ifBlank { "Unknown device" }
        b.tvNote.text = r.note
        b.tvNote.setTextColor(color)
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<LoginRecord>() {
            override fun areItemsTheSame(a: LoginRecord, b: LoginRecord) = a.id == b.id
            override fun areContentsTheSame(a: LoginRecord, b: LoginRecord) = a == b
        }
    }
}