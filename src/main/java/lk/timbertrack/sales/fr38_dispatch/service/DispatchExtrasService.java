package lk.timbertrack.sales.fr38_dispatch.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-38 Dispatch: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-38 developer. Read README.md in this folder first.
 */
@Service
public class DispatchExtrasService {

    /**
     * GET /sales/dispatches/{id}/note
     * Printable dispatch note (PDF).
     * TODO(FR-38): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode note(Long id, Map<String, String> params) {
        throw new NotImplementedYetException("FR-38", "GET /sales/dispatches/{id}/note");
    }
}
