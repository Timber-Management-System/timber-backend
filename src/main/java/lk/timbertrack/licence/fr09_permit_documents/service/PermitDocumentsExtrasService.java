package lk.timbertrack.licence.fr09_permit_documents.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-09 Permit documents: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-09 developer. Read README.md in this folder first.
 */
@Service
public class PermitDocumentsExtrasService {

    /**
     * GET /licence-permit/permit-documents/readiness
     * Per permit: which required documents are present, missing or expired (COMPLIANT / PENDING / MISSING / EXPIRED).
     * TODO(FR-09): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode readiness(Map<String, String> params) {
        throw new NotImplementedYetException("FR-09", "GET /licence-permit/permit-documents/readiness");
    }
}
