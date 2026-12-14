package lk.timbertrack.felling.fr17_log_tags.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-17 Log tags: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-17 developer. Read README.md in this folder first.
 */
@Service
public class LogTagsExtrasService {

    /**
     * GET /felling/logs/{id}/label
     * Printable QR label (PDF) for one log tag. Use OpenPDF.
     * TODO(FR-17): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode label(Long id, Map<String, String> params) {
        throw new NotImplementedYetException("FR-17", "GET /felling/logs/{id}/label");
    }
}
