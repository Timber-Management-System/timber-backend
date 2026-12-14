package lk.timbertrack.inventory.fr31_stock_movements.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import org.springframework.stereotype.Service;

/**
 * FR-31 Stock movements and adjustments: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-31 developer. Read README.md in this folder first.
 */
@Service
public class StockMovementsExtrasService {

    /**
     * POST /inventory/stock-movements/transfer
     * Move stock between locations: one OUT and one IN movement in one transaction. BR-05 no negative stock.
     * Business rules: BR-05.
     * TODO(FR-31): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode transfer(JsonNode body) {
        throw new NotImplementedYetException("FR-31", "POST /inventory/stock-movements/transfer");
    }
}
