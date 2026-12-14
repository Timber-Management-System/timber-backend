package lk.timbertrack.reporting.fr55_export_scheduled.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import org.springframework.stereotype.Service;

/**
 * FR-55 Export and scheduled reports: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-55 developer. Read README.md in this folder first.
 */
@Service
public class ExportScheduledExtrasService {

    /**
     * POST /reports/runs/{id}/share
     * Create a time-limited share link (store only the SHA-256 of the token in shared_links).
     * TODO(FR-55): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode share(Long id, JsonNode body) {
        throw new NotImplementedYetException("FR-55", "POST /reports/runs/{id}/share");
    }

    /**
     * POST /reports/schedules/{id}/run-now
     * Run a schedule immediately.
     * TODO(FR-55): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode runNow(Long id, JsonNode body) {
        throw new NotImplementedYetException("FR-55", "POST /reports/schedules/{id}/run-now");
    }
}
