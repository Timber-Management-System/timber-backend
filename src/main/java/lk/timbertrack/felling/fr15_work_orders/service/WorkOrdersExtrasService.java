package lk.timbertrack.felling.fr15_work_orders.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-15 Work orders: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-15 developer. Read README.md in this folder first.
 */
@Service
public class WorkOrdersExtrasService {

    /**
     * GET /felling/coordinators
     * Users who can lead a felling team (for the team leader dropdown).
     * TODO(FR-15): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode coordinators(Map<String, String> params) {
        throw new NotImplementedYetException("FR-15", "GET /felling/coordinators");
    }
}
