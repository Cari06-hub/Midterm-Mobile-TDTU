package com.tdtu.studentmanagement.ui.students
import com.tdtu.studentmanagement.util.TextUtil

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.MenuProvider
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.SortOption
import com.tdtu.studentmanagement.data.Student
import com.tdtu.studentmanagement.data.StudentFilter
import com.tdtu.studentmanagement.data.StudentRepository
import com.tdtu.studentmanagement.databinding.DialogFilterBinding
import com.tdtu.studentmanagement.databinding.FragmentStudentsBinding
import com.tdtu.studentmanagement.util.FileFormat
import com.tdtu.studentmanagement.util.FileIO
import com.tdtu.studentmanagement.util.StudentIO
import com.tdtu.studentmanagement.util.toast
import com.tdtu.studentmanagement.util.visible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Student list: realtime list, search, multi-criteria filter, sort, import and export. */
class StudentsFragment : Fragment() {

    private var _b: FragmentStudentsBinding? = null
    private val b get() = _b!!

    private val adapter = StudentAdapter { s ->
        startActivity(StudentDetailActivity.intent(requireContext(), s.id))
    }
    private var listener: ListenerRegistration? = null
    private var allStudents: List<Student> = emptyList()
    private var shownStudents: List<Student> = emptyList()
    private var sort = SortOption.NAME_ASC
    private var filter = StudentFilter()

    // System file pickers (Storage Access Framework): no storage permission is needed.
    private val importLauncher =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> uri?.let { importFrom(it) } }
    private val exportCsvLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument(FileFormat.CSV.mime)) { uri ->
            uri?.let { exportTo(it, FileFormat.CSV) }
        }
    private val exportXlsxLauncher =
        registerForActivityResult(ActivityResultContracts.CreateDocument(FileFormat.XLSX.mime)) { uri ->
            uri?.let { exportTo(it, FileFormat.XLSX) }
        }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentStudentsBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as AppCompatActivity).supportActionBar?.title = getString(R.string.title_students)

        b.rvStudents.layoutManager = LinearLayoutManager(requireContext())
        b.rvStudents.adapter = adapter

        b.fabAdd.visible(Session.canEditStudents)
        b.fabAdd.setOnClickListener { startActivity(StudentEditActivity.intent(requireContext(), null)) }
        b.btnFilter.setOnClickListener { showFilterDialog() }
        b.edtSearch.doAfterTextChanged {
            filter = filter.copy(keyword = it?.toString().orEmpty())
            applyFilter()
        }

        requireActivity().addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
                menuInflater.inflate(R.menu.menu_students, menu)
                menu.findItem(R.id.action_import).isVisible = Session.canEditStudents
                menu.findItem(R.id.action_export).isVisible = Session.canEditStudents
            }

            override fun onMenuItemSelected(item: MenuItem): Boolean = when (item.itemId) {
                R.id.action_sort -> { showSortDialog(); true }
                R.id.action_import -> { importLauncher.launch(FileIO.IMPORT_MIME_TYPES); true }
                R.id.action_export -> { chooseExportFormat(); true }
                else -> false
            }
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)

        subscribe()
    }

    /** (Re)starts the realtime listener with the selected sort order. */
    private fun subscribe() {
        listener?.remove()
        b.progress.visible(true)
        listener = StudentRepository.listenStudents(sort, { list ->
            val binding = _b ?: return@listenStudents
            binding.progress.visible(false)
            allStudents = list
            applyFilter()
        }, { e ->
            val binding = _b ?: return@listenStudents
            binding.progress.visible(false)
            context?.toast("Cannot load students: ${e.message}")
        })
    }

    private fun applyFilter() {
        val binding = _b ?: return
        val filtered = allStudents.filter { filter.matches(it) }
        // Firestore sorts text by character codes, which is wrong for Vietnamese names,
        // so name sorting is redone here: by given name, using Vietnamese alphabet order.
        shownStudents = when (sort) {
            SortOption.NAME_ASC -> filtered.sortedWith(compareBy(TextUtil.vietnameseNameComparator) { it.fullName })
            SortOption.NAME_DESC -> filtered.sortedWith(compareByDescending(TextUtil.vietnameseNameComparator) { it.fullName })
            else -> filtered
        }
        adapter.submitList(shownStudents)

        binding.tvEmpty.visible(shownStudents.isEmpty() && !binding.progress.isShown)
        binding.tvEmpty.text = if (allStudents.isEmpty()) {
            if (Session.canEditStudents) "No students yet.\nTap + to add one or import a file." else "No students yet."
        } else "No students match your search."

        val parts = mutableListOf("${shownStudents.size}/${allStudents.size} students", "Sort: ${sort.label}")
        if (filter.activeCount > 0) parts.add("${filter.activeCount} filter(s) on")
        binding.tvSummary.text = parts.joinToString("  ·  ")
    }

    private fun showSortDialog() {
        val labels = SortOption.entries.map { it.label }.toTypedArray()
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Sort students by")
            .setSingleChoiceItems(labels, sort.ordinal) { dialog, which ->
                sort = SortOption.entries[which]
                dialog.dismiss()
                subscribe()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showFilterDialog() {
        val d = DialogFilterBinding.inflate(layoutInflater)
        val any = "All"
        val classes = allStudents.map { it.className }.filter { it.isNotBlank() }.distinct().sorted()
        val faculties = allStudents.map { it.faculty }.filter { it.isNotBlank() }.distinct().sorted()

        d.ddClass.setSimpleItems((listOf(any) + classes).toTypedArray())
        d.ddFaculty.setSimpleItems((listOf(any) + faculties).toTypedArray())
        d.ddGender.setSimpleItems((listOf(any) + Student.GENDERS).toTypedArray())
        d.ddClass.setText(filter.className.ifEmpty { any }, false)
        d.ddFaculty.setText(filter.faculty.ifEmpty { any }, false)
        d.ddGender.setText(filter.gender.ifEmpty { any }, false)
        d.edtGpaMin.setText(filter.gpaMin?.toString().orEmpty())
        d.edtGpaMax.setText(filter.gpaMax?.toString().orEmpty())

        fun pick(text: CharSequence?) = text?.toString()?.takeIf { it != any }.orEmpty()
        fun number(text: CharSequence?) = text?.toString()?.replace(',', '.')?.toDoubleOrNull()

        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Filter students")
            .setView(d.root)
            .setPositiveButton("Apply") { _, _ ->
                filter = filter.copy(
                    className = pick(d.ddClass.text),
                    faculty = pick(d.ddFaculty.text),
                    gender = pick(d.ddGender.text),
                    gpaMin = number(d.edtGpaMin.text),
                    gpaMax = number(d.edtGpaMax.text)
                )
                applyFilter()
            }
            .setNeutralButton("Reset") { _, _ ->
                filter = StudentFilter(keyword = filter.keyword)
                applyFilter()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ------------------------------------------------------------------ import / export

    private fun chooseExportFormat() {
        if (shownStudents.isEmpty()) {
            requireContext().toast("There are no students to export.")
            return
        }
        val formats = FileFormat.entries
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Export ${shownStudents.size} students as")
            .setItems(formats.map { it.label }.toTypedArray()) { _, which ->
                val format = formats[which]
                val name = FileIO.fileName("students", format)
                when (format) {
                    FileFormat.CSV -> exportCsvLauncher.launch(name)
                    FileFormat.XLSX -> exportXlsxLauncher.launch(name)
                }
            }
            .show()
    }

    private fun exportTo(uri: Uri, format: FileFormat) {
        val ctx = requireContext().applicationContext
        val rows = StudentIO.toRows(shownStudents)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) { FileIO.writeRows(ctx, uri, format, "Students", rows) }
                ctx.toast("Exported ${rows.size - 1} students")
            } catch (e: Exception) {
                showResult("Export failed", e.message ?: e.toString())
            }
        }
    }

    private fun importFrom(uri: Uri) {
        val ctx = requireContext().applicationContext
        _b?.progress?.visible(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val rows = withContext(Dispatchers.IO) { FileIO.readRows(ctx, uri) }
                val parsed = StudentIO.fromRows(rows)
                if (parsed.items.isEmpty()) {
                    showResult("Import failed", parsed.warnings.joinToString("\n").ifEmpty { "No valid rows found." })
                    return@launch
                }
                val summary = StudentRepository.importStudents(parsed.items)
                val details = buildString {
                    append("New students: ${summary.added}\n")
                    append("Updated (same Student ID): ${summary.updated}\n")
                    if (parsed.warnings.isNotEmpty()) {
                        append("\nWarnings (${parsed.warnings.size}):\n")
                        append(parsed.warnings.take(15).joinToString("\n"))
                        if (parsed.warnings.size > 15) append("\n…")
                    }
                }
                showResult("Import completed", details)
            } catch (e: Exception) {
                showResult("Import failed", e.message ?: e.toString())
            } finally {
                _b?.progress?.visible(false)
            }
        }
    }

    private fun showResult(title: String, message: String) {
        val ctx = context ?: return
        MaterialAlertDialogBuilder(ctx)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }

    override fun onDestroyView() {
        listener?.remove()
        listener = null
        _b = null
        super.onDestroyView()
    }
}