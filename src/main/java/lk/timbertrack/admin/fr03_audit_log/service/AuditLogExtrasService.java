package lk.timbertrack.admin.fr03_audit_log.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-03 Audit log: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-03 developer. Read README.md in this folder first.
 */
@Service
public class AuditLogExtrasService {

    /**
     * GET /audit-logs/export
     * Download the filtered audit log as CSV.
     * TODO(FR-03): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode exportCsv(Map<String, String> params) {
        throw new NotImplementedYetException("FR-03", "GET /audit-logs/export");
    }
}
