package com.tdtu.studentmanagement.ui.students;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.ActionBar;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.data.Certificate;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.Student;
import com.tdtu.studentmanagement.data.StudentRepository;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.databinding.ActivityStudentDetailBinding;
import com.tdtu.studentmanagement.databinding.ItemInfoRowBinding;
import com.tdtu.studentmanagement.ui.BaseActivity;
import com.tdtu.studentmanagement.util.Background;
import com.tdtu.studentmanagement.util.CertificateIO;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.FileFormat;
import com.tdtu.studentmanagement.util.FileIO;
import com.tdtu.studentmanagement.util.TextUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.ArrayList;
import java.util.List;

/** Full student information + certificate management (view / add / edit / delete / import / export). */
public class StudentDetailActivity extends BaseActivity {

    private static final String EXTRA_ID = "student_doc_id";

    private ActivityStudentDetailBinding b;
    private String docId;
    private Student student;
    private List<Certificate> certificates = new ArrayList<>();
    private boolean deletedByMe = false;
    private boolean shownCanEdit = false;

    private ListenerRegistration studentListener;
    private ListenerRegistration certListener;
    private ListenerRegistration userListener;
    private CertificateAdapter certAdapter;

    private final ActivityResultLauncher<String[]> importLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) importCertificates(uri);
            });
    private final ActivityResultLauncher<String> exportCsvLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(FileFormat.CSV.mime), uri -> {
                if (uri != null) exportCertificates(uri, FileFormat.CSV);
            });
    private final ActivityResultLauncher<String> exportXlsxLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(FileFormat.XLSX.mime), uri -> {
                if (uri != null) exportCertificates(uri, FileFormat.XLSX);
            });

    public static Intent intent(Context context, String docId) {
        return new Intent(context, StudentDetailActivity.class).putExtra(EXTRA_ID, docId);
    }

    private boolean canEdit() {
        return Session.canEditStudents();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ensureSession()) return;
        docId = getIntent().getStringExtra(EXTRA_ID);
        if (docId == null) {
            finish();
            return;
        }

        b = ActivityStudentDetailBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setupToolbar(b.toolbar, "Student details");

        certAdapter = new CertificateAdapter(canEdit(), this::editCertificate, this::confirmDeleteCertificate);
        b.rvCertificates.setLayoutManager(new LinearLayoutManager(this));
        b.rvCertificates.setAdapter(certAdapter);
        shownCanEdit = canEdit();
        UiUtil.visible(b.btnAddCert, canEdit());
        b.btnAddCert.setOnClickListener(v -> addCertificate());

        // Realtime: if the admin changes this user's role while the screen is open, show or hide
        // the edit buttons immediately. (Locked or deleted accounts are signed out by MainActivity.)
        AppUser me = Session.getCurrentUser();
        if (me != null) {
            userListener = UserRepository.listenUser(me.getUid(), u -> {
                if (u != null && !u.isLocked()) {
                    Session.setCurrentUser(u);
                    refreshPermissions();
                }
            }, e -> { /* the listener stops when signed out */ });
        }

        // Realtime: changes made on another device appear here immediately.
        studentListener = StudentRepository.listenStudent(docId, s -> {
            if (s == null) {
                if (!deletedByMe) UiUtil.toast(this, "This student has been deleted.");
                finish();
            } else {
                student = s;
                bind(s);
            }
        }, e -> UiUtil.toast(this, "Cannot load student: " + e.getMessage()));

        certListener = StudentRepository.listenCertificates(docId, list -> {
            certificates = list;
            certAdapter.submitList(list);
            b.tvCertCount.setText("Certificates (" + list.size() + ")");
            UiUtil.visible(b.tvCertEmpty, list.isEmpty());
        }, e -> UiUtil.toast(this, "Cannot load certificates: " + e.getMessage()));
    }

    private void bind(Student s) {
        ActionBar bar = getSupportActionBar();
        if (bar != null) bar.setTitle(s.getFullName());
        b.tvInitials.setText(TextUtil.initials(s.getFullName()));
        b.tvName.setText(s.getFullName());
        b.tvSubtitle.setText(StudentAdapter.joinNotBlank(s.getStudentId(), s.getClassName()));
        b.tvGpaBig.setText(UiUtil.formatGpa(s.getGpa()));

        b.infoContainer.removeAllViews();
        addInfo("Student ID", s.getStudentId());
        addInfo("Full name", s.getFullName());
        addInfo("Date of birth", DateUtil.isoToDisplay(s.getDob()));
        addInfo("Gender", s.getGender());
        addInfo("Email", s.getEmail());
        addInfo("Phone", s.getPhone());
        addInfo("Class", s.getClassName());
        addInfo("Faculty", s.getFaculty());
        addInfo("GPA", UiUtil.formatGpa(s.getGpa()) + " / " + Student.MAX_GPA);
        addInfo("Address", s.getAddress());
        addInfo("Created", DateUtil.formatTimestamp(s.getCreatedAt()));
        addInfo("Last updated", DateUtil.formatTimestamp(s.getUpdatedAt()));
    }

    private void addInfo(String label, String value) {
        ItemInfoRowBinding row = ItemInfoRowBinding.inflate(getLayoutInflater(), b.infoContainer, true);
        row.tvLabel.setText(label);
        row.tvValue.setText(value == null || value.trim().isEmpty() ? "—" : value);
    }

    /** Updates the menu, the add button and the certificate buttons to the current role. */
    private void refreshPermissions() {
        boolean editable = canEdit();
        if (editable == shownCanEdit) return;
        shownCanEdit = editable;
        UiUtil.visible(b.btnAddCert, editable);
        certAdapter.setCanEdit(editable);
        invalidateOptionsMenu();
    }

    // ------------------------------------------------------------------ menu

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_student_detail, menu);
        for (int i = 0; i < menu.size(); i++) menu.getItem(i).setVisible(canEdit());
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_edit) {
            startActivity(StudentEditActivity.intent(this, docId));
            return true;
        } else if (id == R.id.action_delete) {
            confirmDeleteStudent();
            return true;
        } else if (id == R.id.action_import_cert) {
            importLauncher.launch(FileIO.IMPORT_MIME_TYPES);
            return true;
        } else if (id == R.id.action_export_cert) {
            chooseExportFormat();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    private void confirmDeleteStudent() {
        Student s = student;
        if (s == null) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete student")
                .setMessage("Delete " + s.getFullName() + " (" + s.getStudentId() + ")?\nAll "
                        + certificates.size() + " certificate(s) will also be deleted.")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deletedByMe = true;
                    StudentRepository.deleteStudent(docId)
                            .addOnSuccessListener(v -> UiUtil.toast(this, "Student deleted"))
                            .addOnFailureListener(e -> {
                                deletedByMe = false;
                                UiUtil.toast(this, "Delete failed: " + e.getMessage());
                            });
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ------------------------------------------------------------------ certificates

    private void addCertificate() {
        CertificateDialog.show(this, null, cert -> StudentRepository.addCertificate(docId, cert)
                .addOnSuccessListener(v -> UiUtil.toast(this, "Certificate added"))
                .addOnFailureListener(e -> UiUtil.toast(this, "Save failed: " + e.getMessage())));
    }

    private void editCertificate(Certificate existing) {
        CertificateDialog.show(this, existing, cert -> StudentRepository.updateCertificate(docId, cert)
                .addOnSuccessListener(v -> UiUtil.toast(this, "Certificate updated"))
                .addOnFailureListener(e -> UiUtil.toast(this, "Save failed: " + e.getMessage())));
    }

    private void confirmDeleteCertificate(Certificate cert) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete certificate")
                .setMessage("Delete \"" + cert.getName() + "\"?")
                .setPositiveButton("Delete", (dialog, which) ->
                        StudentRepository.deleteCertificate(docId, cert.getId())
                                .addOnSuccessListener(v -> UiUtil.toast(this, "Certificate deleted"))
                                .addOnFailureListener(e -> UiUtil.toast(this, "Delete failed: " + e.getMessage())))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void chooseExportFormat() {
        if (certificates.isEmpty()) {
            UiUtil.toast(this, "This student has no certificates to export.");
            return;
        }
        FileFormat[] formats = FileFormat.values();
        String[] labels = new String[formats.length];
        for (int i = 0; i < formats.length; i++) labels[i] = formats[i].label;

        new MaterialAlertDialogBuilder(this)
                .setTitle("Export " + certificates.size() + " certificates as")
                .setItems(labels, (dialog, which) -> {
                    FileFormat format = formats[which];
                    String studentId = student == null ? "" : student.getStudentId();
                    String prefix = "certificates_" + (studentId.trim().isEmpty() ? "student" : studentId);
                    String name = FileIO.fileName(prefix, format);
                    if (format == FileFormat.CSV) {
                        exportCsvLauncher.launch(name);
                    } else {
                        exportXlsxLauncher.launch(name);
                    }
                })
                .show();
    }

    private void exportCertificates(Uri uri, FileFormat format) {
        Context app = getApplicationContext();
        List<List<Object>> rows = CertificateIO.toRows(certificates);
        Background.run(() -> {
            FileIO.writeRows(app, uri, format, "Certificates", rows);
            return null;
        })
                .addOnSuccessListener(v -> UiUtil.toast(app, "Exported " + (rows.size() - 1) + " certificates"))
                .addOnFailureListener(e -> showResult("Export failed", String.valueOf(e.getMessage())));
    }

    private void importCertificates(Uri uri) {
        Context app = getApplicationContext();
        Background.run(() -> CertificateIO.fromRows(FileIO.readRows(app, uri)))
                .addOnSuccessListener(parsed -> {
                    if (parsed.getItems().isEmpty()) {
                        String message = String.join("\n", parsed.getWarnings());
                        showResult("Import failed", message.isEmpty() ? "No valid rows found." : message);
                        return;
                    }
                    StudentRepository.importCertificates(docId, parsed.getItems())
                            .addOnSuccessListener(count -> {
                                String name = student == null ? "" : student.getFullName();
                                StringBuilder message = new StringBuilder();
                                message.append("Imported ").append(count).append(" certificate(s) for ")
                                        .append(name).append(".\n");
                                StudentsFragment.appendWarnings(message, parsed);
                                showResult("Import completed", message.toString());
                            })
                            .addOnFailureListener(e -> showResult("Import failed", String.valueOf(e.getMessage())));
                })
                .addOnFailureListener(e -> showResult("Import failed", String.valueOf(e.getMessage())));
    }

    private void showResult(String title, String message) {
        if (isGone()) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }

    @Override
    protected void onDestroy() {
        if (studentListener != null) studentListener.remove();
        if (certListener != null) certListener.remove();
        if (userListener != null) userListener.remove();
        super.onDestroy();
    }
}
