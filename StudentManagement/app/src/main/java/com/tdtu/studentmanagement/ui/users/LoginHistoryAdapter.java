package com.tdtu.studentmanagement.ui.users;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.LoginRecord;
import com.tdtu.studentmanagement.databinding.ItemLoginBinding;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Sign-ins grouped by day (newest first): green device icon = success, rose lock = blocked. */
public class LoginHistoryAdapter extends RecyclerView.Adapter<LoginHistoryAdapter.VH> {

    private List<LoginRecord> items = new ArrayList<>();

    public void submitList(List<LoginRecord> list) {
        items = new ArrayList<>(list);
        notifyDataSetChanged();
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
    public int getItemCount() {
        return items.size();
    }

    /** "dd/MM/yyyy" of a record, used to split the list into days. */
    private String dayKey(int position) {
        Date date = dateOf(items.get(position));
        return date == null ? "" : DateUtil.formatDate(date);
    }

    private static Date dateOf(LoginRecord r) {
        return r.getTime() == null ? null : r.getTime().toDate();
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        LoginRecord r = items.get(position);
        ItemLoginBinding b = holder.b;
        Context ctx = b.getRoot().getContext();

        // Day header + group shape
        String key = dayKey(position);
        boolean first = position == 0 || !key.equals(dayKey(position - 1));
        boolean last = position == items.size() - 1 || !key.equals(dayKey(position + 1));
        UiUtil.visible(b.header, first);
        Date date = dateOf(r);
        b.tvDay.setText(date == null ? "Unknown date" : DateUtil.dayLabel(date));
        b.tvDate.setText(key);
        UiUtil.groupShape(b.row, b.divider, first, last);

        int ink = r.isSuccess() ? R.color.success : R.color.rose;
        b.iconBox.setBackgroundTintList(UiUtil.tint(ctx, r.isSuccess() ? R.color.brand_soft : R.color.rose_soft));
        b.imgIcon.setImageResource(r.isSuccess() ? R.drawable.ic_device : R.drawable.ic_lock);
        b.imgIcon.setImageTintList(UiUtil.tint(ctx, r.isSuccess() ? R.color.brand_primary : R.color.rose));
        b.tvDevice.setText(r.getDevice().trim().isEmpty() ? "Unknown device" : r.getDevice());
        b.tvNote.setText(r.getNote());
        b.tvNote.setTextColor(UiUtil.color(ctx, ink));
        b.tvTime.setText(date == null ? "—" : DateUtil.formatTime(date));
        b.getRoot().setContentDescription(DateUtil.formatTimestamp(r.getTime()) + ", " + r.getNote());
    }
}
