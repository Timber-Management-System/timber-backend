package lk.timbertrack.transport.fr21_delivery_notes.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-21 Delivery notes: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-21 developer. Read README.md in this folder first.
 */
@Service
public class DeliveryNotesExtrasService {

    /**
     * GET /transport/delivery-notes/{id}/pdf
     * Printable delivery note (PDF, OpenPDF).
     * TODO(FR-21): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode pdf(Long id, Map<String, String> params) {
        throw new NotImplementedYetException("FR-21", "GET /transport/delivery-notes/{id}/pdf");
    }
}
