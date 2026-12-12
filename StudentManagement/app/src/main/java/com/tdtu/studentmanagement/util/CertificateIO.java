package com.tdtu.studentmanagement.util;

import com.tdtu.studentmanagement.data.Certificate;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Converts between Certificate objects and table rows (CSV / Excel). */
public final class CertificateIO {

    public static final List<String> HEADERS = Collections.unmodifiableList(Arrays.asList(
            "Name", "Issuer", "IssueDate", "ExpiryDate", "Result"));

    private static final Map<String, List<String>> ALIASES = new HashMap<>();

    static {
        ALIASES.put("name", Arrays.asList("name", "certificate", "certificatename", "tenchungchi", "chungchi"));
        ALIASES.put("issuer", Arrays.asList("issuer", "organization", "issuedby", "donvicap", "noicap"));
        ALIASES.put("issueDate", Arrays.asList("issuedate", "dateissued", "issued", "ngaycap"));
        ALIASES.put("expiryDate", Arrays.asList("expirydate", "expiry", "expirationdate", "expires", "ngayhethan"));
        ALIASES.put("result", Arrays.asList("result", "score", "grade", "ketqua", "diem"));
    }

    private CertificateIO() {
    }

    public static List<List<Object>> toRows(List<Certificate> list) {
        List<List<Object>> rows = new ArrayList<>();
        rows.add(new ArrayList<Object>(HEADERS));
        for (Certificate c : list) {
            rows.add(Arrays.<Object>asList(c.getName(), c.getIssuer(), c.getIssueDate(),
                    c.getExpiryDate(), c.getResult()));
        }
        return rows;
    }

    public static ParseResult<Certificate> fromRows(List<List<String>> rows) {
        List<Certificate> items = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        if (rows.isEmpty()) {
            warnings.add("The file is empty.");
            return new ParseResult<>(items, warnings);
        }
        TableIndex index = new TableIndex(rows.get(0), ALIASES);
        if (!index.has("name")) {
            warnings.add("Column Name is required. Expected header: " + String.join(", ", HEADERS));
            return new ParseResult<>(items, warnings);
        }

        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            int line = i + 1;
            String name = index.cell(row, "name");
            if (name.isEmpty()) {
                warnings.add("Row " + line + ": skipped (missing certificate name)");
                continue;
            }
            items.add(new Certificate(
                    "",
                    name,
                    index.cell(row, "issuer"),
                    date(index, row, "issueDate", "issue date", line, warnings),
                    date(index, row, "expiryDate", "expiry date", line, warnings),
                    index.cell(row, "result")
            ));
        }
        return new ParseResult<>(items, warnings);
    }

    private static String date(TableIndex index, List<String> row, String key, String label, int line,
                               List<String> warnings) {
        String raw = index.cell(row, key);
        String iso = DateUtil.parseFlexible(raw);
        if (iso == null) {
            warnings.add("Row " + line + ": invalid " + label + " \"" + raw + "\" (left empty)");
            return "";
        }
        return iso;
    }
}
