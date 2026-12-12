package com.tdtu.studentmanagement.data;

import com.tdtu.studentmanagement.util.TextUtil;

/**
 * Multi-criteria search. Firestore has no full-text search and needs a composite index for every
 * combination of filters, so the criteria are applied to the realtime list on the device.
 * Empty text / null number = criterion not used.
 */
public class StudentFilter {

    public String keyword = "";
    public String className = "";
    public String faculty = "";
    public String gender = "";
    public Double gpaMin = null;
    public Double gpaMax = null;

    /** Clears every criterion of the filter dialog but keeps the search keyword. */
    public void resetCriteria() {
        className = "";
        faculty = "";
        gender = "";
        gpaMin = null;
        gpaMax = null;
    }

    /** Number of criteria set in the filter dialog (the keyword is not counted). */
    public int getActiveCount() {
        int count = 0;
        if (!className.isEmpty()) count++;
        if (!faculty.isEmpty()) count++;
        if (!gender.isEmpty()) count++;
        if (gpaMin != null) count++;
        if (gpaMax != null) count++;
        return count;
    }

    public boolean matches(Student s) {
        if (!keyword.trim().isEmpty()) {
            String k = TextUtil.normalize(keyword);
            String haystack = TextUtil.normalize(s.getFullName()) + " "
                    + TextUtil.normalize(s.getStudentId()) + " "
                    + TextUtil.normalize(s.getEmail()) + " "
                    + TextUtil.normalize(s.getPhone()) + " "
                    + TextUtil.normalize(s.getClassName());
            if (!haystack.contains(k)) return false;
        }
        if (!className.isEmpty() && !s.getClassName().equalsIgnoreCase(className)) return false;
        if (!faculty.isEmpty() && !s.getFaculty().equalsIgnoreCase(faculty)) return false;
        if (!gender.isEmpty() && !s.getGender().equalsIgnoreCase(gender)) return false;
        if (gpaMin != null && s.getGpa() < gpaMin) return false;
        if (gpaMax != null && s.getGpa() > gpaMax) return false;
        return true;
    }
}
