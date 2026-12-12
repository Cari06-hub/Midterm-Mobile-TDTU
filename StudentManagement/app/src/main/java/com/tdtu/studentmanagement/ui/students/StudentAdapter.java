package com.tdtu.studentmanagement.ui.students;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.Student;
import com.tdtu.studentmanagement.databinding.ItemStudentBinding;
import com.tdtu.studentmanagement.util.TextUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Student rows inside white groups. When the list is sorted by name the rows are split into
 * A–Z groups by the first letter of the given name ("Nguyễn Văn An" goes under A).
 */
public class StudentAdapter extends RecyclerView.Adapter<StudentAdapter.VH> {

    private final Consumer<Student> onClick;
    private List<Student> items = new ArrayList<>();
    private boolean byLetter = true;

    public StudentAdapter(Consumer<Student> onClick) {
        this.onClick = onClick;
    }

    /** Replaces the list. The group shapes depend on the neighbours, so every row is redrawn. */
    public void submitList(List<Student> list, boolean groupByLetter) {
        items = new ArrayList<>(list);
        byLetter = groupByLetter;
        notifyDataSetChanged();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemStudentBinding b;

        VH(ItemStudentBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemStudentBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Student s = items.get(position);
        ItemStudentBinding b = holder.b;
        Context ctx = b.getRoot().getContext();

        // Group header and shape
        String key = groupKey(position);
        boolean first = position == 0 || !key.equals(groupKey(position - 1));
        boolean last = position == items.size() - 1 || !key.equals(groupKey(position + 1));
        UiUtil.visible(b.header, byLetter && first);
        b.tvLetter.setText(key);
        b.getRoot().setPadding(b.getRoot().getPaddingLeft(), !byLetter && position == 0 ? dp(ctx, 8) : 0,
                b.getRoot().getPaddingRight(), 0);
        UiUtil.groupShape(b.row, b.divider, first, last);

        b.tvInitials.setText(TextUtil.initials(s.getFullName()));
        b.tvName.setText(s.getFullName());
        b.tvMeta.setText(joinNotBlank(s.getStudentId(), s.getClassName()));

        // GPA number + meter, coloured by level
        double ratio = Math.max(0, Math.min(1, s.getGpa() / Student.MAX_GPA));
        b.tvGpa.setText(UiUtil.formatGpa(s.getGpa()));
        b.tvGpa.setTextColor(UiUtil.color(ctx, gpaTextColor(s.getGpa())));
        ViewGroup.LayoutParams lp = b.meterFill.getLayoutParams();
        lp.width = Math.round(dp(ctx, 44) * (float) ratio);
        b.meterFill.setLayoutParams(lp);
        b.meterFill.setBackgroundTintList(UiUtil.tint(ctx, gpaMeterColor(s.getGpa())));

        b.content.setOnClickListener(v -> onClick.accept(s));
    }

    /** Letter of the group, or "" when the list is not grouped. */
    private String groupKey(int position) {
        return byLetter ? letterOf(items.get(position).getFullName()) : "";
    }

    /** First letter of the given name without accents (Đ is kept as its own letter). */
    static String letterOf(String fullName) {
        String given = TextUtil.givenName(fullName == null ? "" : fullName);
        if (given.isEmpty()) return "#";
        String first = given.substring(0, 1).toUpperCase(new Locale("vi"));
        if (first.equals("Đ")) return first;
        String plain = Normalizer.normalize(first, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return Character.isLetter(plain.charAt(0)) ? plain : "#";
    }

    /** "52200001 · 22050201", skipping empty parts. */
    static String joinNotBlank(String... parts) {
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part == null || part.trim().isEmpty()) continue;
            if (sb.length() > 0) sb.append(" · ");
            sb.append(part);
        }
        return sb.toString();
    }

    /** Green for a good GPA (≥ 80 %), mustard for an average one (≥ 50 %), rose for a low one. */
    static int gpaTextColor(double gpa) {
        double ratio = gpa / Student.MAX_GPA;
        if (ratio >= 0.8) return R.color.success;
        if (ratio >= 0.5) return R.color.mustard_ink;
        return R.color.rose;
    }

    static int gpaMeterColor(double gpa) {
        double ratio = gpa / Student.MAX_GPA;
        if (ratio >= 0.8) return R.color.success;
        if (ratio >= 0.5) return R.color.mustard;
        return R.color.rose;
    }

    static int dp(Context ctx, int value) {
        return Math.round(value * ctx.getResources().getDisplayMetrics().density);
    }
}
