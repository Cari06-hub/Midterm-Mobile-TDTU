package com.tdtu.studentmanagement.ui.students

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.Certificate
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.Student
import com.tdtu.studentmanagement.data.StudentRepository
import com.tdtu.studentmanagement.data.UserRepository
import com.tdtu.studentmanagement.data.UserStatus
import com.tdtu.studentmanagement.databinding.ActivityStudentDetailBinding
import com.tdtu.studentmanagement.databinding.ItemInfoRowBinding
import com.tdtu.studentmanagement.ui.BaseActivity
import com.tdtu.studentmanagement.util.CertificateIO
import com.tdtu.studentmanagement.util.DateUtil
import com.tdtu.studentmanagement.util.FileFormat
import com.tdtu.studentmanagement.util.FileIO
import com.tdtu.studentmanagement.util.TextUtil
import com.tdtu.studentmanagement.util.formatGpa
import com.tdtu.studentmanagement.util.toast
import com.tdtu.studentmanagement.util.visible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Full student information + certificate management (view / add / edit / delete / import / export). */
class StudentDetailActivity : BaseActivity() {

    companion object {
        private const val EXTRA_ID = "student_doc_id"

        fun intent(context: Context, docId: String) =
            Intent(context, StudentDetailActivity::class.java).putExtra(EXTRA_ID, docId)
    }

    private lateinit var b: ActivityStudentDetailBinding
    private lateinit var docId: String
    private var student: Student? = null
    private var certificates: List<Certificate> = emptyList()
    private var deletedByMe = false

    private var studentListener: ListenerRegistration? = null
    private var certListener: ListenerRegistration? = null
    private var userListener: ListenerRegistration? = null

    private val canEdit get() = Session.canEditStudents
    private var shownCanEdit = false

    private val certAdapter by lazy {
        CertificateAdapter(canEdit, onEdit = { editCertificate(it) }, onDelete = { confirmDeleteCertificate(it) })
    }

    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { importCertificates(it) } }
    private val exportCsvLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument(FileFormat.CSV.mime)) { uri ->
            uri?.let { exportCertificates(it, FileFormat.CSV) }
        }
    private val exportXlsxLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument(FileFormat.XLSX.mime)) { uri ->
            uri?.let { exportCertificates(it, FileFormat.XLSX) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!ensureSession()) return
        val id = intent.getStringExtra(EXTRA_ID)
        if (id == null) {
            finish()
            return
        }
        docId = id

        b = ActivityStudentDetailBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupToolbar(b.toolbar, "Student details")

        b.rvCertificates.layoutManager = LinearLayoutManager(this)
        b.rvCertificates.adapter = certAdapter
        shownCanEdit = canEdit
        b.btnAddCert.visible(canEdit)
        b.btnAddCert.setOnClickListener { addCertificate() }

        // Realtime: if the admin changes this user's role while the screen is open, show or hide
        // the edit buttons immediately. (Locked or deleted accounts are signed out by MainActivity.)
        Session.currentUser?.uid?.let { uid ->
            userListener = UserRepository.listenUser(uid, { u ->
                if (u != null && u.status == UserStatus.NORMAL) {
                    Session.currentUser = u
                    refreshPermissions()
                }
            }, { /* the listener stops when signed out */ })
        }

        // Realtime: changes made on another device appear here immediately.
        studentListener = StudentRepository.listenStudent(docId, { s ->
            if (s == null) {
                if (!deletedByMe) toast("This student has been deleted.")
                finish()
            } else {
                student = s
                bind(s)
            }
        }, { e -> toast("Cannot load student: ${e.message}") })

        certListener = StudentRepository.listenCertificates(docId, { list ->
            certificates = list
            certAdapter.submitList(list)
            b.tvCertCount.text = "Certificates (${list.size})"
            b.tvCertEmpty.visible(list.isEmpty())
        }, { e -> toast("Cannot load certificates: ${e.message}") })
    }

    private fun bind(s: Student) {
        supportActionBar?.title = s.fullName
        b.tvInitials.text = TextUtil.initials(s.fullName)
        b.tvName.text = s.fullName
        b.tvSubtitle.text = listOf(s.studentId, s.className).filter { it.isNotBlank() }.joinToString(" · ")
        b.tvGpaBig.text = formatGpa(s.gpa)

        b.infoContainer.removeAllViews()
        addInfo("Student ID", s.studentId)
        addInfo("Full name", s.fullName)
        addInfo("Date of birth", DateUtil.isoToDisplay(s.dob))
        addInfo("Gender", s.gender)
        addInfo("Email", s.email)
        addInfo("Phone", s.phone)
        addInfo("Class", s.className)
        addInfo("Faculty", s.faculty)
        addInfo("GPA", "${formatGpa(s.gpa)} / ${Student.MAX_GPA}")
        addInfo("Address", s.address)
        addInfo("Created", DateUtil.formatTimestamp(s.createdAt))
        addInfo("Last updated", DateUtil.formatTimestamp(s.updatedAt))
    }

    private fun addInfo(label: String, value: String) {
        val row = ItemInfoRowBinding.inflate(layoutInflater, b.infoContainer, true)
        row.tvLabel.text = label
        row.tvValue.text = value.ifBlank { "—" }
    }

    /** Updates the menu, the add button and the certificate buttons to the current role. */
    private fun refreshPermissions() {
        val editable = canEdit
        if (editable == shownCanEdit) return
        shownCanEdit = editable
        b.btnAddCert.visible(editable)
        certAdapter.canEdit = editable
        invalidateOptionsMenu()
    }

    // ------------------------------------------------------------------ menu

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.menu_student_detail, menu)
        for (i in 0 until menu.size()) menu.getItem(i).isVisible = canEdit
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean = when (item.itemId) {
        R.id.action_edit -> { startActivity(StudentEditActivity.intent(this, docId)); true }
        R.id.action_delete -> { confirmDeleteStudent(); true }
        R.id.action_import_cert -> { importLauncher.launch(FileIO.IMPORT_MIME_TYPES); true }
        R.id.action_export_cert -> { chooseExportFormat(); true }
        else -> super.onOptionsItemSelected(item)
    }

    private fun confirmDeleteStudent() {
        val s = student ?: return
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete student")
            .setMessage("Delete ${s.fullName} (${s.studentId})?\nAll ${certificates.size} certificate(s) will also be deleted.")
            .setPositiveButton("Delete") { _, _ ->
                deletedByMe = true
                lifecycleScope.launch {
                    try {
                        StudentRepository.deleteStudent(docId)
                        toast("Student deleted")
                    } catch (e: Exception) {
                        deletedByMe = false
                        toast("Delete failed: ${e.message}")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ------------------------------------------------------------------ certificates

    private fun addCertificate() {
        CertificateDialog.show(this, null) { cert ->
            lifecycleScope.launch {
                try {
                    StudentRepository.addCertificate(docId, cert)
                    toast("Certificate added")
                } catch (e: Exception) {
                    toast("Save failed: ${e.message}")
                }
            }
        }
    }

    private fun editCertificate(existing: Certificate) {
        CertificateDialog.show(this, existing) { cert ->
            lifecycleScope.launch {
                try {
                    StudentRepository.updateCertificate(docId, cert)
                    toast("Certificate updated")
                } catch (e: Exception) {
                    toast("Save failed: ${e.message}")
                }
            }
        }
    }

    private fun confirmDeleteCertificate(cert: Certificate) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Delete certificate")
            .setMessage("Delete \"${cert.name}\"?")
            .setPositiveButton("Delete") { _, _ ->
                lifecycleScope.launch {
                    try {
                        StudentRepository.deleteCertificate(docId, cert.id)
                        toast("Certificate deleted")
                    } catch (e: Exception) {
                        toast("Delete failed: ${e.message}")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun chooseExportFormat() {
        if (certificates.isEmpty()) {
            toast("This student has no certificates to export.")
            return
        }
        val formats = FileFormat.entries
        MaterialAlertDialogBuilder(this)
            .setTitle("Export ${certificates.size} certificates as")
            .setItems(formats.map { it.label }.toTypedArray()) { _, which ->
                val format = formats[which]
                val prefix = "certificates_" + (student?.studentId?.ifBlank { null } ?: "student")
                val name = FileIO.fileName(prefix, format)
                when (format) {
                    FileFormat.CSV -> exportCsvLauncher.launch(name)
                    FileFormat.XLSX -> exportXlsxLauncher.launch(name)
                }
            }
            .show()
    }

    private fun exportCertificates(uri: Uri, format: FileFormat) {
        val rows = CertificateIO.toRows(certificates)
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    FileIO.writeRows(applicationContext, uri, format, "Certificates", rows)
                }
                toast("Exported ${rows.size - 1} certificates")
            } catch (e: Exception) {
                showResult("Export failed", e.message ?: e.toString())
            }
        }
    }

    private fun importCertificates(uri: Uri) {
        lifecycleScope.launch {
            try {
                val rows = withContext(Dispatchers.IO) { FileIO.readRows(applicationContext, uri) }
                val parsed = CertificateIO.fromRows(rows)
                if (parsed.items.isEmpty()) {
                    showResult("Import failed", parsed.warnings.joinToString("\n").ifEmpty { "No valid rows found." })
                    return@launch
                }
                val count = StudentRepository.importCertificates(docId, parsed.items)
                val message = buildString {
                    append("Imported $count certificate(s) for ${student?.fullName.orEmpty()}.")
                    if (parsed.warnings.isNotEmpty()) {
                        append("\n\nWarnings (${parsed.warnings.size}):\n")
                        append(parsed.warnings.take(15).joinToString("\n"))
                    }
                }
                showResult("Import completed", message)
            } catch (e: Exception) {
                showResult("Import failed", e.message ?: e.toString())
            }
        }
    }

    private fun showResult(title: String, message: String) {
        if (isFinishing) return
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onDestroy() {
        studentListener?.remove()
        certListener?.remove()
        userListener?.remove()
        super.onDestroy()
    }
}