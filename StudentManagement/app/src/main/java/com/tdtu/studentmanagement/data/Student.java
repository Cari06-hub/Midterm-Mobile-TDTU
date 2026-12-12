package com.tdtu.studentmanagement.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Document: students/{autoId}. Dates are stored as "yyyy-MM-dd" so they sort correctly. */
public class Student {

    /** GPA scale used by the app. Change to 10.0 if your faculty uses the 10-point scale. */
    public static final double MAX_GPA = 4.0;
    public static final List<String> GENDERS =
            Collections.unmodifiableList(Arrays.asList("Male", "Female", "Other"));

    private final String id;
    private final String studentId;
    private final String fullName;
    private final String dob;
    private final String gender;
    private final String email;
    private final String phone;
    private final String className;
    private final String faculty;
    private final double gpa;
    private final String address;
    private final Timestamp createdAt;
    private final Timestamp updatedAt;

    public Student(String id, String studentId, String fullName, String dob, String gender,
                   String email, String phone, String className, String faculty, double gpa,
                   String address, Timestamp createdAt, Timestamp updatedAt) {
        this.id = id;
        this.studentId = studentId;
        this.fullName = fullName;
        this.dob = dob;
        this.gender = gender;
        this.email = email;
        this.phone = phone;
        this.className = className;
        this.faculty = faculty;
        this.gpa = gpa;
        this.address = address;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    /** A student typed in a form or read from a file (not saved yet). */
    public Student(String studentId, String fullName, String dob, String gender, String email,
                   String phone, String className, String faculty, double gpa, String address) {
        this("", studentId, fullName, dob, gender, email, phone, className, faculty, gpa, address,
                null, null);
    }

    public static Student from(DocumentSnapshot doc) {
        Double gpa = doc.getDouble("gpa");
        return new Student(
                doc.getId(),
                orEmpty(doc.getString("studentId")),
                orEmpty(doc.getString("fullName")),
                orEmpty(doc.getString("dob")),
                orEmpty(doc.getString("gender")),
                orEmpty(doc.getString("email")),
                orEmpty(doc.getString("phone")),
                orEmpty(doc.getString("className")),
                orEmpty(doc.getString("faculty")),
                gpa == null ? 0.0 : gpa,
                orEmpty(doc.getString("address")),
                doc.getTimestamp("createdAt"),
                doc.getTimestamp("updatedAt")
        );
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("studentId", studentId);
        map.put("fullName", fullName);
        map.put("dob", dob);
        map.put("gender", gender);
        map.put("email", email);
        map.put("phone", phone);
        map.put("className", className);
        map.put("faculty", faculty);
        map.put("gpa", gpa);
        map.put("address", address);
        return map;
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    public String getId() { return id; }
    public String getStudentId() { return studentId; }
    public String getFullName() { return fullName; }
    public String getDob() { return dob; }
    public String getGender() { return gender; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public String getClassName() { return className; }
    public String getFaculty() { return faculty; }
    public double getGpa() { return gpa; }
    public String getAddress() { return address; }
    public Timestamp getCreatedAt() { return createdAt; }
    public Timestamp getUpdatedAt() { return updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Student)) return false;
        Student s = (Student) o;
        return Double.compare(gpa, s.gpa) == 0 && id.equals(s.id) && studentId.equals(s.studentId)
                && fullName.equals(s.fullName) && dob.equals(s.dob) && gender.equals(s.gender)
                && email.equals(s.email) && phone.equals(s.phone) && className.equals(s.className)
                && faculty.equals(s.faculty) && address.equals(s.address)
                && Objects.equals(createdAt, s.createdAt) && Objects.equals(updatedAt, s.updatedAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, studentId, fullName, dob, gender, email, phone, className, faculty,
                gpa, address, createdAt, updatedAt);
    }
}
