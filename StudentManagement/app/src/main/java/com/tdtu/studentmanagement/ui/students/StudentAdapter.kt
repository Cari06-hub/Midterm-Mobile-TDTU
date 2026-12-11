package com.tdtu.studentmanagement.ui.students

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.Student
import com.tdtu.studentmanagement.databinding.ItemStudentBinding
import com.tdtu.studentmanagement.util.TextUtil
import com.tdtu.studentmanagement.util.formatGpa

class StudentAdapter(
    private val onClick: (Student) -> Unit
) : ListAdapter<Student, StudentAdapter.VH>(DIFF) {

    class VH(val b: ItemStudentBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        VH(ItemStudentBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val s = getItem(position)
        val b = holder.b
        b.tvInitials.text = TextUtil.initials(s.fullName)
        b.tvName.text = s.fullName
        b.tvMeta.text = listOf(s.studentId, s.className).filter { it.isNotBlank() }.joinToString(" · ")
        b.tvFaculty.text = s.faculty.ifBlank { "—" }
        b.tvGpa.text = formatGpa(s.gpa)
        b.tvGpa.setTextColor(ContextCompat.getColor(b.root.context, gpaColor(s.gpa)))
        b.root.setOnClickListener { onClick(s) }
    }

    companion object {
        fun gpaColor(gpa: Double): Int {
            val ratio = gpa / Student.MAX_GPA
            return when {
                ratio >= 0.8 -> R.color.success
                ratio >= 0.5 -> R.color.primary
                else -> R.color.danger
            }
        }

        private val DIFF = object : DiffUtil.ItemCallback<Student>() {
            override fun areItemsTheSame(a: Student, b: Student) = a.id == b.id
            override fun areContentsTheSame(a: Student, b: Student) = a == b
        }
    }
}