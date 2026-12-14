package lk.timbertrack.sales.fr39_invoicing_payments.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-39 Invoicing and payments: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-39 developer. Read README.md in this folder first.
 */
@Service
public class InvoicingPaymentsExtrasService {

    /**
     * GET /sales/ledger
     * Customer ledger: invoices, payments, credit notes and running balance.
     * TODO(FR-39): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode ledger(Map<String, String> params) {
        throw new NotImplementedYetException("FR-39", "GET /sales/ledger");
    }

    /**
     * GET /sales/invoices/{id}/pdf
     * Printable invoice (PDF).
     * TODO(FR-39): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode invoicePdf(Long id, Map<String, String> params) {
        throw new NotImplementedYetException("FR-39", "GET /sales/invoices/{id}/pdf");
    }
}
