package com.tdtu.studentmanagement.ui.students;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.Certificate;
import com.tdtu.studentmanagement.databinding.ItemCertificateBinding;
import com.tdtu.studentmanagement.util.DateUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.function.Consumer;

public class CertificateAdapter extends ListAdapter<Certificate, CertificateAdapter.VH> {

    private final Consumer<Certificate> onEdit;
    private final Consumer<Certificate> onDelete;
    private boolean canEdit;

    public CertificateAdapter(boolean canEdit, Consumer<Certificate> onEdit, Consumer<Certificate> onDelete) {
        super(DIFF);
        this.canEdit = canEdit;
        this.onEdit = onEdit;
        this.onDelete = onDelete;
    }

    /** Shows or hides the edit/delete buttons; changes when the admin changes the user's role. */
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
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Certificate c = getItem(position);
        ItemCertificateBinding b = holder.b;
        Context ctx = b.getRoot().getContext();

        b.tvName.setText(c.getName());
        b.tvIssuer.setText(c.getIssuer().trim().isEmpty() ? "Unknown issuer" : c.getIssuer());
        String issued = DateUtil.isoToDisplay(c.getIssueDate());
        String expires = DateUtil.isoToDisplay(c.getExpiryDate());
        b.tvDates.setText("Issued: " + (issued.isEmpty() ? "—" : issued)
                + "   Expires: " + (expires.isEmpty() ? "No expiry" : expires));

        UiUtil.visible(b.tvResult, !c.getResult().trim().isEmpty());
        b.tvResult.setText(c.getResult());

        boolean expired = !c.getExpiryDate().trim().isEmpty()
                && c.getExpiryDate().compareTo(DateUtil.todayIso()) < 0;
        b.tvStatus.setText(expired ? "Expired" : "Valid");
        b.tvStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(ctx, expired ? R.color.danger : R.color.success)));

        UiUtil.visible(b.btnEdit, canEdit);
        UiUtil.visible(b.btnDelete, canEdit);
        b.btnEdit.setOnClickListener(v -> onEdit.accept(c));
        b.btnDelete.setOnClickListener(v -> onDelete.accept(c));
    }

    private static final DiffUtil.ItemCallback<Certificate> DIFF = new DiffUtil.ItemCallback<Certificate>() {
        @Override
        public boolean areItemsTheSame(@NonNull Certificate a, @NonNull Certificate b) {
            return a.getId().equals(b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Certificate a, @NonNull Certificate b) {
            return a.equals(b);
        }
    };
}
