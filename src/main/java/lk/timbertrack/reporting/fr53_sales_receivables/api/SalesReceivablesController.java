package lk.timbertrack.reporting.fr53_sales_receivables.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.reporting.fr53_sales_receivables.service.SalesReceivablesService;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-53 Sales and receivables report. */
@RestController
@RequestMapping(ApiPaths.V1)
@Tag(name = "FR-53 Sales and receivables report")
public class SalesReceivablesController {

    private final SalesReceivablesService service;

    public SalesReceivablesController(SalesReceivablesService service) {
        this.service = service;
    }

    @GetMapping("/reports/sales-receivables")
    @RequirePermission(area = Area.REPORTS, action = Action.READ)
    @Operation(summary = "Sales by period and customer; receivables ageing",
            description = "The customer ledger: customers, invoices with lines, payments with allocations, credit notes and orders. "
                    + "The frontend works out the sales totals, ageing buckets and trend from it.")
    public SalesLedgerView report() {
        return service.report();
    }
}
