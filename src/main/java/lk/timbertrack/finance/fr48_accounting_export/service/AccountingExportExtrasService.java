package lk.timbertrack.finance.fr48_accounting_export.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import org.springframework.stereotype.Service;

/**
 * FR-48 Accounting export: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-48 developer. Read README.md in this folder first.
 */
@Service
public class AccountingExportExtrasService {

    /**
     * POST /finance/accounting-export/run
     * Build the export file for a period (period_start, period_end) using account_mappings; store it with FileStorage; insert an export_runs row.
     * TODO(FR-48): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode run(JsonNode body) {
        throw new NotImplementedYetException("FR-48", "POST /finance/accounting-export/run");
    }
}
