package com.tdtu.studentmanagement.ui.students;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.Student;
import com.tdtu.studentmanagement.databinding.ItemStudentBinding;
import com.tdtu.studentmanagement.util.TextUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.function.Consumer;

public class StudentAdapter extends ListAdapter<Student, StudentAdapter.VH> {

    private final Consumer<Student> onClick;

    public StudentAdapter(Consumer<Student> onClick) {
        super(DIFF);
        this.onClick = onClick;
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
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Student s = getItem(position);
        ItemStudentBinding b = holder.b;
        b.tvInitials.setText(TextUtil.initials(s.getFullName()));
        b.tvName.setText(s.getFullName());
        b.tvMeta.setText(joinNotBlank(s.getStudentId(), s.getClassName()));
        b.tvFaculty.setText(s.getFaculty().trim().isEmpty() ? "—" : s.getFaculty());
        b.tvGpa.setText(UiUtil.formatGpa(s.getGpa()));
        b.tvGpa.setTextColor(ContextCompat.getColor(b.getRoot().getContext(), gpaColor(s.getGpa())));
        b.getRoot().setOnClickListener(v -> onClick.accept(s));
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

    /** Green for a good GPA, blue for an average one, red for a low one. */
    static int gpaColor(double gpa) {
        double ratio = gpa / Student.MAX_GPA;
        if (ratio >= 0.8) return R.color.success;
        if (ratio >= 0.5) return R.color.primary;
        return R.color.danger;
    }

    private static final DiffUtil.ItemCallback<Student> DIFF = new DiffUtil.ItemCallback<Student>() {
        @Override
        public boolean areItemsTheSame(@NonNull Student a, @NonNull Student b) {
            return a.getId().equals(b.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Student a, @NonNull Student b) {
            return a.equals(b);
        }
    };
}
