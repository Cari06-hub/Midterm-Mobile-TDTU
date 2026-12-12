package com.tdtu.studentmanagement.data;

/** Sort options. Sorting is done by Firestore itself with orderBy(). */
public enum SortOption {
    NAME_ASC("fullName", false, "Name (A → Z)"),
    NAME_DESC("fullName", true, "Name (Z → A)"),
    ID_ASC("studentId", false, "Student ID (ascending)"),
    ID_DESC("studentId", true, "Student ID (descending)"),
    GPA_DESC("gpa", true, "GPA (high → low)"),
    GPA_ASC("gpa", false, "GPA (low → high)"),
    DOB_ASC("dob", false, "Date of birth (oldest first)"),
    DOB_DESC("dob", true, "Date of birth (youngest first)"),
    NEWEST("createdAt", true, "Recently added");

    public final String field;
    public final boolean descending;
    public final String label;

    SortOption(String field, boolean descending, String label) {
        this.field = field;
        this.descending = descending;
        this.label = label;
    }
}
