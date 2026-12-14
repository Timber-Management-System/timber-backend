package lk.timbertrack.sawmill.fr27_machine_usage.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-27 Machine usage: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-27 developer. Read README.md in this folder first.
 */
@Service
public class MachineUsageExtrasService {

    /**
     * GET /sawmill/machine-usage/utilisation
     * Run hours, downtime and utilisation % per machine for a date range.
     * TODO(FR-27): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode utilisation(Map<String, String> params) {
        throw new NotImplementedYetException("FR-27", "GET /sawmill/machine-usage/utilisation");
    }
}
