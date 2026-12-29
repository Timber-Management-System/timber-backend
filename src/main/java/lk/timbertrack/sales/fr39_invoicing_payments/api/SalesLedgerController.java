package lk.timbertrack.sales.fr39_invoicing_payments.api;

import static lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess.of;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** The customer ledger every sales screen (FR-39 to FR-41) works from. */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/ledger")
@Tag(name = "FR-39 Invoicing and payments")
public class SalesLedgerController {

    private final SalesLedgerService service;

    public SalesLedgerController(SalesLedgerService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Customer ledger", description = "Customers, invoices, payments, credit notes, orders with deliveries, "
            + "credit overrides and cases. Needs INVOICES_PAYMENTS:READ or CUSTOMERS_SALES:READ.")
    public SalesLedgerView ledger() {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.READ), of(Area.CUSTOMERS_SALES, Action.READ));
        return service.ledger();
    }
}
