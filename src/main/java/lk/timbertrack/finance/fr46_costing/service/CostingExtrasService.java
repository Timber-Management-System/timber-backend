package lk.timbertrack.finance.fr46_costing.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-46 Costing: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-46 developer. Read README.md in this folder first.
 */
@Service
public class CostingExtrasService {

    /**
     * GET /finance/costing
     * Cost per processing order / batch: logs, labour, machine, transport, overhead.
     * TODO(FR-46): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode costPerBatch(Map<String, String> params) {
        throw new NotImplementedYetException("FR-46", "GET /finance/costing");
    }
}
