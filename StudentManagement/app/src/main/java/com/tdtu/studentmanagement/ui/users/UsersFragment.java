package com.tdtu.studentmanagement.ui.users;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.data.Roles;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.databinding.FragmentUsersBinding;
import com.tdtu.studentmanagement.util.UiUtil;

/** List of system users (admin only). */
public class UsersFragment extends Fragment {

    private FragmentUsersBinding b;
    private ListenerRegistration listener;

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
        ActionBar bar = ((AppCompatActivity) requireActivity()).getSupportActionBar();
        if (bar != null) bar.setTitle(getString(R.string.title_users));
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

        listener = UserRepository.listenAllUsers(list -> {
            if (b == null) return;
            UiUtil.visible(b.progress, false);
            adapter.submitList(list);
            UiUtil.visible(b.tvEmpty, list.isEmpty());
            int admins = 0, managers = 0, employees = 0, locked = 0;
            for (AppUser u : list) {
                if (Roles.ADMIN.equals(u.getRole())) admins++;
                else if (Roles.MANAGER.equals(u.getRole())) managers++;
                else if (Roles.EMPLOYEE.equals(u.getRole())) employees++;
                if (u.isLocked()) locked++;
            }
            b.tvSummary.setText(list.size() + " users  ·  " + admins + " admin  ·  " + managers
                    + " manager  ·  " + employees + " employee  ·  " + locked + " locked");
        }, e -> {
            if (b == null) return;
            UiUtil.visible(b.progress, false);
            UiUtil.toast(getContext(), "Cannot load users: " + e.getMessage());
        });
    }

    private void confirmDelete(AppUser u) {
        AppUser me = Session.getCurrentUser();
        if (u.isAdmin() || (me != null && u.getUid().equals(me.getUid()))) {
            UiUtil.toast(requireContext(), "Admin accounts cannot be deleted.");
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Delete user")
                .setMessage("Delete " + u.getName() + " (" + u.getEmail() + ")?\n"
                        + "This account will no longer be able to sign in.")
                .setPositiveButton("Delete", (dialog, which) ->
                        UserRepository.deleteUser(u.getUid())
                                .addOnSuccessListener(v -> UiUtil.toast(getContext(), "User deleted"))
                                .addOnFailureListener(e -> UiUtil.toast(getContext(), "Delete failed: " + e.getMessage())))
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public void onDestroyView() {
        if (listener != null) listener.remove();
        listener = null;
        b = null;
        super.onDestroyView();
    }
}
