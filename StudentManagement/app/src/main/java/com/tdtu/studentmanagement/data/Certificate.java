package com.tdtu.studentmanagement.data;

import com.google.firebase.firestore.DocumentSnapshot;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** Document: students/{studentDocId}/certificates/{autoId} */
public class Certificate {

    private final String id;
    private final String name;
    private final String issuer;
    private final String issueDate;
    private final String expiryDate;
    private final String result;

    public Certificate(String id, String name, String issuer, String issueDate, String expiryDate,
                       String result) {
        this.id = id;
        this.name = name;
        this.issuer = issuer;
        this.issueDate = issueDate;
        this.expiryDate = expiryDate;
        this.result = result;
    }

    public static Certificate from(DocumentSnapshot doc) {
        return new Certificate(
                doc.getId(),
                orEmpty(doc.getString("name")),
                orEmpty(doc.getString("issuer")),
                orEmpty(doc.getString("issueDate")),
                orEmpty(doc.getString("expiryDate")),
                orEmpty(doc.getString("result"))
        );
    }

    public Map<String, Object> toMap() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("issuer", issuer);
        map.put("issueDate", issueDate);
        map.put("expiryDate", expiryDate);
        map.put("result", result);
        return map;
    }

    private static String orEmpty(String s) {
        return s == null ? "" : s;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getIssuer() { return issuer; }
    public String getIssueDate() { return issueDate; }
    public String getExpiryDate() { return expiryDate; }
    public String getResult() { return result; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Certificate)) return false;
        Certificate c = (Certificate) o;
        return id.equals(c.id) && name.equals(c.name) && issuer.equals(c.issuer)
                && issueDate.equals(c.issueDate) && expiryDate.equals(c.expiryDate)
                && result.equals(c.result);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, issuer, issueDate, expiryDate, result);
    }
}
