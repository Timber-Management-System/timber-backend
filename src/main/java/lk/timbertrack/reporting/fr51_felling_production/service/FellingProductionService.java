package lk.timbertrack.reporting.fr51_felling_production.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-51 Felling and production report: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-51 developer. Read README.md in this folder first.
 */
@Service
public class FellingProductionService {

    /**
     * GET /reports/felling-production
     * Trees felled, logs, m3 in and out, recovery %, wastage, by period and site.
     * TODO(FR-51): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode report(Map<String, String> params) {
        throw new NotImplementedYetException("FR-51", "GET /reports/felling-production");
    }
}
