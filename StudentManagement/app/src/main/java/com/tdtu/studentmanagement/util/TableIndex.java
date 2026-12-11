package com.tdtu.studentmanagement.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Finds each column of an imported table by its header name, so the columns can be in any order.
 * Headers are matched without case, spaces or accents ("Họ tên" = "hoten").
 */
class TableIndex {

    private final Map<String, Integer> columns = new HashMap<>();

    /** aliases: our field name -> accepted header names (already lower case, no spaces/accents). */
    TableIndex(List<String> header, Map<String, List<String>> aliases) {
        String[] normalized = new String[header.size()];
        for (int i = 0; i < header.size(); i++) {
            normalized[i] = TextUtil.normalize(header.get(i)).replaceAll("[^a-z0-9]", "");
        }
        for (Map.Entry<String, List<String>> alias : aliases.entrySet()) {
            for (int i = 0; i < normalized.length; i++) {
                if (alias.getValue().contains(normalized[i])) {
                    columns.put(alias.getKey(), i);
                    break;
                }
            }
        }
    }

    boolean has(String key) {
        return columns.containsKey(key);
    }

    /** Trimmed cell of this row for the field, "" when the column or the cell is missing. */
    String cell(List<String> row, String key) {
        Integer index = columns.get(key);
        if (index == null || index >= row.size()) return "";
        String value = row.get(index);
        return value == null ? "" : value.trim();
    }
}
