package com.tdtu.studentmanagement.util;

import android.content.Context;
import android.net.Uri;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Reads/writes tables (list of rows) from/to a file chosen with the system file picker. */
public final class FileIO {

    /** MIME types accepted by the "open file" picker. */
    public static final String[] IMPORT_MIME_TYPES = {
            "text/csv", "text/comma-separated-values", "text/plain", "application/csv",
            XlsxUtil.MIME, "application/vnd.ms-excel", "application/octet-stream"
    };

    private FileIO() {
    }

    /** The format is detected from the content: an .xlsx file is a ZIP archive and starts with "PK". */
    public static List<List<String>> readRows(Context context, Uri uri) throws IOException {
        byte[] bytes;
        try (InputStream in = context.getContentResolver().openInputStream(uri)) {
            if (in == null) throw new IOException("Cannot open the selected file");
            bytes = readAll(in);
        }
        if (bytes.length >= 2 && bytes[0] == 'P' && bytes[1] == 'K') {
            return XlsxUtil.read(new ByteArrayInputStream(bytes));
        }
        if (bytes.length >= 2 && bytes[0] == (byte) 0xD0 && bytes[1] == (byte) 0xCF) {
            throw new IOException("Old Excel 97-2003 (.xls) files are not supported. Save the file as .xlsx or .csv.");
        }
        return CsvUtil.parse(new String(bytes, StandardCharsets.UTF_8));
    }

    public static void writeRows(Context context, Uri uri, FileFormat format, String sheetName,
                                 List<List<Object>> rows) throws IOException {
        try (OutputStream out = context.getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IOException("Cannot create the file");
            if (format == FileFormat.CSV) {
                // UTF-8 BOM so that Excel shows Vietnamese characters correctly.
                out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
                List<List<String>> text = new ArrayList<>();
                for (List<Object> row : rows) {
                    List<String> cells = new ArrayList<>();
                    for (Object value : row) cells.add(cellToString(value));
                    text.add(cells);
                }
                out.write(CsvUtil.write(text).getBytes(StandardCharsets.UTF_8));
            } else {
                XlsxUtil.write(out, sheetName, rows);
            }
        }
    }

    /** Suggested file name, e.g. "students_20231115_0930.xlsx". */
    public static String fileName(String prefix, FileFormat format) {
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(new Date());
        return prefix + "_" + stamp + "." + format.extension;
    }

    static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int n;
        while ((n = in.read(chunk)) != -1) buffer.write(chunk, 0, n);
        return buffer.toByteArray();
    }

    private static String cellToString(Object value) {
        if (value == null) return "";
        if (value instanceof Double) {
            double d = (Double) value;
            if (d == Math.floor(d) && !Double.isInfinite(d)) return String.valueOf((long) d);
        }
        return value.toString();
    }
}
