package lk.timbertrack.sales.fr39_invoicing_payments.api;

import static lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess.of;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.Map;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceInput;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.ReasonRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Invoice;
import lk.timbertrack.sales.fr39_invoicing_payments.service.InvoiceService;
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
 * FR-39 invoices. Sales officers and accountants both raise and issue invoices (CREATE on either area); voiding needs
 * INVOICES_PAYMENTS:APPROVE. No delete and no edit once issued (BR-09): void with a reason, or credit it (FR-41).
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/invoices")
@Tag(name = "FR-39 Invoicing and payments")
public class InvoiceController {

    private final InvoiceService service;
    private final SalesLedgerService ledger;

    public InvoiceController(InvoiceService service, SalesLedgerService ledger) {
        this.service = service;
        this.ledger = ledger;
    }

    @GetMapping("/vat-rate")
    @Operation(summary = "VAT % applied to new invoices", description = "From the finance settings (vatRatePct).")
    public Map<String, BigDecimal> vatRate() {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.READ), of(Area.CUSTOMERS_SALES, Action.READ));
        return Map.of("vatRatePct", service.vatRate());
    }

    @GetMapping("/{id}")
    @Operation(summary = "One invoice", description = "Needs INVOICES_PAYMENTS:READ or CUSTOMERS_SALES:READ.")
    public Invoice get(@PathVariable long id) {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.READ), of(Area.CUSTOMERS_SALES, Action.READ));
        return ledger.invoice(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Generate an invoice", description = "From a ready, dispatched or delivered order (once per order), with VAT. "
            + "issue=true issues it at once, otherwise it is a draft. Needs INVOICES_PAYMENTS:CREATE or CUSTOMERS_SALES:CREATE.")
    public Invoice create(@Validated @RequestBody InvoiceInput input) {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.CREATE), of(Area.CUSTOMERS_SALES, Action.CREATE));
        return service.create(input);
    }

    @PostMapping("/{id}/issue")
    @Operation(summary = "Issue a draft (DRAFT → ISSUED)", description = "Dated today, due after the customer's payment terms.")
    public Invoice issue(@PathVariable long id) {
        SalesAccess.requireAny(of(Area.INVOICES_PAYMENTS, Action.CREATE), of(Area.CUSTOMERS_SALES, Action.CREATE));
        return service.issue(id);
    }

    @PostMapping("/{id}/void")
    @RequirePermission(area = Area.INVOICES_PAYMENTS, action = Action.APPROVE)
    @Operation(summary = "Void an invoice (→ VOID)", description = "BR-09: reason of 10+ characters. Not when payments or credit notes "
            + "are against it; its order can be invoiced again.")
    public Invoice voidInvoice(@PathVariable long id, @Validated @RequestBody(required = false) ReasonRequest body) {
        return service.voidInvoice(id, body == null ? null : body.reason());
    }
}
