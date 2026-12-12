package com.tdtu.studentmanagement.ui;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.appbar.MaterialToolbar;
import com.tdtu.studentmanagement.data.Session;

/** Shared helpers for the inner screens (everything except Login and Main). */
public abstract class BaseActivity extends AppCompatActivity {

    /**
     * If the app was killed in the background the in-memory session is gone.
     * In that case go back to Login, which signs the user in again automatically.
     */
    protected boolean ensureSession() {
        if (Session.getCurrentUser() != null) return true;
        LoginActivity.open(this, null);
        finish();
        return false;
    }

    protected void setupToolbar(MaterialToolbar toolbar, String title) {
        setSupportActionBar(toolbar);
        ActionBar bar = getSupportActionBar();
        if (bar != null) {
            bar.setTitle(title);
            bar.setDisplayHomeAsUpEnabled(true);
        }
    }

    /** True when callbacks must not touch the screen any more. */
    protected boolean isGone() {
        return isFinishing() || isDestroyed();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}
