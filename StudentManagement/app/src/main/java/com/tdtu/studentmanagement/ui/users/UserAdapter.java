package com.tdtu.studentmanagement.ui.users;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.AppUser;
import com.tdtu.studentmanagement.data.Roles;
import com.tdtu.studentmanagement.databinding.ItemUserBinding;
import com.tdtu.studentmanagement.util.ImageUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Accounts grouped by role (Administrators / Managers / Employees), each group in a white box. */
public class UserAdapter extends RecyclerView.Adapter<UserAdapter.VH> {

    private static final int MENU_EDIT = 1;
    private static final int MENU_HISTORY = 2;
    private static final int MENU_DELETE = 3;

    private final Consumer<AppUser> onClick;
    private final Consumer<AppUser> onHistory;
    private final Consumer<AppUser> onDelete;
    private List<AppUser> items = new ArrayList<>();

    public UserAdapter(Consumer<AppUser> onClick, Consumer<AppUser> onHistory, Consumer<AppUser> onDelete) {
        this.onClick = onClick;
        this.onHistory = onHistory;
        this.onDelete = onDelete;
    }

    /** The list must already be ordered by role (see {@link #roleOrder(String)}). */
    public void submitList(List<AppUser> list) {
        items = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    /** admin → manager → employee */
    static int roleOrder(String role) {
        if (Roles.ADMIN.equals(role)) return 0;
        if (Roles.MANAGER.equals(role)) return 1;
        return 2;
    }

    static String groupTitle(String role) {
        if (Roles.ADMIN.equals(role)) return "Administrators";
        if (Roles.MANAGER.equals(role)) return "Managers";
        return "Employees";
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
    public int getItemCount() {
        return items.size();
    }

    private int group(int position) {
        return roleOrder(items.get(position).getRole());
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        AppUser u = items.get(position);
        ItemUserBinding b = holder.b;
        Context ctx = b.getRoot().getContext();

        // Role header + group shape
        int g = group(position);
        boolean first = position == 0 || group(position - 1) != g;
        boolean last = position == items.size() - 1 || group(position + 1) != g;
        UiUtil.visible(b.header, first);
        if (first) {
            int count = 0;
            for (int i = position; i < items.size() && group(i) == g; i++) count++;
            b.tvGroup.setText(groupTitle(u.getRole()));
            b.tvGroupCount.setText(String.valueOf(count));
        }
        UiUtil.groupShape(b.row, b.divider, first, last);

        String name = u.getName().trim().isEmpty() ? "(no name)" : u.getName();
        ImageUtil.loadAvatar(b.imgAvatar, b.tvInitials, u.getAvatarBase64(), u.getName());
        b.tvInitials.setBackgroundTintList(UiUtil.tint(ctx, u.isLocked() ? R.color.rose_soft : R.color.brand_soft));
        b.tvInitials.setTextColor(UiUtil.color(ctx, u.isLocked() ? R.color.rose : R.color.brand_deep));
        b.tvName.setText(name);
        b.tvEmail.setText(u.getEmail());

        // Status: green dot "Normal" or lock "Locked"
        int ink = u.isLocked() ? R.color.rose : R.color.success;
        b.tvStatus.setText(u.getStatus());
        b.tvStatus.setTextColor(UiUtil.color(ctx, ink));
        TextViewCompat.setCompoundDrawablesRelativeWithIntrinsicBounds(b.tvStatus,
                u.isLocked() ? R.drawable.ic_lock_small : R.drawable.dot, 0, 0, 0);
        TextViewCompat.setCompoundDrawableTintList(b.tvStatus, UiUtil.tint(ctx, ink));

        b.content.setOnClickListener(v -> onClick.accept(u));
        b.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(ctx, b.btnMore);
            popup.getMenu().add(0, MENU_EDIT, 0, "Edit user");
            popup.getMenu().add(0, MENU_HISTORY, 1, "Login history");
            if (!u.isAdmin()) { // admin accounts cannot be deleted
                popup.getMenu().add(0, MENU_DELETE, 2, UiUtil.danger(ctx, "Delete user"));
            }
            popup.setOnMenuItemClickListener(item -> {
                int id = item.getItemId();
                if (id == MENU_EDIT) onClick.accept(u);
                else if (id == MENU_HISTORY) onHistory.accept(u);
                else onDelete.accept(u);
                return true;
            });
            popup.show();
        });
    }
}
