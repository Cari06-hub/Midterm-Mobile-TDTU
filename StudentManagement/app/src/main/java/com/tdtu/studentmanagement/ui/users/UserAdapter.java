package com.tdtu.studentmanagement.ui.users;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.databinding.ItemUserBinding;
import com.tdtu.studentmanagement.util.ImageUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.function.Consumer;

public class UserAdapter extends ListAdapter<AppUser, UserAdapter.VH> {

    private final Consumer<AppUser> onClick;
    private final Consumer<AppUser> onHistory;
    private final Consumer<AppUser> onDelete;

    public UserAdapter(Consumer<AppUser> onClick, Consumer<AppUser> onHistory, Consumer<AppUser> onDelete) {
        super(DIFF);
        this.onClick = onClick;
        this.onHistory = onHistory;
        this.onDelete = onDelete;
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemUserBinding b;

        VH(ItemUserBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemUserBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        AppUser u = getItem(position);
        ItemUserBinding b = holder.b;
        ImageUtil.loadAvatar(b.imgAvatar, u.getAvatarBase64());
        b.tvName.setText(u.getName().trim().isEmpty() ? "(no name)" : u.getName());
        b.tvEmail.setText(u.getEmail());

        StringBuilder detail = new StringBuilder();
        if (u.getAge() > 0) detail.append(u.getAge()).append(" years old");
        if (!u.getPhone().trim().isEmpty()) {
            if (detail.length() > 0) detail.append(" · ");
            detail.append(u.getPhone());
        }
        b.tvDetail.setText(detail.toString());
        UiUtil.showRole(b.tvRole, u.getRole());
        UiUtil.showStatus(b.tvStatus, u.getStatus());

        UiUtil.visible(b.btnDelete, !u.isAdmin()); // admin accounts cannot be deleted
        b.getRoot().setOnClickListener(v -> onClick.accept(u));
        b.btnHistory.setOnClickListener(v -> onHistory.accept(u));
        b.btnDelete.setOnClickListener(v -> onDelete.accept(u));
    }

    private static final DiffUtil.ItemCallback<AppUser> DIFF = new DiffUtil.ItemCallback<AppUser>() {
        @Override
        public boolean areItemsTheSame(@NonNull AppUser a, @NonNull AppUser b) {
            return a.getUid().equals(b.getUid());
        }

        @Override
        public boolean areContentsTheSame(@NonNull AppUser a, @NonNull AppUser b) {
            return a.equals(b);
        }
    };
}
