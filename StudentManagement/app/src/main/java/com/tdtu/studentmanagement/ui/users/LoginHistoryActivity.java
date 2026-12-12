package com.tdtu.studentmanagement.ui.users;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.data.LoginRecord;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.databinding.ActivityLoginHistoryBinding;
import com.tdtu.studentmanagement.ui.BaseActivity;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.ImageUtil;
import com.tdtu.studentmanagement.util.TextUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.HashSet;
import java.util.Set;

/** Login history of one user. Admin can open any user; other users only their own. */
public class LoginHistoryActivity extends BaseActivity {

    private static final String EXTRA_UID = "uid";
    private static final String EXTRA_NAME = "name";

    private ActivityLoginHistoryBinding b;
    private final LoginHistoryAdapter adapter = new LoginHistoryAdapter();
    private ListenerRegistration listener;
    private ListenerRegistration userListener;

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
        String name = getIntent().getStringExtra(EXTRA_NAME);
        b.tvName.setText(name);
        b.tvInitials.setText(TextUtil.initials(name == null ? "" : name));

        // Who: name, email, picture and status (realtime, e.g. when the admin locks the account).
        userListener = UserRepository.listenUser(uid, u -> {
            if (u == null) return;
            b.tvName.setText(u.getName());
            b.tvEmail.setText(u.getEmail());
            ImageUtil.loadAvatar(b.imgAvatar, b.tvInitials, u.getAvatarBase64(), u.getName());
            b.tvInitials.setBackgroundTintList(UiUtil.tint(this, u.isLocked() ? R.color.rose_soft : R.color.brand_soft));
            b.tvInitials.setTextColor(UiUtil.color(this, u.isLocked() ? R.color.rose : R.color.brand_deep));
            UiUtil.showStatus(b.tvStatus, u.getStatus());
            UiUtil.visible(b.tvStatus, true);
        }, e -> { /* the header keeps the name passed in */ });

        b.rvHistory.setLayoutManager(new LinearLayoutManager(this));
        b.rvHistory.setAdapter(adapter);

        listener = UserRepository.listenLoginHistory(uid, list -> {
            adapter.submitList(list);
            UiUtil.visible(b.tvEmpty, list.isEmpty());
            int ok = 0;
            String last = "—";
            Set<String> devices = new HashSet<>();
            for (LoginRecord r : list) {
                if (!r.getDevice().trim().isEmpty()) devices.add(r.getDevice().trim());
                if (r.isSuccess()) {
                    if (ok == 0) last = DateUtil.formatTimestamp(r.getTime()); // newest first
                    ok++;
                }
            }
            int blocked = list.size() - ok;
            b.tvSuccessCount.setText(String.valueOf(ok));
            b.tvBlockedCount.setText(String.valueOf(blocked));
            b.tvDeviceCount.setText(String.valueOf(devices.size()));
            b.tvSummary.setText(list.size() + " records · last successful login: " + last);
        }, e -> UiUtil.toast(this, "Cannot load history: " + e.getMessage()));
    }

    @Override
    protected void onDestroy() {
        if (listener != null) listener.remove();
        if (userListener != null) userListener.remove();
        super.onDestroy();
    }
}
