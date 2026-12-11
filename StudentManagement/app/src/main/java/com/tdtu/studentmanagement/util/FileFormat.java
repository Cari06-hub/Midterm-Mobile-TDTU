package com.tdtu.studentmanagement.util;

/** File formats for import / export. */
public enum FileFormat {
    CSV("text/csv", "csv", "CSV (.csv)"),
    XLSX(XlsxUtil.MIME, "xlsx", "Excel (.xlsx)");

    public final String mime;
    public final String extension;
    public final String label;

    FileFormat(String mime, String extension, String label) {
        this.mime = mime;
        this.extension = extension;
        this.label = label;
    }
}
