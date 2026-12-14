package lk.timbertrack.reporting.fr50_permit_utilization.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-50 Permit utilisation report: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-50 developer. Read README.md in this folder first.
 */
@Service
public class PermitUtilizationService {

    /**
     * GET /reports/permit-utilization
     * Quota allowed vs. used per permit and species. format=json|csv|pdf.
     * TODO(FR-50): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode report(Map<String, String> params) {
        throw new NotImplementedYetException("FR-50", "GET /reports/permit-utilization");
    }
}
