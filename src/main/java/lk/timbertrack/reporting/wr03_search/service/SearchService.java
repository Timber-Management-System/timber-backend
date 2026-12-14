package lk.timbertrack.reporting.wr03_search.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * WR-03 Global search (WR-03): endpoints that are not plain create / read / update.
 * Each method is a TODO for the WR-03 developer. Read README.md in this folder first.
 */
@Service
public class SearchService {

    /**
     * GET /search
     * Search permits, trees, logs, trips, customers, orders and invoices by number or name; only return areas the user may READ.
     * TODO(WR-03): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode search(Map<String, String> params) {
        throw new NotImplementedYetException("WR-03", "GET /search");
    }
}
