package com.tdtu.studentmanagement.util;

import java.util.List;

/** Valid items read from a file, plus one message per row that was skipped or corrected. */
public class ParseResult<T> {

    private final List<T> items;
    private final List<String> warnings;

    public ParseResult(List<T> items, List<String> warnings) {
        this.items = items;
        this.warnings = warnings;
    }

    public List<T> getItems() { return items; }
    public List<String> getWarnings() { return warnings; }
}
