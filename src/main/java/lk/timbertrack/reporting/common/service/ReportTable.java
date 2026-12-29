package lk.timbertrack.reporting.common.service;

import java.util.List;

/**
 * One table of a report file: a heading, the column names, the relative column widths (PDF) and the rows as text.
 * empty is the line shown in the PDF when there are no rows.
 */
public record ReportTable(String heading, List<String> columns, float[] widths, List<List<String>> rows, String empty) {

    public ReportTable {
        if (widths.length != columns.size()) {
            throw new IllegalArgumentException("one width per column");
        }
    }
}
