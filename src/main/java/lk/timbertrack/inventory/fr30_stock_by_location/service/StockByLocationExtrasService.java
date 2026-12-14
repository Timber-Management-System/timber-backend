package lk.timbertrack.inventory.fr30_stock_by_location.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-30 Stock by location: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-30 developer. Read README.md in this folder first.
 */
@Service
public class StockByLocationExtrasService {

    /**
     * GET /inventory/stock-by-location
     * Stock grouped by location (and child locations), with m3 and value.
     * TODO(FR-30): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode stockByLocation(Map<String, String> params) {
        throw new NotImplementedYetException("FR-30", "GET /inventory/stock-by-location");
    }
}
