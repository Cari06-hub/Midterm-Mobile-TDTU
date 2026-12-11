package com.tdtu.studentmanagement.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Document: users/{uid} */
public class AppUser {

    private final String uid;
    private final String email;
    private final String name;
    private final int age;
    private final String phone;
    private final String role;
    private final String status;
    private final String avatarBase64;
    private final Timestamp createdAt;

    public AppUser(String uid, String email, String name, int age, String phone,
                   String role, String status, String avatarBase64, Timestamp createdAt) {
        this.uid = uid;
        this.email = email;
        this.name = name;
        this.age = age;
        this.phone = phone;
        this.role = role;
        this.status = status;
        this.avatarBase64 = avatarBase64;
        this.createdAt = createdAt;
    }

    /** A new user that is not saved yet (no uid, no picture). */
    public AppUser(String email, String name, int age, String phone, String role, String status) {
        this("", email, name, age, phone, role, status, "", null);
    }

    public static AppUser from(DocumentSnapshot doc) {
        Long age = doc.getLong("age");
        return new AppUser(
                doc.getId(),
                orEmpty(doc.getString("email")),
                orEmpty(doc.getString("name")),
                age == null ? 0 : age.intValue(),
                orEmpty(doc.getString("phone")),
                orDefault(doc.getString("role"), Roles.EMPLOYEE),
                orDefault(doc.getString("status"), UserStatus.NORMAL),
                orEmpty(doc.getString("avatarBase64")),
                doc.getTimestamp("createdAt")
        );
    }

    /** Fields written to Firestore (uid is the document id, so it is not stored). */
    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("email", email);
        map.put("name", name);
        map.put("age", age);
        map.put("phone", phone);
        map.put("role", role);
        map.put("status", status);
        map.put("avatarBase64", avatarBase64);
        return map;
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    private static String orDefault(String s, String fallback) {
        return s == null ? fallback : s;
    }

    public String getUid() { return uid; }
    public String getEmail() { return email; }
    public String getName() { return name; }
    public int getAge() { return age; }
    public String getPhone() { return phone; }
    public String getRole() { return role; }
    public String getStatus() { return status; }
    public String getAvatarBase64() { return avatarBase64; }
    public Timestamp getCreatedAt() { return createdAt; }

    public boolean isAdmin() {
        return Roles.ADMIN.equals(role);
    }

    public boolean isLocked() {
        return UserStatus.LOCKED.equals(status);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AppUser)) return false;
        AppUser u = (AppUser) o;
        return age == u.age && uid.equals(u.uid) && email.equals(u.email) && name.equals(u.name)
                && phone.equals(u.phone) && role.equals(u.role) && status.equals(u.status)
                && avatarBase64.equals(u.avatarBase64) && Objects.equals(createdAt, u.createdAt);
    }

    @Override
    public int hashCode() {
        return Objects.hash(uid, email, name, age, phone, role, status, avatarBase64, createdAt);
    }
}
