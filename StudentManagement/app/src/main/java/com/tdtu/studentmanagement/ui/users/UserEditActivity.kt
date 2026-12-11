package com.tdtu.studentmanagement.ui.users

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Patterns
import androidx.lifecycle.lifecycleScope
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.tdtu.studentmanagement.data.AppUser
import com.tdtu.studentmanagement.data.Roles
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.UserRepository
import com.tdtu.studentmanagement.data.UserStatus
import com.tdtu.studentmanagement.databinding.ActivityUserEditBinding
import com.tdtu.studentmanagement.ui.BaseActivity
import com.tdtu.studentmanagement.util.toast
import com.tdtu.studentmanagement.util.visible
import kotlinx.coroutines.launch

/** Admin adds a new user (no uid) or modifies an existing user's information. */
class UserEditActivity : BaseActivity() {

    companion object {
        private const val EXTRA_UID = "uid"

        fun intent(context: Context, uid: String?) =
            Intent(context, UserEditActivity::class.java).putExtra(EXTRA_UID, uid)
    }

    private lateinit var b: ActivityUserEditBinding
    private var uid: String? = null
    private var editingAdmin = false

    private val roleLabels = listOf(Roles.MANAGER, Roles.EMPLOYEE).map { Roles.label(it) }
    private val statuses = listOf(UserStatus.NORMAL, UserStatus.LOCKED)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!ensureSession()) return
        if (!Session.isAdmin) {
            toast("Only the administrator can manage users.")
            finish()
            return
        }

        b = ActivityUserEditBinding.inflate(layoutInflater)
        setContentView(b.root)
        uid = intent.getStringExtra(EXTRA_UID)
        setupToolbar(b.toolbar, if (uid == null) "Add user" else "Edit user")

        b.ddRole.setSimpleItems(roleLabels.toTypedArray())
        b.ddStatus.setSimpleItems(statuses.toTypedArray())
        b.btnSave.setOnClickListener { save() }

        val id = uid
        if (id == null) {
            b.ddRole.setText(Roles.label(Roles.EMPLOYEE), false)
            b.ddStatus.setText(UserStatus.NORMAL, false)
            b.tvNote.text = "Manager: manages students. Employee: view only (can change own profile picture).\n" +
                    "Locked accounts cannot sign in."
        } else {
            b.tilEmail.isEnabled = false
            b.tilPassword.visible(false)
            b.tvNote.text = "The email address and password cannot be changed here."
            load(id)
        }
    }

    private fun load(id: String) {
        setBusy(true)
        lifecycleScope.launch {
            try {
                val u = UserRepository.getUser(id)
                if (u == null) {
                    toast("This user no longer exists.")
                    finish()
                    return@launch
                }
                b.edtEmail.setText(u.email)
                b.edtName.setText(u.name)
                b.edtAge.setText(if (u.age > 0) u.age.toString() else "")
                b.edtPhone.setText(u.phone)
                b.ddRole.setText(Roles.label(u.role), false)
                b.ddStatus.setText(u.status, false)

                editingAdmin = u.role == Roles.ADMIN
                if (editingAdmin) {
                    // The built-in admin always keeps its role and can never be locked.
                    b.tilRole.isEnabled = false
                    b.tilStatus.isEnabled = false
                    b.tvNote.text = "This is the administrator account: role and status cannot be changed."
                }
            } catch (e: Exception) {
                toast("Cannot load user: ${e.message}")
            } finally {
                setBusy(false)
            }
        }
    }

    private fun save() {
        listOf(b.tilEmail, b.tilPassword, b.tilName, b.tilAge, b.tilPhone).forEach { it.error = null }

        val email = b.edtEmail.text.toString().trim()
        val password = b.edtPassword.text.toString()
        val name = b.edtName.text.toString().trim()
        val age = b.edtAge.text.toString().trim().toIntOrNull()
        val phone = b.edtPhone.text.toString().trim()
        val role = if (editingAdmin) Roles.ADMIN else b.ddRole.text.toString().lowercase()
        val status = if (editingAdmin) UserStatus.NORMAL else b.ddStatus.text.toString()
        val isNew = uid == null

        var valid = true
        if (isNew && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            b.tilEmail.error = "Invalid email"; valid = false
        }
        if (isNew && password.length < 6) {
            b.tilPassword.error = "Password must have at least 6 characters"; valid = false
        }
        if (name.isEmpty()) { b.tilName.error = "Name is required"; valid = false }
        if (age == null || age !in 15..100) { b.tilAge.error = "Age must be between 15 and 100"; valid = false }
        if (!phone.matches(Regex("^\\+?[0-9]{9,12}$"))) {
            b.tilPhone.error = "Phone must contain 9–12 digits"; valid = false
        }
        if (!valid) return

        setBusy(true)
        lifecycleScope.launch {
            try {
                val id = uid
                if (id == null) {
                    UserRepository.createUser(
                        applicationContext, email, password,
                        AppUser(name = name, age = age!!, phone = phone, role = role, status = status)
                    )
                    toast("User created")
                } else {
                    UserRepository.updateUser(
                        id,
                        mapOf("name" to name, "age" to age!!, "phone" to phone, "role" to role, "status" to status)
                    )
                    toast("User updated")
                }
                finish()
            } catch (e: Exception) {
                when (e) {
                    is FirebaseAuthUserCollisionException -> b.tilEmail.error = "This email is already used by another account"
                    is FirebaseAuthWeakPasswordException -> b.tilPassword.error = "Password is too weak"
                    is FirebaseAuthInvalidCredentialsException -> b.tilEmail.error = "Invalid email"
                    is FirebaseNetworkException -> toast("No internet connection")
                    else -> toast("Save failed: ${e.message}")
                }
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