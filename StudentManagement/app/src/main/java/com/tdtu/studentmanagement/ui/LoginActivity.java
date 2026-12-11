package com.tdtu.studentmanagement.ui;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.view.inputmethod.EditorInfo;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseUser;
import com.tdtu.studentmanagement.data.LoginException;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.databinding.ActivityLoginBinding;
import com.tdtu.studentmanagement.util.UiUtil;

public class LoginActivity extends AppCompatActivity {

    private static final String EXTRA_MESSAGE = "message";

    private ActivityLoginBinding b;

    /** Opens the login screen and clears the back stack (keeps the Firebase session). */
    public static void open(Activity activity, String message) {
        Intent intent = new Intent(activity, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                .putExtra(EXTRA_MESSAGE, message);
        activity.startActivity(intent);
    }

    /** Signs out and returns to the login screen. */
    public static void logout(Activity activity, String message) {
        FirebaseAuth.getInstance().signOut();
        Session.clear();
        open(activity, message);
        activity.finish();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        b = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());

        b.tvDefaultAdmin.setText("Default admin: " + Session.DEFAULT_ADMIN_EMAIL + " / "
                + Session.DEFAULT_ADMIN_PASSWORD);
        b.btnLogin.setOnClickListener(v -> doLogin());
        b.edtPassword.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                doLogin();
                return true;
            }
            return false;
        });

        String message = getIntent().getStringExtra(EXTRA_MESSAGE);
        if (message != null) showMessage("Signed out", message);

        if (savedInstanceState == null) startUp();
    }

    /** 1) Create the built-in admin on the first launch. 2) Auto-login if a session already exists. */
    private void startUp() {
        setLoading(true);
        UserRepository.ensureDefaultAdmin(this).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                Log.w("LoginActivity", "Could not create the default admin yet", task.getException());
            }
            autoLogin();
        });
    }

    private void autoLogin() {
        FirebaseUser current = FirebaseAuth.getInstance().getCurrentUser();
        if (current == null) {
            setLoading(false);
            return;
        }
        UserRepository.getUser(current.getUid())
                .addOnSuccessListener(user -> {
                    if (isFinishing()) return;
                    if (user != null && !user.isLocked()) {
                        Session.setCurrentUser(user);
                        openMain();
                    } else {
                        FirebaseAuth.getInstance().signOut();
                        setLoading(false);
                    }
                })
                .addOnFailureListener(e -> {
                    FirebaseAuth.getInstance().signOut();
                    setLoading(false);
                });
    }

    private void doLogin() {
        String email = UiUtil.text(b.edtEmail).trim();
        String password = UiUtil.text(b.edtPassword);
        b.tilEmail.setError(null);
        b.tilPassword.setError(null);

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.setError("Please enter a valid email");
            return;
        }
        if (password.isEmpty()) {
            b.tilPassword.setError("Please enter your password");
            return;
        }

        setLoading(true);
        UserRepository.login(email, password)
                .addOnSuccessListener(user -> {
                    Session.setCurrentUser(user);
                    openMain();
                })
                .addOnFailureListener(e -> {
                    if (isFinishing()) return;
                    setLoading(false);
                    String message;
                    if (e instanceof LoginException) {
                        message = e.getMessage();
                    } else if (e instanceof FirebaseAuthInvalidCredentialsException
                            || e instanceof FirebaseAuthInvalidUserException) {
                        message = "Incorrect email or password.";
                    } else if (e instanceof FirebaseNetworkException) {
                        message = "No internet connection.";
                    } else {
                        message = e.getMessage();
                    }
                    showMessage("Login failed", message != null ? message : "Unknown error");
                });
    }

    private void openMain() {
        if (isFinishing()) return;
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void setLoading(boolean loading) {
        UiUtil.visible(b.progress, loading);
        b.btnLogin.setEnabled(!loading);
        b.btnLogin.setText(loading ? "" : "Login"); // the spinner sits on the button
    }

    private void showMessage(String title, String message) {
        if (isFinishing()) return;
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
                .show();
    }
}
