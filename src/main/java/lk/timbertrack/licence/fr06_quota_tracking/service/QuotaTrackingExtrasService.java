package lk.timbertrack.licence.fr06_quota_tracking.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-06 Quota tracking: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-06 developer. Read README.md in this folder first.
 */
@Service
public class QuotaTrackingExtrasService {

    /**
     * GET /licence-permit/quota/summary
     * Quota used vs. allowed per permit and species, for the quota dashboard.
     * TODO(FR-06): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode summary(Map<String, String> params) {
        throw new NotImplementedYetException("FR-06", "GET /licence-permit/quota/summary");
    }
}
