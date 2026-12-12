package com.tdtu.studentmanagement.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.Objects;

/** Document: users/{uid}/loginHistory/{autoId} */
public class LoginRecord {

    private final String id;
    private final Timestamp time;
    private final String device;
    private final boolean success;
    private final String note;

    public LoginRecord(String id, Timestamp time, String device, boolean success, String note) {
        this.id = id;
        this.time = time;
        this.device = device;
        this.success = success;
        this.note = note;
    }

    public static LoginRecord from(DocumentSnapshot doc) {
        Boolean success = doc.getBoolean("success");
        String device = doc.getString("device");
        String note = doc.getString("note");
        return new LoginRecord(
                doc.getId(),
                doc.getTimestamp("time"),
                device == null ? "" : device,
                success == null || success,
                note == null ? "" : note
        );
    }

    public String getId() { return id; }
    public Timestamp getTime() { return time; }
    public String getDevice() { return device; }
    public boolean isSuccess() { return success; }
    public String getNote() { return note; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof LoginRecord)) return false;
        LoginRecord r = (LoginRecord) o;
        return success == r.success && id.equals(r.id) && Objects.equals(time, r.time)
                && device.equals(r.device) && note.equals(r.note);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, time, device, success, note);
    }
}
