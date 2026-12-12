package com.tdtu.studentmanagement.ui.users;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.databinding.FragmentUsersBinding;
import com.tdtu.studentmanagement.util.TextUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.ArrayList;
import java.util.List;

/** List of system users (admin only). */
public class UsersFragment extends Fragment {

    private FragmentUsersBinding b;
    private ListenerRegistration listener;
    private List<AppUser> allUsers = new ArrayList<>();

    private final UserAdapter adapter = new UserAdapter(
            u -> startActivity(UserEditActivity.intent(requireContext(), u.getUid())),
            u -> startActivity(LoginHistoryActivity.intent(requireContext(), u.getUid(), u.getName())),
            this::confirmDelete
    );

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentUsersBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        if (!Session.isAdmin()) {
            UiUtil.visible(b.progress, false);
            UiUtil.visible(b.fabAdd, false);
            b.tvEmpty.setText("Only the administrator can manage users.");
            UiUtil.visible(b.tvEmpty, true);
            return;
        }

        b.rvUsers.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvUsers.setAdapter(adapter);
        b.fabAdd.setOnClickListener(v -> startActivity(UserEditActivity.intent(requireContext(), null)));
        b.rvUsers.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 4) b.fabAdd.shrink();
                else if (dy < -4) b.fabAdd.extend();
            }
        });
        b.segStatus.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) show();
        });

        listener = UserRepository.listenAllUsers(list -> {
            if (b == null) return;
            UiUtil.visible(b.progress, false);
            allUsers = list;
            show();
        }, e -> {
            if (b == null) return;
            UiUtil.visible(b.progress, false);
            UiUtil.toast(getContext(), "Cannot load users: " + e.getMessage());
        });
    }

    /** Applies the All / Normal / Locked filter and groups the accounts by role. */
    private void show() {
        if (b == null) return;
        int checked = b.segStatus.getCheckedButtonId();
        List<AppUser> shown = new ArrayList<>();
        int locked = 0;
        for (AppUser u : allUsers) {
            if (u.isLocked()) locked++;
            if (checked == R.id.segNormal && u.isLocked()) continue;
            if (checked == R.id.segLocked && !u.isLocked()) continue;
            shown.add(u);
        }
        shown.sort((x, y) -> {
            int byRole = Integer.compare(UserAdapter.roleOrder(x.getRole()), UserAdapter.roleOrder(y.getRole()));
            return byRole != 0 ? byRole : TextUtil.VIETNAMESE_NAME_ORDER.compare(x.getName(), y.getName());
        });
        adapter.submitList(shown);

        b.tvSummary.setText(allUsers.size() + (allUsers.size() == 1 ? " account" : " accounts")
                + " · " + locked + " locked");
        UiUtil.visible(b.tvEmpty, shown.isEmpty());
        b.tvEmpty.setText(allUsers.isEmpty() ? "No users yet."
                : checked == R.id.segLocked ? "No locked accounts." : "No accounts in this list.");
    }

    private void confirmDelete(AppUser u) {
        AppUser me = Session.getCurrentUser();
        if (u.isAdmin() || (me != null && u.getUid().equals(me.getUid()))) {
            UiUtil.toast(requireContext(), "Admin accounts cannot be deleted.");
            return;
        }
        UiUtil.showDanger(new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete user")
                .setMessage("Delete " + u.getName() + " (" + u.getEmail() + ")?\n"
                        + "This account will no longer be able to sign in.")
                .setPositiveButton("Delete", (dialog, which) ->
                        UserRepository.deleteUser(u.getUid())
                                .addOnSuccessListener(v -> UiUtil.toast(getContext(), "User deleted"))
                                .addOnFailureListener(e -> UiUtil.toast(getContext(), "Delete failed: " + e.getMessage())))
                .setNegativeButton("Cancel", null));
    }

    @Override
    public void onDestroyView() {
        if (listener != null) listener.remove();
        listener = null;
        b = null;
        super.onDestroyView();
    }
}
