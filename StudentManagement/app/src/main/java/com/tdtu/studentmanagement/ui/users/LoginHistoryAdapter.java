package com.tdtu.studentmanagement.ui.users;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.LoginRecord;
import com.tdtu.studentmanagement.databinding.ItemLoginBinding;
import com.tdtu.studentmanagement.util.DateUtil;

public class LoginHistoryAdapter extends ListAdapter<LoginRecord, LoginHistoryAdapter.VH> {

    public LoginHistoryAdapter() {
        super(DIFF);
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemLoginBinding b;

        VH(ItemLoginBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemLoginBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        LoginRecord r = getItem(position);
        ItemLoginBinding b = holder.b;
        int color = ContextCompat.getColor(b.getRoot().getContext(), r.isSuccess() ? R.color.success : R.color.danger);
        b.viewDot.setBackgroundTintList(ColorStateList.valueOf(color));
        b.tvTime.setText(DateUtil.formatTimestamp(r.getTime()));
        b.tvDevice.setText(r.getDevice().trim().isEmpty() ? "Unknown device" : r.getDevice());
        b.tvNote.setText(r.getNote());
        b.tvNote.setTextColor(color);
    }

    private static final DiffUtil.ItemCallback<LoginRecord> DIFF = new DiffUtil.ItemCallback<LoginRecord>() {
        @Override
        public boolean areItemsTheSame(@NonNull LoginRecord a, @NonNull LoginRecord b) {
            return a.getId().equals(b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull LoginRecord a, @NonNull LoginRecord b) {
            return a.equals(b);
        }
    };
}
