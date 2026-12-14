package lk.timbertrack.felling.fr19_offline_capture.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-19 Offline field capture (WR-05): endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-19 developer. Read README.md in this folder first.
 */
@Service
public class OfflineCaptureExtrasService {

    /**
     * GET /field-capture/reference
     * Everything the phone needs offline: active permits, sites, lots, approved trees, species and volume settings.
     * TODO(FR-19): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode reference(Map<String, String> params) {
        throw new NotImplementedYetException("FR-19", "GET /field-capture/reference");
    }

    /**
     * POST /field-capture/sync
     * Receive a batch of offline entries. Idempotent by client_uuid: a uuid already stored returns its stored result. Apply each entry with the normal FR-16/17 services and store SYNCED / FAILED / CONFLICT / QUOTA_HOLD.
     * Business rules: BR-01, BR-03, BR-10.
     * TODO(FR-19): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode sync(JsonNode body) {
        throw new NotImplementedYetException("FR-19", "POST /field-capture/sync");
    }
}
