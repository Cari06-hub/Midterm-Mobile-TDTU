package com.tdtu.studentmanagement.util;

import android.util.Xml;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Minimal Excel (.xlsx) reader and writer without any external library.
 * An .xlsx file is a ZIP archive of XML files (Office Open XML), so java.util.zip and the
 * XmlPullParser built into Android are enough. Apache POI would add ~10 MB to the app.
 */
public final class XlsxUtil {

    public static final String MIME = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    private XlsxUtil() {
    }

    // ================================================================= WRITE

    public static void write(OutputStream out, String sheetName, List<List<Object>> rows) throws IOException {
        ZipOutputStream zip = new ZipOutputStream(out);
        put(zip, "[Content_Types].xml", CONTENT_TYPES);
        put(zip, "_rels/.rels", ROOT_RELS);
        put(zip, "xl/workbook.xml", workbook(sheetName));
        put(zip, "xl/_rels/workbook.xml.rels", WORKBOOK_RELS);
        put(zip, "xl/styles.xml", STYLES);
        put(zip, "xl/worksheets/sheet1.xml", sheet(rows));
        zip.finish();
        zip.flush();
    }

    private static void put(ZipOutputStream zip, String name, String content) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(content.getBytes(StandardCharsets.UTF_8));
        zip.closeEntry();
    }

    private static String sheet(List<List<Object>> rows) {
        int columns = 1;
        for (List<Object> row : rows) columns = Math.max(columns, row.size());

        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>");
        sb.append("<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">");
        sb.append("<cols><col min=\"1\" max=\"").append(columns).append("\" width=\"22\" customWidth=\"1\"/></cols>");
        sb.append("<sheetData>");
        for (int r = 0; r < rows.size(); r++) {
            int rowNumber = r + 1;
            String style = r == 0 ? " s=\"1\"" : ""; // the first row is the bold header
            sb.append("<row r=\"").append(rowNumber).append("\">");
            List<Object> row = rows.get(r);
            for (int c = 0; c < row.size(); c++) {
                Object value = row.get(c);
                if (value == null) continue;
                String ref = columnName(c) + rowNumber;
                if (value instanceof Number) {
                    sb.append("<c r=\"").append(ref).append("\"").append(style).append("><v>")
                            .append(value).append("</v></c>");
                } else {
                    sb.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"").append(style)
                            .append("><is><t xml:space=\"preserve\">").append(escape(value.toString()))
                            .append("</t></is></c>");
                }
            }
            sb.append("</row>");
        }
        sb.append("</sheetData></worksheet>");
        return sb.toString();
    }

    private static String workbook(String sheetName) {
        String safe = sheetName.length() > 31 ? sheetName.substring(0, 31) : sheetName;
        String name = escape(safe.replaceAll("[\\[\\]:*?/\\\\]", " "));
        return "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<workbook xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\">"
                + "<sheets><sheet name=\"" + name + "\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>";
    }

    /** 0 -> A, 25 -> Z, 26 -> AA */
    private static String columnName(int index) {
        int n = index + 1;
        StringBuilder sb = new StringBuilder();
        while (n > 0) {
            int rem = (n - 1) % 26;
            sb.insert(0, (char) ('A' + rem));
            n = (n - 1) / 26;
        }
        return sb.toString();
    }

    private static String escape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&': sb.append("&amp;"); break;
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '"': sb.append("&quot;"); break;
                case '\t':
                case '\n':
                case '\r': sb.append(ch); break;
                default:
                    if (ch >= 0x20) sb.append(ch); // drop characters that are invalid in XML
            }
        }
        return sb.toString();
    }

    private static final String CONTENT_TYPES =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                    + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                    + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                    + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                    + "<Override PartName=\"/xl/worksheets/sheet1.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>"
                    + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>"
                    + "</Types>";

    private static final String ROOT_RELS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" Target=\"xl/workbook.xml\"/>"
                    + "</Relationships>";

    private static final String WORKBOOK_RELS =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                    + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet\" Target=\"worksheets/sheet1.xml\"/>"
                    + "<Relationship Id=\"rId2\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles\" Target=\"styles.xml\"/>"
                    + "</Relationships>";

    /** Style 0 = normal, style 1 = bold header with a coloured fill. */
    private static final String STYLES =
            "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                    + "<styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                    + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font>"
                    + "<font><b/><sz val=\"11\"/><color rgb=\"FFFFFFFF\"/><name val=\"Calibri\"/></font></fonts>"
                    + "<fills count=\"3\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill>"
                    + "<fill><patternFill patternType=\"solid\"><fgColor rgb=\"FF3949AB\"/><bgColor indexed=\"64\"/></patternFill></fill></fills>"
                    + "<borders count=\"1\"><border><left/><right/><top/><bottom/><diagonal/></border></borders>"
                    + "<cellStyleXfs count=\"1\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\"/></cellStyleXfs>"
                    + "<cellXfs count=\"2\"><xf numFmtId=\"0\" fontId=\"0\" fillId=\"0\" borderId=\"0\" xfId=\"0\"/>"
                    + "<xf numFmtId=\"0\" fontId=\"1\" fillId=\"2\" borderId=\"0\" xfId=\"0\" applyFont=\"1\" applyFill=\"1\"/></cellXfs>"
                    + "<cellStyles count=\"1\"><cellStyle name=\"Normal\" xfId=\"0\" builtinId=\"0\"/></cellStyles>"
                    + "</styleSheet>";

    // ================================================================= READ

    /** Returns the cells of the first worksheet as text. */
    public static List<List<String>> read(InputStream input) throws IOException {
        Map<String, byte[]> entries = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(input)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (name.equals("xl/sharedStrings.xml") || name.startsWith("xl/worksheets/sheet")) {
                    entries.put(name, FileIO.readAll(zip));
                }
            }
        }

        try {
            byte[] sharedXml = entries.get("xl/sharedStrings.xml");
            List<String> shared = sharedXml == null ? new ArrayList<>() : parseSharedStrings(sharedXml);

            String sheetKey = "xl/worksheets/sheet1.xml";
            if (!entries.containsKey(sheetKey)) {
                sheetKey = null;
                for (String key : entries.keySet()) {
                    if (key.startsWith("xl/worksheets/sheet") && key.endsWith(".xml")
                            && (sheetKey == null || key.compareTo(sheetKey) < 0)) {
                        sheetKey = key;
                    }
                }
                if (sheetKey == null) throw new IOException("No worksheet found in this Excel file");
            }
            return parseSheet(entries.get(sheetKey), shared);
        } catch (XmlPullParserException e) {
            throw new IOException("This Excel file cannot be read: " + e.getMessage(), e);
        }
    }

    private static XmlPullParser newParser(byte[] bytes) throws XmlPullParserException {
        XmlPullParser parser = Xml.newPullParser();
        parser.setInput(new ByteArrayInputStream(bytes), "UTF-8");
        return parser;
    }

    /** Tag name without a namespace prefix ("x:row" -> "row"). */
    private static String tag(XmlPullParser parser) {
        String name = parser.getName();
        int colon = name.indexOf(':');
        return colon >= 0 ? name.substring(colon + 1) : name;
    }

    private static List<String> parseSharedStrings(byte[] bytes) throws XmlPullParserException, IOException {
        XmlPullParser parser = newParser(bytes);
        List<String> list = new ArrayList<>();
        StringBuilder current = null;
        boolean inText = false;
        boolean inPhonetic = false;
        int event = parser.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                String tag = tag(parser);
                if (tag.equals("si")) current = new StringBuilder();
                else if (tag.equals("t")) inText = true;
                else if (tag.equals("rPh")) inPhonetic = true;
            } else if (event == XmlPullParser.END_TAG) {
                String tag = tag(parser);
                if (tag.equals("si")) {
                    list.add(current == null ? "" : current.toString());
                    current = null;
                } else if (tag.equals("t")) {
                    inText = false;
                } else if (tag.equals("rPh")) {
                    inPhonetic = false;
                }
            } else if (event == XmlPullParser.TEXT && inText && !inPhonetic && current != null) {
                current.append(parser.getText());
            }
            event = parser.next();
        }
        return list;
    }

    private static List<List<String>> parseSheet(byte[] bytes, List<String> shared)
            throws XmlPullParserException, IOException {
        XmlPullParser parser = newParser(bytes);
        TreeMap<Integer, Map<Integer, String>> rows = new TreeMap<>();
        Map<Integer, String> currentRow = null;
        int rowIndex = -1;
        int nextCol = 0;
        int colIndex = 0;
        String cellType = "";
        StringBuilder value = new StringBuilder();
        boolean inValue = false;

        int event = parser.getEventType();
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                String tag = tag(parser);
                if (tag.equals("row")) {
                    Integer r = toInt(parser.getAttributeValue(null, "r"));
                    rowIndex = r != null ? r - 1 : rowIndex + 1;
                    currentRow = new HashMap<>();
                    nextCol = 0;
                } else if (tag.equals("c")) {
                    String ref = parser.getAttributeValue(null, "r");
                    colIndex = ref != null ? columnIndex(ref) : nextCol;
                    String t = parser.getAttributeValue(null, "t");
                    cellType = t == null ? "" : t;
                    value.setLength(0);
                } else if (tag.equals("v") || tag.equals("t")) {
                    inValue = true;
                }
            } else if (event == XmlPullParser.TEXT) {
                if (inValue) value.append(parser.getText());
            } else if (event == XmlPullParser.END_TAG) {
                String tag = tag(parser);
                if (tag.equals("v") || tag.equals("t")) {
                    inValue = false;
                } else if (tag.equals("c")) {
                    String raw = value.toString();
                    String text;
                    switch (cellType) {
                        case "s": { // shared string: the value is an index in sharedStrings.xml
                            Integer i = toInt(raw.trim());
                            text = i != null && i >= 0 && i < shared.size() ? shared.get(i) : "";
                            break;
                        }
                        case "b":
                            text = raw.trim().equals("1") ? "TRUE" : "FALSE";
                            break;
                        case "inlineStr":
                        case "str":
                        case "e":
                            text = raw;
                            break;
                        default:
                            text = cleanNumber(raw);
                    }
                    if (currentRow != null) currentRow.put(colIndex, text);
                    nextCol = colIndex + 1;
                } else if (tag.equals("row")) {
                    if (currentRow != null) rows.put(rowIndex, currentRow);
                    currentRow = null;
                }
            }
            event = parser.next();
        }

        List<List<String>> result = new ArrayList<>();
        for (Map<Integer, String> cells : rows.values()) {
            int width = 0;
            for (int key : cells.keySet()) width = Math.max(width, key + 1);
            List<String> row = new ArrayList<>();
            boolean hasText = false;
            for (int c = 0; c < width; c++) {
                String cell = cells.get(c);
                row.add(cell == null ? "" : cell);
                if (cell != null && !cell.trim().isEmpty()) hasText = true;
            }
            if (hasText) result.add(row);
        }
        return result;
    }

    private static Integer toInt(String s) {
        if (s == null) return null;
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** "C12" -> 2 */
    private static int columnIndex(String ref) {
        int n = 0;
        for (int i = 0; i < ref.length(); i++) {
            char ch = ref.charAt(i);
            if (!Character.isLetter(ch)) break;
            n = n * 26 + (Character.toUpperCase(ch) - 'A' + 1);
        }
        return n - 1;
    }

    /** "52400119.0" -> "52400119", "3.5" -> "3.5" */
    private static String cleanNumber(String raw) {
        String trimmed = raw.trim();
        double d;
        try {
            d = Double.parseDouble(trimmed);
        } catch (NumberFormatException e) {
            return trimmed;
        }
        if (d == Math.floor(d) && Math.abs(d) < 1e15) {
            return String.valueOf((long) d);
        }
        try {
            return new BigDecimal(trimmed).stripTrailingZeros().toPlainString();
        } catch (NumberFormatException e) {
            return trimmed;
        }
    }
}
