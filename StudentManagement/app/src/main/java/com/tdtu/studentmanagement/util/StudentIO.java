package com.tdtu.studentmanagement.util;

import com.tdtu.studentmanagement.data.Student;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Converts between Student objects and table rows (CSV / Excel). */
public final class StudentIO {

    public static final List<String> HEADERS = Collections.unmodifiableList(Arrays.asList(
            "StudentID", "FullName", "DOB", "Gender", "Email", "Phone", "Class", "Faculty", "GPA", "Address"));

    private static final Map<String, List<String>> ALIASES = new HashMap<>();

    static {
        ALIASES.put("studentId", Arrays.asList("studentid", "mssv", "id", "studentcode", "masv", "masosinhvien"));
        ALIASES.put("fullName", Arrays.asList("fullname", "name", "hoten", "hovaten", "studentname"));
        ALIASES.put("dob", Arrays.asList("dob", "dateofbirth", "birthday", "birthdate", "ngaysinh"));
        ALIASES.put("gender", Arrays.asList("gender", "sex", "gioitinh"));
        ALIASES.put("email", Arrays.asList("email", "mail"));
        ALIASES.put("phone", Arrays.asList("phone", "phonenumber", "sdt", "sodienthoai", "mobile"));
        ALIASES.put("className", Arrays.asList("class", "classname", "lop"));
        ALIASES.put("faculty", Arrays.asList("faculty", "khoa", "department"));
        ALIASES.put("gpa", Arrays.asList("gpa", "diemtb", "dtb"));
        ALIASES.put("address", Arrays.asList("address", "diachi"));
    }

    private StudentIO() {
    }

    public static List<List<Object>> toRows(List<Student> students) {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(new ArrayList<Object>(HEADERS));
        for (Student s : students) {
            rows.add(Arrays.<Object>asList(s.getStudentId(), s.getFullName(), s.getDob(), s.getGender(),
                    s.getEmail(), s.getPhone(), s.getClassName(), s.getFaculty(), s.getGpa(), s.getAddress()));
        }
        return rows;
    }

    public static ParseResult<Student> fromRows(List<List<String>> rows) {
        List<Student> items = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (rows.isEmpty()) {
            warnings.add("The file is empty.");
            return new ParseResult<>(items, warnings);
        }
        TableIndex index = new TableIndex(rows.get(0), ALIASES);
        if (!index.has("studentId") || !index.has("fullName")) {
            warnings.add("Columns StudentID and FullName are required. Expected header: "
                    + String.join(", ", HEADERS));
            return new ParseResult<>(items, warnings);
        }

        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            int line = i + 1;
            String studentId = index.cell(row, "studentId");
            String fullName = index.cell(row, "fullName");
            if (studentId.isEmpty() || fullName.isEmpty()) {
                warnings.add("Row " + line + ": skipped (missing Student ID or Full Name)");
                continue;
            }

            String dobRaw = index.cell(row, "dob");
            String dob = DateUtil.parseFlexible(dobRaw);
            if (dob == null) {
                warnings.add("Row " + line + ": invalid date of birth \"" + dobRaw + "\" (left empty)");
                dob = "";
            }

            String gpaRaw = index.cell(row, "gpa").replace(',', '.');
            double gpa = 0.0;
            if (!gpaRaw.isEmpty()) {
                try {
                    gpa = Double.parseDouble(gpaRaw);
                } catch (NumberFormatException e) {
                    warnings.add("Row " + line + ": invalid GPA \"" + gpaRaw + "\" (set to 0)");
                }
            }
            if (gpa < 0 || gpa > Student.MAX_GPA) {
                warnings.add("Row " + line + ": GPA " + gpa + " is outside 0–" + Student.MAX_GPA + " (adjusted)");
                gpa = Math.max(0.0, Math.min(Student.MAX_GPA, gpa));
            }

            items.add(new Student(
                    studentId,
                    fullName,
                    dob,
                    normalizeGender(index.cell(row, "gender")),
                    index.cell(row, "email"),
                    index.cell(row, "phone"),
                    index.cell(row, "className"),
                    index.cell(row, "faculty"),
                    gpa,
                    index.cell(row, "address")
            ));
        }
        return new ParseResult<>(items, warnings);
    }

    private static String normalizeGender(String raw) {
        switch (TextUtil.normalize(raw)) {
            case "":
                return "";
            case "male":
            case "m":
            case "nam":
                return "Male";
            case "female":
            case "f":
            case "nu":
                return "Female";
            default:
                return "Other";
        }
    }
}
