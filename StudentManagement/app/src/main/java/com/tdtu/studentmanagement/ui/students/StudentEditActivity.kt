package com.tdtu.studentmanagement.ui.students

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.lifecycle.lifecycleScope
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.Student
import com.tdtu.studentmanagement.data.StudentRepository
import com.tdtu.studentmanagement.databinding.ActivityStudentEditBinding
import com.tdtu.studentmanagement.ui.BaseActivity
import com.tdtu.studentmanagement.util.DateUtil
import com.tdtu.studentmanagement.util.toast
import com.tdtu.studentmanagement.util.visible
import kotlinx.coroutines.launch

/** Add a new student (no id) or update an existing one. Admin and manager only. */
class StudentEditActivity : BaseActivity() {

    companion object {
        private const val EXTRA_ID = "student_doc_id"

        fun intent(context: Context, docId: String?) =
            Intent(context, StudentEditActivity::class.java).putExtra(EXTRA_ID, docId)
    }

    private lateinit var b: ActivityStudentEditBinding
    private var docId: String? = null
    private var dobIso = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!ensureSession()) return
        if (!Session.canEditStudents) {
            toast("You don't have permission to edit students.")
            finish()
            return
        }

        b = ActivityStudentEditBinding.inflate(layoutInflater)
        setContentView(b.root)
        docId = intent.getStringExtra(EXTRA_ID)
        setupToolbar(b.toolbar, if (docId == null) "Add student" else "Edit student")

        b.ddGender.setSimpleItems(Student.GENDERS.toTypedArray())
        b.tilGpa.hint = "GPA (0 – ${Student.MAX_GPA})"
        b.edtDob.setOnClickListener {
            DateUtil.pickDate(this, dobIso.ifEmpty { "2004-01-01" }) { iso ->
                dobIso = iso
                b.edtDob.setText(DateUtil.isoToDisplay(iso))
                b.tilDob.error = null
            }
        }
        b.btnSave.setOnClickListener { save() }

        docId?.let { load(it) }
    }

    private fun load(id: String) {
        setBusy(true)
        lifecycleScope.launch {
            try {
                val s = StudentRepository.getStudent(id)
                if (s == null) {
                    toast("This student no longer exists.")
                    finish()
                    return@launch
                }
                b.edtStudentId.setText(s.studentId)
                b.edtFullName.setText(s.fullName)
                dobIso = s.dob
                b.edtDob.setText(DateUtil.isoToDisplay(s.dob))
                b.ddGender.setText(s.gender, false)
                b.edtEmail.setText(s.email)
                b.edtPhone.setText(s.phone)
                b.edtClass.setText(s.className)
                b.edtFaculty.setText(s.faculty)
                b.edtGpa.setText(s.gpa.toString())
                b.edtAddress.setText(s.address)
            } catch (e: Exception) {
                toast("Cannot load student: ${e.message}")
            } finally {
                setBusy(false)
            }
        }
    }

    private fun save() {
        listOf(b.tilStudentId, b.tilFullName, b.tilEmail, b.tilPhone, b.tilGpa, b.tilDob).forEach { it.error = null }

        val studentId = b.edtStudentId.text.toString().trim()
        val fullName = b.edtFullName.text.toString().trim().replace(Regex("\\s+"), " ")
        val email = b.edtEmail.text.toString().trim()
        val phone = b.edtPhone.text.toString().trim()
        val gpaText = b.edtGpa.text.toString().trim().replace(',', '.')
        val gpa = if (gpaText.isEmpty()) 0.0 else gpaText.toDoubleOrNull()

        var valid = true
        if (studentId.isEmpty()) { b.tilStudentId.error = "Student ID is required"; valid = false }
        if (fullName.isEmpty()) { b.tilFullName.error = "Full name is required"; valid = false }
        if (email.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.error = "Invalid email"; valid = false
        }
        if (phone.isNotEmpty() && !phone.matches(Regex("^\\+?[0-9]{9,12}$"))) {
            b.tilPhone.error = "Phone must contain 9–12 digits"; valid = false
        }
        if (gpa == null || gpa < 0 || gpa > Student.MAX_GPA) {
            b.tilGpa.error = "GPA must be between 0 and ${Student.MAX_GPA}"; valid = false
        }
        if (dobIso.isNotEmpty() && dobIso > DateUtil.todayIso()) {
            b.tilDob.error = "Date of birth cannot be in the future"; valid = false
        }
        if (!valid) return

        val student = Student(
            studentId = studentId,
            fullName = fullName,
            dob = dobIso,
            gender = b.ddGender.text.toString(),
            email = email,
            phone = phone,
            className = b.edtClass.text.toString().trim(),
            faculty = b.edtFaculty.text.toString().trim(),
            gpa = gpa ?: 0.0,
            address = b.edtAddress.text.toString().trim()
        )

        setBusy(true)
        lifecycleScope.launch {
            try {
                if (StudentRepository.isStudentIdTaken(studentId, docId)) {
                    b.tilStudentId.error = "This Student ID already exists"
                    return@launch
                }
                val id = docId
                if (id == null) {
                    StudentRepository.addStudent(student)
                    toast("Student added")
                } else {
                    StudentRepository.updateStudent(id, student)
                    toast("Student updated")
                }
                finish()
            } catch (e: Exception) {
                toast("Save failed: ${e.message}")
            } finally {
                setBusy(false)
            }
        }
    }

    private fun setBusy(busy: Boolean) {
        b.progress.visible(busy)
        b.btnSave.isEnabled = !busy
    }
}