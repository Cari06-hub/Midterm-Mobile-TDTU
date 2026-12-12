package com.tdtu.studentmanagement.data;

/** Result of importing students: how many were added and how many existing ones were updated. */
public class ImportSummary {

    private final int added;
    private final int updated;

    public ImportSummary(int added, int updated) {
        this.added = added;
        this.updated = updated;
    }

    public int getAdded() { return added; }
    public int getUpdated() { return updated; }
}
