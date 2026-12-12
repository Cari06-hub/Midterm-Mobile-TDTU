package com.tdtu.studentmanagement.util;

import java.util.ArrayList;
import java.util.List;

/** Small CSV reader/writer (RFC 4180: quoted fields, "" inside quotes, line breaks inside quotes). */
public final class CsvUtil {

    private CsvUtil() {
    }

    public static String write(List<List<String>> rows) {
        StringBuilder sb = new StringBuilder();
        for (List<String> row : rows) {
            for (int i = 0; i < row.size(); i++) {
                if (i > 0) sb.append(',');
                sb.append(escape(row.get(i)));
            }
            sb.append("\r\n");
        }
        return sb.toString();
    }

    private static String escape(String value) {
        boolean needsQuotes = value.indexOf(',') >= 0 || value.indexOf('"') >= 0
                || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0 || value.indexOf(';') >= 0;
        return needsQuotes ? "\"" + value.replace("\"", "\"\"") + "\"" : value;
    }

    /** Accepts comma- or semicolon-separated files (Excel in Vietnamese locale saves with ';'). */
    public static List<List<String>> parse(String text) {
        String src = text.startsWith("\uFEFF") ? text.substring(1) : text;
        int lineEnd = src.indexOf('\n');
        String firstLine = lineEnd >= 0 ? src.substring(0, lineEnd) : src;
        char delimiter = count(firstLine, ';') > count(firstLine, ',') ? ';' : ',';

        List<List<String>> rows = new ArrayList<>();
        List<String> row = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        int i = 0;
        while (i < src.length()) {
            char c = src.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < src.length() && src.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == delimiter) {
                row.add(field.toString());
                field.setLength(0);
            } else if (c == '\n') {
                row.add(field.toString());
                field.setLength(0);
                rows.add(row);
                row = new ArrayList<>();
            } else if (c != '\r') {
                field.append(c);
            }
            i++;
        }
        if (field.length() > 0 || !row.isEmpty()) {
            row.add(field.toString());
            rows.add(row);
        }

        // Drop empty lines.
        List<List<String>> result = new ArrayList<>();
        for (List<String> r : rows) {
            for (String cell : r) {
                if (!cell.trim().isEmpty()) {
                    result.add(r);
                    break;
                }
            }
        }
        return result;
    }

    private static int count(String s, char c) {
        int n = 0;
        for (int i = 0; i < s.length(); i++) if (s.charAt(i) == c) n++;
        return n;
    }
}
