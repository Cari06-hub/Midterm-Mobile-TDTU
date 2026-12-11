package com.tdtu.studentmanagement.ui.users

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.AppUser
import com.tdtu.studentmanagement.data.Roles
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.UserRepository
import com.tdtu.studentmanagement.data.UserStatus
import com.tdtu.studentmanagement.databinding.FragmentUsersBinding
import com.tdtu.studentmanagement.util.toast
import com.tdtu.studentmanagement.util.visible
import kotlinx.coroutines.launch

/** List of system users (admin only). */
class UsersFragment : Fragment() {

    private var _b: FragmentUsersBinding? = null
    private val b get() = _b!!
    private var listener: ListenerRegistration? = null

    private val adapter = UserAdapter(
        onClick = { u -> startActivity(UserEditActivity.intent(requireContext(), u.uid)) },
        onHistory = { u -> startActivity(LoginHistoryActivity.intent(requireContext(), u.uid, u.name)) },
        onDelete = { u -> confirmDelete(u) }
    )

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentUsersBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as AppCompatActivity).supportActionBar?.title = getString(R.string.title_users)
        if (!Session.isAdmin) {
            b.progress.visible(false)
            b.fabAdd.visible(false)
            b.tvEmpty.text = "Only the administrator can manage users."
            b.tvEmpty.visible(true)
            return
        }

        b.rvUsers.layoutManager = LinearLayoutManager(requireContext())
        b.rvUsers.adapter = adapter
        b.fabAdd.setOnClickListener { startActivity(UserEditActivity.intent(requireContext(), null)) }

        listener = UserRepository.listenAllUsers({ list ->
            val binding = _b ?: return@listenAllUsers
            binding.progress.visible(false)
            adapter.submitList(list)
            binding.tvEmpty.visible(list.isEmpty())
            val admins = list.count { it.role == Roles.ADMIN }
            val managers = list.count { it.role == Roles.MANAGER }
            val employees = list.count { it.role == Roles.EMPLOYEE }
            val locked = list.count { it.status == UserStatus.LOCKED }
            binding.tvSummary.text =
                "${list.size} users  ·  $admins admin  ·  $managers manager  ·  $employees employee  ·  $locked locked"
        }, { e ->
            val binding = _b ?: return@listenAllUsers
            binding.progress.visible(false)
            context?.toast("Cannot load users: ${e.message}")
        })
    }

    private fun confirmDelete(u: AppUser) {
        if (u.role == Roles.ADMIN || u.uid == Session.currentUser?.uid) {
            requireContext().toast("Admin accounts cannot be deleted.")
            return
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Delete user")
            .setMessage("Delete ${u.name} (${u.email})?\nThis account will no longer be able to sign in.")
            .setPositiveButton("Delete") { _, _ ->
                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        UserRepository.deleteUser(u.uid)
                        context?.toast("User deleted")
                    } catch (e: Exception) {
                        context?.toast("Delete failed: ${e.message}")
                    }
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        listener?.remove()
        listener = null
        _b = null
        super.onDestroyView()
    }
}