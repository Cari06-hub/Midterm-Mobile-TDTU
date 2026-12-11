package com.tdtu.studentmanagement.ui.students

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.Certificate
import com.tdtu.studentmanagement.databinding.ItemCertificateBinding
import com.tdtu.studentmanagement.util.DateUtil
import com.tdtu.studentmanagement.util.visible

class CertificateAdapter(
    canEdit: Boolean,
    private val onEdit: (Certificate) -> Unit,
    private val onDelete: (Certificate) -> Unit
) : ListAdapter<Certificate, CertificateAdapter.VH>(DIFF) {

    /** Shows or hides the edit/delete buttons; changes when the admin changes the user's role. */
    var canEdit: Boolean = canEdit
        set(value) {
            if (field == value) return
            field = value
            notifyItemRangeChanged(0, itemCount)
        }

    class VH(val b: ItemCertificateBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemCertificateBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val c = getItem(position)
        val b = holder.b
        val ctx = b.root.context

        b.tvName.text = c.name
        b.tvIssuer.text = c.issuer.ifBlank { "Unknown issuer" }
        b.tvDates.text = buildString {
            append("Issued: ").append(DateUtil.isoToDisplay(c.issueDate).ifEmpty { "—" })
            append("   Expires: ").append(DateUtil.isoToDisplay(c.expiryDate).ifEmpty { "No expiry" })
        }

        b.tvResult.visible(c.result.isNotBlank())
        b.tvResult.text = c.result

        val expired = c.expiryDate.isNotBlank() && c.expiryDate < DateUtil.todayIso()
        b.tvStatus.text = if (expired) "Expired" else "Valid"
        b.tvStatus.backgroundTintList = ColorStateList.valueOf(
            ContextCompat.getColor(ctx, if (expired) R.color.danger else R.color.success)
        )

        b.btnEdit.visible(canEdit)
        b.btnDelete.visible(canEdit)
        b.btnEdit.setOnClickListener { onEdit(c) }
        b.btnDelete.setOnClickListener { onDelete(c) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<Certificate>() {
            override fun areItemsTheSame(a: Certificate, b: Certificate) = a.id == b.id
            override fun areContentsTheSame(a: Certificate, b: Certificate) = a == b
        }
    }
}