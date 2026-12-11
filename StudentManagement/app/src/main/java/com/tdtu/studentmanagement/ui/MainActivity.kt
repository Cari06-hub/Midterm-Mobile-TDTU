package com.tdtu.studentmanagement.ui

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.google.firebase.firestore.ListenerRegistration
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.Roles
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.UserRepository
import com.tdtu.studentmanagement.data.UserStatus
import com.tdtu.studentmanagement.databinding.ActivityMainBinding
import com.tdtu.studentmanagement.ui.profile.ProfileFragment
import com.tdtu.studentmanagement.ui.students.StudentsFragment
import com.tdtu.studentmanagement.ui.users.UsersFragment

/** Home screen: Students / Users (admin only) / Profile tabs. */
class MainActivity : AppCompatActivity() {

    private lateinit var b: ActivityMainBinding
    private var userListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val user = Session.currentUser
        if (user == null) {
            LoginActivity.open(this)
            finish()
            return
        }

        b = ActivityMainBinding.inflate(layoutInflater)
        setContentView(b.root)
        setSupportActionBar(b.toolbar)
        applyRole()

        b.bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }
        b.bottomNav.setOnItemReselectedListener { /* ignore */ }
        if (savedInstanceState == null) showTab(R.id.nav_students)

        // Realtime: if the admin locks, deletes or changes the role of this account, react immediately.
        userListener = UserRepository.listenUser(user.uid, { updated ->
            when {
                updated == null -> forceLogout("Your account has been removed by the administrator.")
                updated.status == UserStatus.LOCKED -> forceLogout("Your account has been locked by the administrator.")
                else -> {
                    val roleChanged = updated.role != Session.currentUser?.role
                    Session.currentUser = updated
                    applyRole()
                    if (roleChanged) showTab(b.bottomNav.selectedItemId)
                }
            }
        }, { /* the listener stops when signed out */ })
    }

    private fun applyRole() {
        val user = Session.currentUser ?: return
        b.toolbar.subtitle = "${user.name} · ${Roles.label(user.role)}"
        b.bottomNav.menu.findItem(R.id.nav_users).isVisible = Session.isAdmin
        if (!Session.isAdmin && b.bottomNav.selectedItemId == R.id.nav_users) {
            b.bottomNav.selectedItemId = R.id.nav_students
        }
    }

    private fun showTab(itemId: Int) {
        val fragment: Fragment = when (itemId) {
            R.id.nav_users -> UsersFragment()
            R.id.nav_profile -> ProfileFragment()
            else -> StudentsFragment()
        }
        supportFragmentManager.beginTransaction()
            .replace(R.id.fragmentContainer, fragment)
            .commit()
    }

    private fun forceLogout(message: String) {
        userListener?.remove()
        userListener = null
        LoginActivity.logout(this, message)
    }

    override fun onDestroy() {
        userListener?.remove()
        super.onDestroy()
    }
}