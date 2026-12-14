package lk.timbertrack.reporting.fr54_traceability_audit.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-54 Traceability audit report: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-54 developer. Read README.md in this folder first.
 */
@Service
public class TraceabilityAuditService {

    /**
     * GET /reports/traceability
     * Permit-to-sale reconciliation for auditors: OVER_QUOTA, INVESTIGATION, IN_TRANSIT, RECONCILED.
     * TODO(FR-54): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode report(Map<String, String> params) {
        throw new NotImplementedYetException("FR-54", "GET /reports/traceability");
    }
}
