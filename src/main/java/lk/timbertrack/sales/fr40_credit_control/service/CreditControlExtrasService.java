package lk.timbertrack.sales.fr40_credit_control.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-40 Credit control: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-40 developer. Read README.md in this folder first.
 */
@Service
public class CreditControlExtrasService {

    /**
     * GET /sales/credit-control
     * Per customer: limit, outstanding, overdue buckets, on hold.
     * TODO(FR-40): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode overview(Map<String, String> params) {
        throw new NotImplementedYetException("FR-40", "GET /sales/credit-control");
    }

    /**
     * POST /sales/credit-control/{customerId}/hold
     * Put a customer on hold (customers.on_hold, hold_reason) and add a credit_events row.
     * Business rules: BR-08.
     * TODO(FR-40): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode hold(Long customerId, JsonNode body) {
        throw new NotImplementedYetException("FR-40", "POST /sales/credit-control/{customerId}/hold");
    }

    /**
     * POST /sales/credit-control/{customerId}/release
     * Release the hold and add a credit_events row.
     * TODO(FR-40): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode release(Long customerId, JsonNode body) {
        throw new NotImplementedYetException("FR-40", "POST /sales/credit-control/{customerId}/release");
    }
}
