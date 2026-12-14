package lk.timbertrack.inventory.fr29_stock_overview.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-29 Stock overview: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-29 developer. Read README.md in this folder first.
 */
@Service
public class StockOverviewExtrasService {

    /**
     * GET /inventory/stock-overview/summary
     * Totals by species, grade and status for the overview cards.
     * TODO(FR-29): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode summary(Map<String, String> params) {
        throw new NotImplementedYetException("FR-29", "GET /inventory/stock-overview/summary");
    }
}
