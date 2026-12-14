package lk.timbertrack.finance.fr49_profitability.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-49 Profitability: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-49 developer. Read README.md in this folder first.
 */
@Service
public class ProfitabilityExtrasService {

    /**
     * GET /finance/profitability
     * Revenue, cost and margin % by customer, species, product and period; flag rows under warning_margin_pct.
     * TODO(FR-49): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode profitability(Map<String, String> params) {
        throw new NotImplementedYetException("FR-49", "GET /finance/profitability");
    }
}
