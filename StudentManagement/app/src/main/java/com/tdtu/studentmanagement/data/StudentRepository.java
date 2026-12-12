package com.tdtu.studentmanagement.data;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.SetOptions;
import com.google.firebase.firestore.WriteBatch;
import com.tdtu.studentmanagement.util.Background;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** All reads/writes of the "students" collection and the "certificates" sub-collection. */
public final class StudentRepository {

    /** Firestore allows at most 500 operations in one batch. */
    private static final int BATCH_SIZE = 400;

    private StudentRepository() {
    }

    private static FirebaseFirestore db() {
        return FirebaseFirestore.getInstance();
    }

    private static CollectionReference students() {
        return db().collection("students");
    }

    private static CollectionReference certificates(String studentDocId) {
        return students().document(studentDocId).collection("certificates");
    }

    // ------------------------------------------------------------------ students

    /** Realtime list of all students, sorted by Firestore. */
    public static ListenerRegistration listenStudents(SortOption sort,
                                                      Consumer<List<Student>> onChange,
                                                      Consumer<Exception> onError) {
        Query.Direction direction = sort.descending ? Query.Direction.DESCENDING : Query.Direction.ASCENDING;
        return students().orderBy(sort.field, direction).addSnapshotListener((snap, err) -> {
            if (err != null) {
                onError.accept(err);
            } else if (snap != null) {
                List<Student> list = new ArrayList<>();
                for (DocumentSnapshot doc : snap.getDocuments()) list.add(Student.from(doc));
                onChange.accept(list);
            }
        });
    }

    /** Realtime listener on one student. Passes null when the student is deleted. */
    public static ListenerRegistration listenStudent(String docId, Consumer<Student> onChange,
                                                     Consumer<Exception> onError) {
        return students().document(docId).addSnapshotListener((snap, err) -> {
            if (err != null) {
                onError.accept(err);
            } else if (snap != null) {
                onChange.accept(snap.exists() ? Student.from(snap) : null);
            }
        });
    }

    /** Result is null when the student does not exist. */
    public static Task<Student> getStudent(String docId) {
        return students().document(docId).get().continueWith(task -> {
            DocumentSnapshot doc = task.getResult();
            return doc.exists() ? Student.from(doc) : null;
        });
    }

    /** Student ID must be unique. exceptDocId is the student being edited (null when adding). */
    public static Task<Boolean> isStudentIdTaken(String studentId, String exceptDocId) {
        return students().whereEqualTo("studentId", studentId).get().continueWith(task -> {
            for (DocumentSnapshot doc : task.getResult().getDocuments()) {
                if (!doc.getId().equals(exceptDocId)) return true;
            }
            return false;
        });
    }

    public static Task<Void> addStudent(Student student) {
        Map<String, Object> data = student.toMap();
        data.put("createdAt", FieldValue.serverTimestamp());
        data.put("updatedAt", FieldValue.serverTimestamp());
        return students().document().set(data);
    }

    public static Task<Void> updateStudent(String docId, Student student) {
        Map<String, Object> data = student.toMap();
        data.put("updatedAt", FieldValue.serverTimestamp());
        return students().document(docId).set(data, SetOptions.merge());
    }

    /** Deletes the student together with all of its certificates. */
    public static Task<Void> deleteStudent(String docId) {
        return Background.run(() -> {
            QuerySnapshot certs = Background.await(certificates(docId).get());
            deleteInBatches(certs.getDocuments());
            Background.await(students().document(docId).delete());
            return null;
        });
    }

    /** Deletes documents with batched writes. Call it only inside Background.run. */
    static void deleteInBatches(List<DocumentSnapshot> docs) throws Exception {
        for (int start = 0; start < docs.size(); start += BATCH_SIZE) {
            WriteBatch batch = db().batch();
            for (DocumentSnapshot doc : docs.subList(start, Math.min(start + BATCH_SIZE, docs.size()))) {
                batch.delete(doc.getReference());
            }
            Background.await(batch.commit());
        }
    }

    /**
     * Import: a row whose Student ID already exists updates that student, otherwise a new student
     * is added. Uses batched writes.
     */
    public static Task<ImportSummary> importStudents(List<Student> list) {
        return Background.run(() -> {
            // Student ID -> document id of the students already in Firestore.
            Map<String, String> existing = new HashMap<>();
            for (DocumentSnapshot doc : Background.await(students().get()).getDocuments()) {
                String studentId = doc.getString("studentId");
                existing.put(studentId == null ? "" : studentId, doc.getId());
            }
            // When the file has the same Student ID twice, the last row wins.
            Map<String, Student> unique = new LinkedHashMap<>();
            for (Student s : list) unique.put(s.getStudentId(), s);
            List<Student> rows = new ArrayList<>(unique.values());

            int added = 0;
            int updated = 0;
            for (int start = 0; start < rows.size(); start += BATCH_SIZE) {
                WriteBatch batch = db().batch();
                for (Student s : rows.subList(start, Math.min(start + BATCH_SIZE, rows.size()))) {
                    Map<String, Object> data = s.toMap();
                    data.put("updatedAt", FieldValue.serverTimestamp());
                    String docId = existing.get(s.getStudentId());
                    if (docId != null) {
                        batch.set(students().document(docId), data, SetOptions.merge());
                        updated++;
                    } else {
                        data.put("createdAt", FieldValue.serverTimestamp());
                        batch.set(students().document(), data);
                        added++;
                    }
                }
                Background.await(batch.commit());
            }
            return new ImportSummary(added, updated);
        });
    }

    // ------------------------------------------------------------------ certificates

    public static ListenerRegistration listenCertificates(String studentDocId,
                                                          Consumer<List<Certificate>> onChange,
                                                          Consumer<Exception> onError) {
        return certificates(studentDocId)
                .orderBy("issueDate", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, err) -> {
                    if (err != null) {
                        onError.accept(err);
                    } else if (snap != null) {
                        List<Certificate> list = new ArrayList<>();
                        for (DocumentSnapshot doc : snap.getDocuments()) list.add(Certificate.from(doc));
                        onChange.accept(list);
                    }
                });
    }

    public static Task<Void> addCertificate(String studentDocId, Certificate c) {
        Map<String, Object> data = c.toMap();
        data.put("createdAt", FieldValue.serverTimestamp());
        return certificates(studentDocId).document().set(data);
    }

    public static Task<Void> updateCertificate(String studentDocId, Certificate c) {
        return certificates(studentDocId).document(c.getId()).set(c.toMap(), SetOptions.merge());
    }

    public static Task<Void> deleteCertificate(String studentDocId, String certId) {
        return certificates(studentDocId).document(certId).delete();
    }

    /** Adds every certificate of the list to the student. Result = number of certificates added. */
    public static Task<Integer> importCertificates(String studentDocId, List<Certificate> list) {
        return Background.run(() -> {
            for (int start = 0; start < list.size(); start += BATCH_SIZE) {
                WriteBatch batch = db().batch();
                for (Certificate c : list.subList(start, Math.min(start + BATCH_SIZE, list.size()))) {
                    Map<String, Object> data = c.toMap();
                    data.put("createdAt", FieldValue.serverTimestamp());
                    batch.set(certificates(studentDocId).document(), data);
                }
                Background.await(batch.commit());
            }
            return list.size();
        });
    }
}
