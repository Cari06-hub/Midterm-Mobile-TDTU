package com.tdtu.studentmanagement.ui.users;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.ActionBar;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;
import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.data.LoginRecord;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.databinding.ActivityLoginHistoryBinding;
import com.tdtu.studentmanagement.ui.BaseActivity;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.UiUtil;

/** Login history of one user. Admin can open any user; other users only their own. */
public class LoginHistoryActivity extends BaseActivity {

    private static final String EXTRA_UID = "uid";
    private static final String EXTRA_NAME = "name";

    private ActivityLoginHistoryBinding b;
    private final LoginHistoryAdapter adapter = new LoginHistoryAdapter();
    private ListenerRegistration listener;

    public static Intent intent(Context context, String uid, String name) {
        return new Intent(context, LoginHistoryActivity.class)
                .putExtra(EXTRA_UID, uid)
                .putExtra(EXTRA_NAME, name);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (!ensureSession()) return;
        String uid = getIntent().getStringExtra(EXTRA_UID);
        AppUser me = Session.getCurrentUser();
        if (uid == null || (!Session.isAdmin() && (me == null || !uid.equals(me.getUid())))) {
            finish();
            return;
        }

        b = ActivityLoginHistoryBinding.inflate(getLayoutInflater());
        setContentView(b.getRoot());
        setupToolbar(b.toolbar, "Login history");
        ActionBar bar = getSupportActionBar();
        if (bar != null) bar.setSubtitle(getIntent().getStringExtra(EXTRA_NAME));

        b.rvHistory.setLayoutManager(new LinearLayoutManager(this));
        b.rvHistory.setAdapter(adapter);

        listener = UserRepository.listenLoginHistory(uid, list -> {
            adapter.submitList(list);
            UiUtil.visible(b.tvEmpty, list.isEmpty());
            int ok = 0;
            String last = "—";
            for (LoginRecord r : list) {
                if (r.isSuccess()) {
                    if (ok == 0) last = DateUtil.formatTimestamp(r.getTime()); // newest first
                    ok++;
                }
            }
            int blocked = list.size() - ok;
            b.tvSummary.setText(list.size() + " records  ·  " + ok + " successful  ·  " + blocked
                    + " blocked\nLast login: " + last);
        }, e -> UiUtil.toast(this, "Cannot load history: " + e.getMessage()));
    }

    @Override
    protected void onDestroy() {
        if (listener != null) listener.remove();
        super.onDestroy();
    }
}
