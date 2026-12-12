package com.tdtu.studentmanagement.ui.students;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;

import com.google.android.gms.tasks.Task;
import com.google.android.material.textfield.TextInputLayout;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.Student;
import com.tdtu.studentmanagement.data.StudentRepository;
import com.tdtu.studentmanagement.databinding.ActivityStudentEditBinding;
import com.tdtu.studentmanagement.ui.BaseActivity;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.UiUtil;

/** Add a new student (no id) or update an existing one. Admin and manager only. */
public class StudentEditActivity extends BaseActivity {

    private static final String EXTRA_ID = "student_doc_id";
    private static final String PHONE_PATTERN = "^\\+?[0-9]{9,12}$";

    private ActivityStudentEditBinding b;
    private String docId;
    private String dobIso = "";

    public static Intent intent(Context context, String docId) {
        return new Intent(context, StudentEditActivity.class).putExtra(EXTRA_ID, docId);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ensureSession()) return;
        if (!Session.canEditStudents()) {
            UiUtil.toast(this, "You don't have permission to edit students.");
            finish();
            return;
        }

        b = ActivityStudentEditBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        docId = getIntent().getStringExtra(EXTRA_ID);
        setupToolbar(b.toolbar, docId == null ? "Add student" : "Edit student");
        b.toolbar.setNavigationIcon(R.drawable.ic_close);
        b.tilDob.setEndIconOnClickListener(v -> b.edtDob.performClick());

        b.ddGender.setSimpleItems(Student.GENDERS.toArray(new String[0]));
        b.tilGpa.setHint("GPA (0 – " + Student.MAX_GPA + ")");
        b.edtDob.setOnClickListener(v ->
                DateUtil.pickDate(this, dobIso.isEmpty() ? "2004-01-01" : dobIso, iso -> {
                    dobIso = iso;
                    b.edtDob.setText(DateUtil.isoToDisplay(iso));
                    b.tilDob.setError(null);
                }));
        b.btnSave.setOnClickListener(v -> save());

        if (docId != null) load(docId);
    }

    private void load(String id) {
        setBusy(true);
        StudentRepository.getStudent(id)
                .addOnSuccessListener(s -> {
                    if (isGone()) return;
                    setBusy(false);
                    if (s == null) {
                        UiUtil.toast(this, "This student no longer exists.");
                        finish();
                        return;
                    }
                    b.edtStudentId.setText(s.getStudentId());
                    b.edtFullName.setText(s.getFullName());
                    dobIso = s.getDob();
                    b.edtDob.setText(DateUtil.isoToDisplay(s.getDob()));
                    b.ddGender.setText(s.getGender(), false);
                    b.edtEmail.setText(s.getEmail());
                    b.edtPhone.setText(s.getPhone());
                    b.edtClass.setText(s.getClassName());
                    b.edtFaculty.setText(s.getFaculty());
                    b.edtGpa.setText(String.valueOf(s.getGpa()));
                    b.edtAddress.setText(s.getAddress());
                })
                .addOnFailureListener(e -> {
                    if (isGone()) return;
                    setBusy(false);
                    UiUtil.toast(this, "Cannot load student: " + e.getMessage());
                });
    }

    private void save() {
        for (TextInputLayout til : new TextInputLayout[]{b.tilStudentId, b.tilFullName, b.tilEmail,
                b.tilPhone, b.tilGpa, b.tilDob}) {
            til.setError(null);
        }

        String studentId = UiUtil.text(b.edtStudentId).trim();
        String fullName = UiUtil.text(b.edtFullName).trim().replaceAll("\\s+", " ");
        String email = UiUtil.text(b.edtEmail).trim();
        String phone = UiUtil.text(b.edtPhone).trim();
        String gpaText = UiUtil.text(b.edtGpa).trim().replace(',', '.');
        Double gpa = null;
        if (gpaText.isEmpty()) {
            gpa = 0.0;
        } else {
            try {
                gpa = Double.parseDouble(gpaText);
            } catch (NumberFormatException ignored) {
            }
        }

        boolean valid = true;
        if (studentId.isEmpty()) {
            b.tilStudentId.setError("Student ID is required");
            valid = false;
        }
        if (fullName.isEmpty()) {
            b.tilFullName.setError("Full name is required");
            valid = false;
        }
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.setError("Invalid email");
            valid = false;
        }
        if (!phone.isEmpty() && !phone.matches(PHONE_PATTERN)) {
            b.tilPhone.setError("Phone must contain 9–12 digits");
            valid = false;
        }
        if (gpa == null || gpa < 0 || gpa > Student.MAX_GPA) {
            b.tilGpa.setError("GPA must be between 0 and " + Student.MAX_GPA);
            valid = false;
        }
        if (!dobIso.isEmpty() && dobIso.compareTo(DateUtil.todayIso()) > 0) {
            b.tilDob.setError("Date of birth cannot be in the future");
            valid = false;
        }
        if (!valid) return;

        Student student = new Student(
                studentId,
                fullName,
                dobIso,
                UiUtil.text(b.ddGender),
                email,
                phone,
                UiUtil.text(b.edtClass).trim(),
                UiUtil.text(b.edtFaculty).trim(),
                gpa,
                UiUtil.text(b.edtAddress).trim()
        );

        setBusy(true);
        // 1) Student ID must be unique. 2) Add or update.
        StudentRepository.isStudentIdTaken(studentId, docId)
                .addOnSuccessListener(taken -> {
                    if (isGone()) return;
                    if (taken) {
                        setBusy(false);
                        b.tilStudentId.setError("This Student ID already exists");
                        return;
                    }
                    Task<Void> saveTask = docId == null
                            ? StudentRepository.addStudent(student)
                            : StudentRepository.updateStudent(docId, student);
                    saveTask
                            .addOnSuccessListener(v -> {
                                UiUtil.toast(this, docId == null ? "Student added" : "Student updated");
                                finish();
                            })
                            .addOnFailureListener(this::onSaveFailed);
                })
                .addOnFailureListener(this::onSaveFailed);
    }

    private void onSaveFailed(Exception e) {
        if (isGone()) return;
        setBusy(false);
        UiUtil.toast(this, "Save failed: " + e.getMessage());
    }

    private void setBusy(boolean busy) {
        UiUtil.visible(b.progress, busy);
        b.btnSave.setEnabled(!busy);
    }
}
