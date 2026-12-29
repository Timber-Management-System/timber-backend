package lk.timbertrack.admin.fr57_master_data.api.dto;

import java.util.List;

/** What the import would do (dryRun) or did. status: MATCHED, FAILED or DUPLICATE. */
public record SpeciesImportResult(int total, int ready, int errors, int duplicates, int imported, List<Row> rows) {

    public record Row(int row, String status, String message) {
    }
}
