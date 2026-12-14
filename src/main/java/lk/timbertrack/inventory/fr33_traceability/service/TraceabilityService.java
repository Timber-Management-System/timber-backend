package lk.timbertrack.inventory.fr33_traceability.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-33 Traceability: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-33 developer. Read README.md in this folder first.
 */
@Service
public class TraceabilityService {

    /**
     * GET /inventory/traceability/search
     * Search by log number, batch, invoice or QR code and return the chain of custody: permit, tree, log, trip, receipt, processing order, output batch, dispatch, invoice.
     * Business rules: BR-03.
     * TODO(FR-33): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode search(Map<String, String> params) {
        throw new NotImplementedYetException("FR-33", "GET /inventory/traceability/search");
    }
}
