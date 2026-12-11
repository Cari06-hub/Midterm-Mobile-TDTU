package com.tdtu.studentmanagement.ui.profile;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.UserRepository;
import com.tdtu.studentmanagement.databinding.FragmentProfileBinding;
import com.tdtu.studentmanagement.databinding.ItemInfoRowBinding;
import com.tdtu.studentmanagement.ui.LoginActivity;
import com.tdtu.studentmanagement.ui.users.LoginHistoryActivity;
import com.tdtu.studentmanagement.util.Background;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.ImageUtil;
import com.tdtu.studentmanagement.util.UiUtil;

/** Own profile: every role can change the profile picture, view own login history and log out. */
public class ProfileFragment extends Fragment {

    private FragmentProfileBinding b;
    private ListenerRegistration listener;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickImage = registerForActivityResult(
            new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) uploadAvatar(uri);
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentProfileBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        ActionBar bar = ((AppCompatActivity) requireActivity()).getSupportActionBar();
        if (bar != null) bar.setTitle(getString(R.string.title_profile));
        AppUser me = Session.getCurrentUser();
        if (me == null) return;
        bind(me);

        View.OnClickListener choose = v -> pickImage.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
        b.fabCamera.setOnClickListener(choose);
        b.btnChangeAvatar.setOnClickListener(choose);
        b.btnHistory.setOnClickListener(v ->
                startActivity(LoginHistoryActivity.intent(requireContext(), me.getUid(), me.getName())));
        b.btnLogout.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Log out")
                .setMessage("Do you want to log out?")
                .setPositiveButton("Log out", (dialog, which) -> {
                    if (listener != null) listener.remove();
                    LoginActivity.logout(requireActivity(), null);
                })
                .setNegativeButton("Cancel", null)
                .show());

        // Realtime: the new picture appears as soon as Firestore saves it (also on other devices).
        listener = UserRepository.listenUser(me.getUid(), u -> {
            if (u != null && b != null) bind(u);
        }, e -> { });
    }

    private void bind(AppUser u) {
        ImageUtil.loadAvatar(b.imgAvatar, u.getAvatarBase64());
        b.tvName.setText(u.getName());
        UiUtil.showRole(b.tvRole, u.getRole());

        b.infoContainer.removeAllViews();
        addInfo("Email", u.getEmail());
        addInfo("Age", u.getAge() > 0 ? String.valueOf(u.getAge()) : "");
        addInfo("Phone", u.getPhone());
        addInfo("Status", u.getStatus());
        addInfo("Member since", DateUtil.formatTimestamp(u.getCreatedAt()));
    }

    private void addInfo(String label, String value) {
        ItemInfoRowBinding row = ItemInfoRowBinding.inflate(getLayoutInflater(), b.infoContainer, true);
        row.tvLabel.setText(label);
        row.tvValue.setText(value == null || value.trim().isEmpty() ? "—" : value);
    }

    private void uploadAvatar(Uri uri) {
        AppUser me = Session.getCurrentUser();
        if (me == null) return;
        Context ctx = requireContext().getApplicationContext();
        if (b != null) UiUtil.visible(b.progress, true);

        // Resizing the photo can take a moment, so it runs in the background.
        Background.run(() -> ImageUtil.uriToBase64(ctx, uri))
                .onSuccessTask(base64 -> UserRepository.updateAvatar(me.getUid(), base64))
                .addOnSuccessListener(v -> UiUtil.toast(ctx, "Profile picture updated"))
                .addOnFailureListener(e -> UiUtil.toast(ctx, "Cannot update picture: " + e.getMessage()))
                .addOnCompleteListener(task -> {
                    if (b != null) UiUtil.visible(b.progress, false);
                });
    }

    @Override
    public void onDestroyView() {
        if (listener != null) listener.remove();
        listener = null;
        b = null;
        super.onDestroyView();
    }
}
