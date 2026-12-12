package com.tdtu.studentmanagement.ui.users;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;

import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.Roles;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.data.UserStatus;
import com.tdtu.studentmanagement.databinding.ActivityUserEditBinding;
import com.tdtu.studentmanagement.ui.BaseActivity;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Admin adds a new user (no uid) or modifies an existing user's information. */
public class UserEditActivity extends BaseActivity {

    private static final String EXTRA_UID = "uid";
    private static final String PHONE_PATTERN = "^\\+?[0-9]{9,12}$";

    private static final String[] ROLE_LABELS = {Roles.label(Roles.MANAGER), Roles.label(Roles.EMPLOYEE)};
    private static final String[] STATUSES = {UserStatus.NORMAL, UserStatus.LOCKED};

    private ActivityUserEditBinding b;
    private String uid;
    private boolean editingAdmin = false;

    public static Intent intent(Context context, String uid) {
        return new Intent(context, UserEditActivity.class).putExtra(EXTRA_UID, uid);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ensureSession()) return;
        if (!Session.isAdmin()) {
            UiUtil.toast(this, "Only the administrator can manage users.");
            finish();
            return;
        }

        b = ActivityUserEditBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        uid = getIntent().getStringExtra(EXTRA_UID);
        setupToolbar(b.toolbar, uid == null ? "Add user" : "Edit user");
        b.toolbar.setNavigationIcon(R.drawable.ic_close);

        b.ddRole.setSimpleItems(ROLE_LABELS);
        b.ddStatus.setSimpleItems(STATUSES);
        b.btnSave.setOnClickListener(v -> save());

        if (uid == null) {
            b.ddRole.setText(Roles.label(Roles.EMPLOYEE), false);
            b.ddStatus.setText(UserStatus.NORMAL, false);
            b.tvNote.setText("Manager: manages students. Employee: view only (can change own profile picture).\n"
                    + "Locked accounts cannot sign in.");
        } else {
            b.tilEmail.setEnabled(false);
            UiUtil.visible(b.tilPassword, false);
            b.tvNote.setText("The email address and password cannot be changed here.");
            load(uid);
        }
    }

    private void load(String id) {
        setBusy(true);
        UserRepository.getUser(id)
                .addOnSuccessListener(u -> {
                    if (isGone()) return;
                    setBusy(false);
                    if (u == null) {
                        UiUtil.toast(this, "This user no longer exists.");
                        finish();
                        return;
                    }
                    b.edtEmail.setText(u.getEmail());
                    b.edtName.setText(u.getName());
                    b.edtAge.setText(u.getAge() > 0 ? String.valueOf(u.getAge()) : "");
                    b.edtPhone.setText(u.getPhone());
                    b.ddRole.setText(Roles.label(u.getRole()), false);
                    b.ddStatus.setText(u.getStatus(), false);

                    editingAdmin = u.isAdmin();
                    if (editingAdmin) {
                        // The built-in admin always keeps its role and can never be locked.
                        b.tilRole.setEnabled(false);
                        b.tilStatus.setEnabled(false);
                        b.tvNote.setText("This is the administrator account: role and status cannot be changed.");
                    }
                })
                .addOnFailureListener(e -> {
                    if (isGone()) return;
                    setBusy(false);
                    UiUtil.toast(this, "Cannot load user: " + e.getMessage());
                });
    }

    private void save() {
        for (TextInputLayout til : new TextInputLayout[]{b.tilEmail, b.tilPassword, b.tilName, b.tilAge, b.tilPhone}) {
            til.setError(null);
        }

        String email = UiUtil.text(b.edtEmail).trim();
        String password = UiUtil.text(b.edtPassword);
        String name = UiUtil.text(b.edtName).trim();
        Integer age = null;
        try {
            age = Integer.parseInt(UiUtil.text(b.edtAge).trim());
        } catch (NumberFormatException ignored) {
        }
        String phone = UiUtil.text(b.edtPhone).trim();
        String role = editingAdmin ? Roles.ADMIN : UiUtil.text(b.ddRole).toLowerCase(Locale.ROOT);
        String status = editingAdmin ? UserStatus.NORMAL : UiUtil.text(b.ddStatus);
        boolean isNew = uid == null;

        boolean valid = true;
        if (isNew && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.setError("Invalid email");
            valid = false;
        }
        if (isNew && password.length() < 6) {
            b.tilPassword.setError("Password must have at least 6 characters");
            valid = false;
        }
        if (name.isEmpty()) {
            b.tilName.setError("Name is required");
            valid = false;
        }
        if (age == null || age < 15 || age > 100) {
            b.tilAge.setError("Age must be between 15 and 100");
            valid = false;
        }
        if (!phone.matches(PHONE_PATTERN)) {
            b.tilPhone.setError("Phone must contain 9–12 digits");
            valid = false;
        }
        if (!valid) return;

        setBusy(true);
        if (isNew) {
            UserRepository.createUser(this, email, password, name, age, phone, role, status)
                    .addOnSuccessListener(newUid -> {
                        UiUtil.toast(this, "User created");
                        finish();
                    })
                    .addOnFailureListener(this::onSaveFailed);
        } else {
            Map<String, Object> fields = new HashMap<>();
            fields.put("name", name);
            fields.put("age", age);
            fields.put("phone", phone);
            fields.put("role", role);
            fields.put("status", status);
            UserRepository.updateUser(uid, fields)
                    .addOnSuccessListener(v -> {
                        UiUtil.toast(this, "User updated");
                        finish();
                    })
                    .addOnFailureListener(this::onSaveFailed);
        }
    }

    private void onSaveFailed(Exception e) {
        if (isGone()) return;
        setBusy(false);
        if (e instanceof FirebaseAuthUserCollisionException) {
            b.tilEmail.setError("This email is already used by another account");
        } else if (e instanceof FirebaseAuthWeakPasswordException) {
            b.tilPassword.setError("Password is too weak");
        } else if (e instanceof FirebaseAuthInvalidCredentialsException) {
            b.tilEmail.setError("Invalid email");
        } else if (e instanceof FirebaseNetworkException) {
            UiUtil.toast(this, "No internet connection");
        } else {
            UiUtil.toast(this, "Save failed: " + e.getMessage());
        }
    }

    private void setBusy(boolean busy) {
        UiUtil.visible(b.progress, busy);
        b.btnSave.setEnabled(!busy);
    }
}
