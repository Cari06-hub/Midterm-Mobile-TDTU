package com.tdtu.studentmanagement.ui.profile

import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration
import com.tdtu.studentmanagement.R
import com.tdtu.studentmanagement.data.AppUser
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.UserRepository
import com.tdtu.studentmanagement.databinding.FragmentProfileBinding
import com.tdtu.studentmanagement.databinding.ItemInfoRowBinding
import com.tdtu.studentmanagement.ui.LoginActivity
import com.tdtu.studentmanagement.ui.users.LoginHistoryActivity
import com.tdtu.studentmanagement.util.DateUtil
import com.tdtu.studentmanagement.util.ImageUtil
import com.tdtu.studentmanagement.util.showRole
import com.tdtu.studentmanagement.util.toast
import com.tdtu.studentmanagement.util.visible
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Own profile: every role can change the profile picture, view own login history and log out. */
class ProfileFragment : Fragment() {

    private var _b: FragmentProfileBinding? = null
    private val b get() = _b!!
    private var listener: ListenerRegistration? = null

    private val pickImage =
        registerForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri -> uri?.let { uploadAvatar(it) } }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _b = FragmentProfileBinding.inflate(inflater, container, false)
        return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        (requireActivity() as AppCompatActivity).supportActionBar?.title = getString(R.string.title_profile)
        val me = Session.currentUser ?: return
        bind(me)

        val choose = View.OnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        b.fabCamera.setOnClickListener(choose)
        b.btnChangeAvatar.setOnClickListener(choose)
        b.btnHistory.setOnClickListener {
            startActivity(LoginHistoryActivity.intent(requireContext(), me.uid, me.name))
        }
        b.btnLogout.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log out")
                .setMessage("Do you want to log out?")
                .setPositiveButton("Log out") { _, _ ->
                    listener?.remove()
                    LoginActivity.logout(requireActivity())
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        // Realtime: the new picture appears as soon as Firestore saves it (also on other devices).
        listener = UserRepository.listenUser(me.uid, { u -> if (u != null && _b != null) bind(u) }, { })
    }

    private fun bind(u: AppUser) {
        ImageUtil.loadAvatar(b.imgAvatar, u.avatarBase64)
        b.tvName.text = u.name
        b.tvRole.showRole(u.role)

        b.infoContainer.removeAllViews()
        addInfo("Email", u.email)
        addInfo("Age", if (u.age > 0) u.age.toString() else "")
        addInfo("Phone", u.phone)
        addInfo("Status", u.status)
        addInfo("Member since", DateUtil.formatTimestamp(u.createdAt))
    }

    private fun addInfo(label: String, value: String) {
        val row = ItemInfoRowBinding.inflate(layoutInflater, b.infoContainer, true)
        row.tvLabel.text = label
        row.tvValue.text = value.ifBlank { "—" }
    }

    private fun uploadAvatar(uri: Uri) {
        val uid = Session.currentUser?.uid ?: return
        val ctx = requireContext().applicationContext
        _b?.progress?.visible(true)
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val base64 = withContext(Dispatchers.IO) { ImageUtil.uriToBase64(ctx, uri) }
                UserRepository.updateAvatar(uid, base64)
                ctx.toast("Profile picture updated")
            } catch (e: Exception) {
                ctx.toast("Cannot update picture: ${e.message}")
            } finally {
                _b?.progress?.visible(false)
            }
        }
    }

    override fun onDestroyView() {
        listener?.remove()
        listener = null
        _b = null
        super.onDestroyView()
    }
}