package lk.timbertrack.reporting.fr52_inventory_ageing.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-52 Inventory ageing report: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-52 developer. Read README.md in this folder first.
 */
@Service
public class InventoryAgeingService {

    /**
     * GET /reports/inventory-ageing
     * Stock by age bucket (0-30, 31-60, 61-90, 90+ days) and status.
     * TODO(FR-52): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode report(Map<String, String> params) {
        throw new NotImplementedYetException("FR-52", "GET /reports/inventory-ageing");
    }
}
