package lk.timbertrack.inventory.fr34_stock_valuation.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import org.springframework.stereotype.Service;

/**
 * FR-34 Stock valuation: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-34 developer. Read README.md in this folder first.
 */
@Service
public class StockValuationExtrasService {

    /**
     * POST /inventory/stock-valuation/snapshots
     * Store today's valuation (one row per stock item, unit_cost x on_hand_m3).
     * TODO(FR-34): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode takeSnapshot(JsonNode body) {
        throw new NotImplementedYetException("FR-34", "POST /inventory/stock-valuation/snapshots");
    }
}
