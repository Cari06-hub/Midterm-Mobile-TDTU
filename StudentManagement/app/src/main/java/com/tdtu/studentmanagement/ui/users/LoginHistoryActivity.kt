package com.tdtu.studentmanagement.ui.users

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.firebase.firestore.ListenerRegistration
import com.tdtu.studentmanagement.data.Session
import com.tdtu.studentmanagement.data.UserRepository
import com.tdtu.studentmanagement.databinding.ActivityLoginHistoryBinding
import com.tdtu.studentmanagement.ui.BaseActivity
import com.tdtu.studentmanagement.util.DateUtil
import com.tdtu.studentmanagement.util.toast
import com.tdtu.studentmanagement.util.visible

/** Login history of one user. Admin can open any user; other users only their own. */
class LoginHistoryActivity : BaseActivity() {

    companion object {
        private const val EXTRA_UID = "uid"
        private const val EXTRA_NAME = "name"

        fun intent(context: Context, uid: String, name: String) =
            Intent(context, LoginHistoryActivity::class.java)
                .putExtra(EXTRA_UID, uid)
                .putExtra(EXTRA_NAME, name)
    }

    private lateinit var b: ActivityLoginHistoryBinding
    private val adapter = LoginHistoryAdapter()
    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!ensureSession()) return
        val uid = intent.getStringExtra(EXTRA_UID)
        if (uid == null || (!Session.isAdmin && uid != Session.currentUser?.uid)) {
            finish()
            return
        }

        b = ActivityLoginHistoryBinding.inflate(layoutInflater)
        setContentView(b.root)
        setupToolbar(b.toolbar, "Login history")
        supportActionBar?.subtitle = intent.getStringExtra(EXTRA_NAME)

        b.rvHistory.layoutManager = LinearLayoutManager(this)
        b.rvHistory.adapter = adapter

        listener = UserRepository.listenLoginHistory(uid, { list ->
            adapter.submitList(list)
            b.tvEmpty.visible(list.isEmpty())
            val ok = list.count { it.success }
            val blocked = list.size - ok
            val last = list.firstOrNull { it.success }?.let { DateUtil.formatTimestamp(it.time) } ?: "—"
            b.tvSummary.text = "${list.size} records  ·  $ok successful  ·  $blocked blocked\nLast login: $last"
        }, { e -> toast("Cannot load history: ${e.message}") })
    }

    override fun onDestroy() {
        listener?.remove()
        super.onDestroy()
    }
}