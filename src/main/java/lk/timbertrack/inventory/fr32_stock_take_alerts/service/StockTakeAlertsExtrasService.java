package lk.timbertrack.inventory.fr32_stock_take_alerts.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-32 Stock take and alerts: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-32 developer. Read README.md in this folder first.
 */
@Service
public class StockTakeAlertsExtrasService {

    /**
     * GET /inventory/stock-take/alerts
     * Items below min_threshold_m3 and counts with a variance.
     * TODO(FR-32): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode alerts(Map<String, String> params) {
        throw new NotImplementedYetException("FR-32", "GET /inventory/stock-take/alerts");
    }
}
