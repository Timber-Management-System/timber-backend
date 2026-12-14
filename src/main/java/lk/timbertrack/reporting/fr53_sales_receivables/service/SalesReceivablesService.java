package lk.timbertrack.reporting.fr53_sales_receivables.service;

import com.fasterxml.jackson.databind.JsonNode;
import lk.timbertrack.core.error.NotImplementedYetException;
import java.util.Map;
import org.springframework.stereotype.Service;

/**
 * FR-53 Sales and receivables report: endpoints that are not plain create / read / update.
 * Each method is a TODO for the FR-53 developer. Read README.md in this folder first.
 */
@Service
public class SalesReceivablesService {

    /**
     * GET /reports/sales-receivables
     * Sales by period and customer; receivables ageing.
     * TODO(FR-53): replace JsonNode with a DTO record in api/dto, build the query, and remove the exception.
     */
    public JsonNode report(Map<String, String> params) {
        throw new NotImplementedYetException("FR-53", "GET /reports/sales-receivables");
    }
}
