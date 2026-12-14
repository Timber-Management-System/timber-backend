package lk.timbertrack.sales.fr39_invoicing_payments.api;

import com.fasterxml.jackson.databind.JsonNode;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr39_invoicing_payments.service.InvoicingPaymentsExtrasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** FR-39 Invoicing and payments: report, search, print and workflow endpoints (see InvoicingPaymentsExtrasService). */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-39 Invoicing and payments")
public class InvoicingPaymentsExtrasController {

    private final InvoicingPaymentsExtrasService service;

    public InvoicingPaymentsExtrasController(InvoicingPaymentsExtrasService service) {
        this.service = service;
    }

    @GetMapping("/sales/ledger")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Customer ledger: invoices, payments, credit notes and running balance", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-39 is done.")
    public JsonNode ledger(@RequestParam Map<String, String> params) {
        return service.ledger(params);
    }

    @GetMapping("/sales/invoices/{id}/pdf")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.READ)
    @Operation(summary = "Printable invoice (PDF)", description = "Not built yet: returns 501 NOT_IMPLEMENTED until FR-39 is done.")
    public JsonNode invoicePdf(@PathVariable Long id, @RequestParam Map<String, String> params) {
        return service.invoicePdf(id, params);
    }
}
