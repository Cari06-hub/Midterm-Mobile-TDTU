package com.tdtu.studentmanagement.ui.students;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.widget.TextViewCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.Certificate;
import com.tdtu.studentmanagement.databinding.ItemCertificateBinding;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Certificates of one student, inside one white group. The date block shows the month / year of
 * issue and is coloured by status: rose = expired, green = valid, mustard = no expiry date.
 */
public class CertificateAdapter extends RecyclerView.Adapter<CertificateAdapter.VH> {

    private static final int MENU_EDIT = 1;
    private static final int MENU_DELETE = 2;

    private final Consumer<Certificate> onEdit;
    private final Consumer<Certificate> onDelete;
    private boolean canEdit;
    private List<Certificate> items = new ArrayList<>();

    public CertificateAdapter(boolean canEdit, Consumer<Certificate> onEdit, Consumer<Certificate> onDelete) {
        this.canEdit = canEdit;
        this.onEdit = onEdit;
        this.onDelete = onDelete;
    }

    public void submitList(List<Certificate> list) {
        items = new ArrayList<>(list);
        notifyDataSetChanged();
    }

    /** Shows or hides the actions button; changes when the admin changes the user's role. */
    public void setCanEdit(boolean canEdit) {
        if (this.canEdit == canEdit) return;
        this.canEdit = canEdit;
        notifyItemRangeChanged(0, getItemCount());
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemCertificateBinding b;

        VH(ItemCertificateBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemCertificateBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Certificate c = items.get(position);
        ItemCertificateBinding b = holder.b;
        Context ctx = b.getRoot().getContext();
        UiUtil.groupShape(b.row, b.divider, position == 0, position == items.size() - 1);

        b.tvName.setText(c.getName());
        String issuer = c.getIssuer().trim().isEmpty() ? "Unknown issuer" : c.getIssuer().trim();
        b.tvIssuer.setText(c.getResult().trim().isEmpty() ? issuer : issuer + " · " + c.getResult().trim());

        // Status
        String expiry = c.getExpiryDate().trim();
        boolean noExpiry = expiry.isEmpty();
        boolean expired = !noExpiry && expiry.compareTo(DateUtil.todayIso()) < 0;
        int ink;
        int soft;
        if (expired) {
            ink = R.color.rose;
            soft = R.color.rose_soft;
            b.tvStatus.setText("Expired on " + DateUtil.isoToDisplay(expiry));
        } else if (noExpiry) {
            ink = R.color.mustard_ink;
            soft = R.color.mustard_soft;
            b.tvStatus.setText("No expiry date");
        } else {
            ink = R.color.success;
            soft = R.color.brand_soft;
            b.tvStatus.setText("Valid until " + DateUtil.isoToDisplay(expiry));
        }
        b.tvStatus.setTextColor(UiUtil.color(ctx, ink));
        TextViewCompat.setCompoundDrawableTintList(b.tvStatus, UiUtil.tint(ctx, ink));

        // Date block: month / year of issue
        String[] monthYear = DateUtil.monthYear(c.getIssueDate());
        b.tvMonth.setText(monthYear == null ? "—" : monthYear[0]);
        b.tvYear.setText(monthYear == null ? "" : monthYear[1]);
        UiUtil.visible(b.tvYear, monthYear != null);
        b.dateBlock.setBackgroundTintList(UiUtil.tint(ctx, soft));
        int blockInk = expired ? R.color.rose : noExpiry ? R.color.mustard_ink : R.color.brand_deep;
        b.tvMonth.setTextColor(UiUtil.color(ctx, blockInk));
        b.tvYear.setTextColor(UiUtil.color(ctx, blockInk));
        b.dateBlock.setContentDescription(monthYear == null ? "No issue date"
                : "Issued " + DateUtil.isoToDisplay(c.getIssueDate()));

        // Edit / delete in a small menu
        UiUtil.visible(b.btnMore, canEdit);
        b.btnMore.setOnClickListener(v -> {
            PopupMenu popup = new PopupMenu(ctx, b.btnMore);
            popup.getMenu().add(0, MENU_EDIT, 0, "Edit certificate");
            popup.getMenu().add(0, MENU_DELETE, 1, UiUtil.danger(ctx, "Delete certificate"));
            popup.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == MENU_EDIT) onEdit.accept(c);
                else onDelete.accept(c);
                return true;
            });
            popup.show();
        });
    }
}
