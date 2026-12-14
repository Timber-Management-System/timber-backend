package lk.timbertrack.sales.fr42_customer_portal.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-42 Customer portal (WR-09): endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-42 developer. Read README.md in this folder first.
 */
@Service
public class CustomerPortalService {

    /**
     * GET /sales/portal-access
     * Customers and their portal access state.
     * TODO(FR-42): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode listAccess(Map<String, String> params) {
        throw new NotImplementedYetException("FR-42", "GET /sales/portal-access");
    }

    /**
     * PUT /sales/portal-access/{customerId}
     * Grant or revoke portal access: create or deactivate a CUSTOMER user linked by users.customer_id.
     * TODO(FR-42): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode setAccess(Long customerId, JsonNode body) {
        throw new NotImplementedYetException("FR-42", "PUT /sales/portal-access/{customerId}");
    }

    /**
     * GET /portal/account
     * Portal home for the signed-in customer: orders, invoices, balance. Only rows where customer_id = the user's customer_id.
     * TODO(FR-42): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode account(Map<String, String> params) {
        throw new NotImplementedYetException("FR-42", "GET /portal/account");
    }

    /**
     * GET /portal/cases
     * The signed-in customer's cases.
     * TODO(FR-42): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode myCases(Map<String, String> params) {
        throw new NotImplementedYetException("FR-42", "GET /portal/cases");
    }

    /**
     * POST /portal/cases
     * Customer raises a return or complaint (creates a sales.cases row, channel PORTAL).
     * TODO(FR-42): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode raiseCase(JsonNode body) {
        throw new NotImplementedYetException("FR-42", "POST /portal/cases");
    }
}
