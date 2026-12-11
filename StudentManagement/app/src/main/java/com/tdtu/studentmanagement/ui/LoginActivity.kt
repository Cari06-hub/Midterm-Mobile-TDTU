package com.tdtu.studentmanagement.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.util.Patterns
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.tdtu.studentmanagement.data.LoginException
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.UserRepository
import com.tdtu.studentmanagement.data.UserStatus
import com.tdtu.studentmanagement.databinding.ActivityLoginBinding
import com.tdtu.studentmanagement.util.visible
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    companion object {
        private const val EXTRA_MESSAGE = "message"

        /** Opens the login screen and clears the back stack (keeps the Firebase session). */
        fun open(activity: Activity, message: String? = null) {
            activity.startActivity(
                Intent(activity, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra(EXTRA_MESSAGE, message)
            )
        }

        /** Signs out and returns to the login screen. */
        fun logout(activity: Activity, message: String? = null) {
            FirebaseAuth.getInstance().signOut()
            Session.clear()
            open(activity, message)
            activity.finish()
        }
    }

    private lateinit var b: ActivityLoginBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(b.root)

        b.tvDefaultAdmin.text =
            "Default admin: ${Session.DEFAULT_ADMIN_EMAIL} / ${Session.DEFAULT_ADMIN_PASSWORD}"
        b.btnLogin.setOnClickListener { doLogin() }
        b.edtPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                doLogin(); true
            } else false
        }

        intent.getStringExtra(EXTRA_MESSAGE)?.let { showMessage("Signed out", it) }

        if (savedInstanceState == null) startUp()
    }

    /** 1) Create the built-in admin on the first launch. 2) Auto-login if a session already exists. */
    private fun startUp() {
        setLoading(true)
        lifecycleScope.launch {
            try {
                UserRepository.ensureDefaultAdmin(applicationContext)
            } catch (e: Exception) {
                Log.w("LoginActivity", "Could not create the default admin yet", e)
            }

            val current = FirebaseAuth.getInstance().currentUser
            if (current != null) {
                val user = try {
                    UserRepository.getUser(current.uid)
                } catch (e: Exception) {
                    null
                }
                if (user != null && user.status == UserStatus.NORMAL) {
                    Session.currentUser = user
                    openMain()
                    return@launch
                }
                FirebaseAuth.getInstance().signOut()
            }
            setLoading(false)
        }
    }

    private fun doLogin() {
        val email = b.edtEmail.text.toString().trim()
        val password = b.edtPassword.text.toString()
        b.tilEmail.error = null
        b.tilPassword.error = null

        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.error = "Please enter a valid email"
            return
        }
        if (password.isEmpty()) {
            b.tilPassword.error = "Please enter your password"
            return
        }

        setLoading(true)
        lifecycleScope.launch {
            try {
                Session.currentUser = UserRepository.login(email, password)
                openMain()
            } catch (e: Exception) {
                setLoading(false)
                val message = when (e) {
                    is LoginException -> e.message
                    is FirebaseAuthInvalidCredentialsException,
                    is FirebaseAuthInvalidUserException -> "Incorrect email or password."
                    is FirebaseNetworkException -> "No internet connection."
                    else -> e.message
                }
                showMessage("Login failed", message ?: "Unknown error")
            }
        }
    }

    private fun openMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun setLoading(loading: Boolean) {
        b.progress.visible(loading)
        b.btnLogin.isEnabled = !loading
    }

    private fun showMessage(title: String, message: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("OK", null)
            .show()
    }
}