package lk.timbertrack.sales.fr39_invoicing_payments.api;

import static lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess.of;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentInput;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Payment;
import lk.timbertrack.sales.fr39_invoicing_payments.service.PaymentService;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FR-39 payments (receipts). Recorded by sales officers or accountants (CREATE on either area); clearing or bouncing a
 * cheque needs INVOICES_PAYMENTS:UPDATE. Never deleted (BR-09).
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/payments")
@Tag(name = "FR-39 Invoicing and payments")
public class PaymentController {

    private final PaymentService service;
    private final SalesLedgerService ledger;

    public PaymentController(PaymentService service, SalesLedgerService ledger) {
        this.service = service;
        this.ledger = ledger;
    }

    @GetMapping("/{id}")
    @Operation(summary = "One payment (receipt)", description = "Needs INVOICES_PAYMENTS:READ or CUSTOMERS_SALES:READ.")
    public Payment get(@PathVariable long id) {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.READ), of(Area.CUSTOMERS_SALES, Action.READ));
        return ledger.payment(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Record a payment", description = "Allocated to the customer's issued invoices, never more than each still owes. "
            + "Cheques wait for clearance; anything but cash needs a reference.")
    public Payment record(@Validated @RequestBody PaymentInput input) {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.CREATE), of(Area.CUSTOMERS_SALES, Action.CREATE));
        return service.record(input);
    }

    @PostMapping("/{id}/clear")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Cheque cleared (PENDING_CLEARANCE → CLEARED)")
    public Payment clear(@PathVariable long id) {
        return service.clear(id);
    }

    @PostMapping("/{id}/bounce")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.UPDATE)
    @Operation(summary = "Cheque bounced (PENDING_CLEARANCE → BOUNCED)", description = "The invoices stay open.")
    public Payment bounce(@PathVariable long id) {
        return service.bounce(id);
    }
}
