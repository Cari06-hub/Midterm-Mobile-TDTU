package com.tdtu.studentmanagement.ui

import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.tdtu.studentmanagement.data.Session

/** Shared helpers for the inner screens (everything except Login and Main). */
abstract class BaseActivity : AppCompatActivity() {

    /**
     * If the app was killed in the background the in-memory session is gone.
     * In that case go back to Login, which signs the user in again automatically.
     */
    protected fun ensureSession(): Boolean {
        if (Session.currentUser != null) return true
        LoginActivity.open(this)
        finish()
        return false
    }

    protected fun setupToolbar(toolbar: MaterialToolbar, title: String) {
        setSupportActionBar(toolbar)
        supportActionBar?.title = title
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}