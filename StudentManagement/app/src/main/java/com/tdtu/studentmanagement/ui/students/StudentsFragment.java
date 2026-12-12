package com.tdtu.studentmanagement.ui.students;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuInflater;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.PopupMenu;
import androidx.core.view.MenuProvider;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.Lifecycle;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;
import com.tdtu.studentmanagement.R;
import com.tdtu.studentmanagement.data.Session;
import com.tdtu.studentmanagement.data.SortOption;
import com.tdtu.studentmanagement.data.Student;
import com.tdtu.studentmanagement.data.StudentFilter;
import com.tdtu.studentmanagement.data.StudentRepository;
import com.tdtu.studentmanagement.databinding.DialogFilterBinding;
import com.tdtu.studentmanagement.databinding.FragmentStudentsBinding;
import com.tdtu.studentmanagement.util.Background;
import com.tdtu.studentmanagement.util.FileFormat;
import com.tdtu.studentmanagement.util.FileIO;
import com.tdtu.studentmanagement.util.ParseResult;
import com.tdtu.studentmanagement.util.StudentIO;
import com.tdtu.studentmanagement.util.TextUtil;
import com.tdtu.studentmanagement.util.UiUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Student list: realtime list, search, multi-criteria filter, sort, import and export. */
public class StudentsFragment extends Fragment {

    private static final String ANY = "All";

    private FragmentStudentsBinding b;
    private ListenerRegistration listener;
    private List<Student> allStudents = new ArrayList<>();
    private List<Student> shownStudents = new ArrayList<>();
    private SortOption sort = SortOption.NAME_ASC;
    private final StudentFilter filter = new StudentFilter();

    private final StudentAdapter adapter = new StudentAdapter(s ->
            startActivity(StudentDetailActivity.intent(requireContext(), s.getId())));

    // System file pickers (Storage Access Framework): no storage permission is needed.
    private final ActivityResultLauncher<String[]> importLauncher = registerForActivityResult(
            new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri != null) importFrom(uri);
            });
    private final ActivityResultLauncher<String> exportCsvLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(FileFormat.CSV.mime), uri -> {
                if (uri != null) exportTo(uri, FileFormat.CSV);
            });
    private final ActivityResultLauncher<String> exportXlsxLauncher = registerForActivityResult(
            new ActivityResultContracts.CreateDocument(FileFormat.XLSX.mime), uri -> {
                if (uri != null) exportTo(uri, FileFormat.XLSX);
            });

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = FragmentStudentsBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        b.rvStudents.setLayoutManager(new LinearLayoutManager(requireContext()));
        b.rvStudents.setAdapter(adapter);
        // The "Add student" button shrinks to an icon while scrolling down.
        b.rvStudents.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                if (dy > 4) b.fabAdd.shrink();
                else if (dy < -4) b.fabAdd.extend();
            }
        });

        UiUtil.visible(b.fabAdd, Session.canEditStudents());
        b.fabAdd.setOnClickListener(v -> startActivity(StudentEditActivity.intent(requireContext(), null)));

        // Every filter chip (and its arrow) opens the filter dialog.
        for (Chip chip : new Chip[]{b.chipClass, b.chipFaculty, b.chipGender, b.chipGpa}) {
            chip.setOnClickListener(v -> {
                updateChips();
                showFilterDialog();
            });
            chip.setOnCloseIconClickListener(v -> showFilterDialog());
        }
        b.tvSort.setOnClickListener(v -> showSortMenu());
        b.tvSort.setText(sort.label);
        updateChips();
        b.edtSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter.keyword = s == null ? "" : s.toString();
                applyFilter();
            }
        });

        requireActivity().addMenuProvider(new MenuProvider() {
            @Override
            public void onCreateMenu(@NonNull Menu menu, @NonNull MenuInflater menuInflater) {
                menuInflater.inflate(R.menu.menu_students, menu);
                menu.findItem(R.id.action_import).setVisible(Session.canEditStudents());
                menu.findItem(R.id.action_export).setVisible(Session.canEditStudents());
            }

            @Override
            public boolean onMenuItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();
                if (id == R.id.action_import) {
                    importLauncher.launch(FileIO.IMPORT_MIME_TYPES);
                    return true;
                } else if (id == R.id.action_export) {
                    chooseExportFormat();
                    return true;
                }
                return false;
            }
        }, getViewLifecycleOwner(), Lifecycle.State.RESUMED);

        subscribe();
    }

    /** (Re)starts the realtime listener with the selected sort order. */
    private void subscribe() {
        if (listener != null) listener.remove();
        UiUtil.visible(b.progress, true);
        listener = StudentRepository.listenStudents(sort, list -> {
            if (b == null) return;
            UiUtil.visible(b.progress, false);
            allStudents = list;
            applyFilter();
        }, e -> {
            if (b == null) return;
            UiUtil.visible(b.progress, false);
            UiUtil.toast(getContext(), "Cannot load students: " + e.getMessage());
        });
    }

    private void applyFilter() {
        if (b == null) return;
        List<Student> filtered = new ArrayList<>();
        for (Student s : allStudents) {
            if (filter.matches(s)) filtered.add(s);
        }
        // Firestore sorts text by character codes, which is wrong for Vietnamese names,
        // so name sorting is redone here: by given name, using Vietnamese alphabet order.
        if (sort == SortOption.NAME_ASC) {
            filtered.sort((x, y) -> TextUtil.VIETNAMESE_NAME_ORDER.compare(x.getFullName(), y.getFullName()));
        } else if (sort == SortOption.NAME_DESC) {
            filtered.sort((x, y) -> TextUtil.VIETNAMESE_NAME_ORDER.compare(y.getFullName(), x.getFullName()));
        }
        shownStudents = filtered;
        // A–Z groups only make sense when the list is sorted by name.
        adapter.submitList(shownStudents, sort == SortOption.NAME_ASC || sort == SortOption.NAME_DESC);

        UiUtil.visible(b.tvEmpty, shownStudents.isEmpty() && !b.progress.isShown());
        if (allStudents.isEmpty()) {
            b.tvEmpty.setText(Session.canEditStudents()
                    ? "No students yet.\nTap “Add student” or import a file."
                    : "No students yet.");
        } else {
            b.tvEmpty.setText("No students match your search.\nTry another keyword or clear the filters.");
        }

        String subtitle = allStudents.size() + " students · updated in realtime";
        if (!Session.canEditStudents()) subtitle += " · view only";
        b.tvSubtitle.setText(subtitle);
        int active = filter.getActiveCount();
        b.tvSummary.setText(shownStudents.size() + (shownStudents.size() == 1 ? " result" : " results")
                + (active > 0 ? " · " + active + " filter" + (active == 1 ? "" : "s") : ""));
        updateChips();
    }

    /** Chip text shows the chosen value; a chip is highlighted while its criterion is on. */
    private void updateChips() {
        if (b == null) return;
        setChip(b.chipClass, "Class", filter.className);
        setChip(b.chipFaculty, "Faculty", filter.faculty);
        setChip(b.chipGender, "Gender", filter.gender);
        String gpa = "";
        if (filter.gpaMin != null || filter.gpaMax != null) {
            gpa = "GPA " + (filter.gpaMin == null ? "0" : UiUtil.formatGpa(filter.gpaMin))
                    + "–" + (filter.gpaMax == null ? UiUtil.formatGpa(Student.MAX_GPA) : UiUtil.formatGpa(filter.gpaMax));
        }
        setChip(b.chipGpa, "GPA", gpa.isEmpty() ? "" : gpa);
    }

    private static void setChip(Chip chip, String name, String value) {
        boolean on = !value.isEmpty();
        chip.setText(on ? value : name);
        chip.setChecked(on);
    }

    /** Popup under "Sorted by": one radio item per sort option. */
    private void showSortMenu() {
        PopupMenu popup = new PopupMenu(requireContext(), b.tvSort);
        SortOption[] options = SortOption.values();
        for (SortOption option : options) {
            popup.getMenu().add(1, option.ordinal() + 1, option.ordinal(), option.label)
                    .setChecked(option == sort);
        }
        popup.getMenu().setGroupCheckable(1, true, true);
        popup.setOnMenuItemClickListener(item -> {
            SortOption chosen = options[item.getItemId() - 1];
            if (chosen != sort) {
                sort = chosen;
                b.tvSort.setText(sort.label);
                subscribe();
            }
            return true;
        });
        popup.show();
    }

    private void showFilterDialog() {
        DialogFilterBinding d = DialogFilterBinding.inflate(getLayoutInflater());

        // Classes and faculties that exist in the current list, sorted, without duplicates.
        TreeSet<String> classes = new TreeSet<>();
        TreeSet<String> faculties = new TreeSet<>();
        for (Student s : allStudents) {
            if (!s.getClassName().trim().isEmpty()) classes.add(s.getClassName());
            if (!s.getFaculty().trim().isEmpty()) faculties.add(s.getFaculty());
        }

        d.ddClass.setSimpleItems(withAny(new ArrayList<>(classes)));
        d.ddFaculty.setSimpleItems(withAny(new ArrayList<>(faculties)));
        d.ddGender.setSimpleItems(withAny(Student.GENDERS));
        d.ddClass.setText(filter.className.isEmpty() ? ANY : filter.className, false);
        d.ddFaculty.setText(filter.faculty.isEmpty() ? ANY : filter.faculty, false);
        d.ddGender.setText(filter.gender.isEmpty() ? ANY : filter.gender, false);
        d.edtGpaMin.setText(filter.gpaMin == null ? "" : String.valueOf(filter.gpaMin));
        d.edtGpaMax.setText(filter.gpaMax == null ? "" : String.valueOf(filter.gpaMax));

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Filter students")
                .setView(d.getRoot())
                .setPositiveButton("Apply", (dialog, which) -> {
                    filter.className = pick(UiUtil.text(d.ddClass));
                    filter.faculty = pick(UiUtil.text(d.ddFaculty));
                    filter.gender = pick(UiUtil.text(d.ddGender));
                    filter.gpaMin = number(UiUtil.text(d.edtGpaMin));
                    filter.gpaMax = number(UiUtil.text(d.edtGpaMax));
                    applyFilter();
                })
                .setNeutralButton("Reset", (dialog, which) -> {
                    filter.resetCriteria();
                    applyFilter();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static String[] withAny(List<String> values) {
        List<String> items = new ArrayList<>();
        items.add(ANY);
        items.addAll(values);
        return items.toArray(new String[0]);
    }

    /** "All" means: no criterion. */
    private static String pick(String text) {
        return text.equals(ANY) ? "" : text;
    }

    private static Double number(String text) {
        try {
            return Double.parseDouble(text.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ import / export

    private void chooseExportFormat() {
        if (shownStudents.isEmpty()) {
            UiUtil.toast(requireContext(), "There are no students to export.");
            return;
        }
        FileFormat[] formats = FileFormat.values();
        String[] labels = new String[formats.length];
        for (int i = 0; i < formats.length; i++) labels[i] = formats[i].label;

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Export " + shownStudents.size() + " students as")
                .setItems(labels, (dialog, which) -> {
                    FileFormat format = formats[which];
                    String name = FileIO.fileName("students", format);
                    if (format == FileFormat.CSV) {
                        exportCsvLauncher.launch(name);
                    } else {
                        exportXlsxLauncher.launch(name);
                    }
                })
                .show();
    }

    private void exportTo(Uri uri, FileFormat format) {
        Context ctx = requireContext().getApplicationContext();
        List<List<Object>> rows = StudentIO.toRows(shownStudents);
        Background.run(() -> {
            FileIO.writeRows(ctx, uri, format, "Students", rows);
            return null;
        })
                .addOnSuccessListener(v -> UiUtil.toast(ctx, "Exported " + (rows.size() - 1) + " students"))
                .addOnFailureListener(e -> showResult("Export failed", String.valueOf(e.getMessage())));
    }

    private void importFrom(Uri uri) {
        Context ctx = requireContext().getApplicationContext();
        if (b != null) UiUtil.visible(b.progress, true);

        Background.run(() -> StudentIO.fromRows(FileIO.readRows(ctx, uri)))
                .addOnSuccessListener(parsed -> {
                    if (parsed.getItems().isEmpty()) {
                        hideProgress();
                        String message = String.join("\n", parsed.getWarnings());
                        showResult("Import failed", message.isEmpty() ? "No valid rows found." : message);
                        return;
                    }
                    StudentRepository.importStudents(parsed.getItems())
                            .addOnSuccessListener(summary -> {
                                hideProgress();
                                StringBuilder details = new StringBuilder();
                                details.append("New students: ").append(summary.getAdded()).append("\n");
                                details.append("Updated (same Student ID): ").append(summary.getUpdated()).append("\n");
                                appendWarnings(details, parsed);
                                showResult("Import completed", details.toString());
                            })
                            .addOnFailureListener(e -> {
                                hideProgress();
                                showResult("Import failed", String.valueOf(e.getMessage()));
                            });
                })
                .addOnFailureListener(e -> {
                    hideProgress();
                    showResult("Import failed", String.valueOf(e.getMessage()));
                });
    }

    /** Adds at most 15 warnings to the import report. */
    static void appendWarnings(StringBuilder sb, ParseResult<?> parsed) {
        List<String> warnings = parsed.getWarnings();
        if (warnings.isEmpty()) return;
        sb.append("\nWarnings (").append(warnings.size()).append("):\n");
        sb.append(String.join("\n", warnings.subList(0, Math.min(15, warnings.size()))));
        if (warnings.size() > 15) sb.append("\n…");
    }

    private void hideProgress() {
        if (b != null) UiUtil.visible(b.progress, false);
    }

    private void showResult(String title, String message) {
        Context ctx = getContext();
        if (ctx == null) return;
        new MaterialAlertDialogBuilder(ctx)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("OK", null)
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
