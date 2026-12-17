package lk.timbertrack.sales.fr41_returns_complaints.api;

import static lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess.of;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.RequirePermission;
import lk.timbertrack.core.web.ApiPaths;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.ReasonRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Case;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseDecisionInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.InspectionInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.MessageInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.ResolutionInput;
import lk.timbertrack.sales.fr41_returns_complaints.service.CaseService;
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
 * FR-41 returns and complaints. The list comes with the customer ledger (GET /sales/ledger); every call here returns
 * the case as the ledger shows it. Who may do what, as the frontend's useCaseAccess:
 *
 * <pre>
 *   raise a case                  CUSTOMERS_SALES:CREATE
 *   reply, propose, reject, close CUSTOMERS_SALES:UPDATE
 *   inspect returned goods        INVENTORY:UPDATE  (yard)
 *   approve a resolution          CUSTOMERS_SALES:APPROVE or INVOICES_PAYMENTS:APPROVE, or INVENTORY:APPROVE for
 *                                 write-offs and re-grades only; never your own proposal (BR-07)
 * </pre>
 */
@RestController
@RequestMapping(ApiPaths.V1 + "/sales/cases")
@Tag(name = "FR-41 Returns and complaints")
public class CaseController {

    private final CaseService service;

    public CaseController(CaseService service) {
        this.service = service;
    }

    @GetMapping("/{id}")
    @Operation(summary = "One case", description = "Needs CUSTOMERS_SALES:READ or INVOICES_PAYMENTS:READ.")
    public Case get(@PathVariable long id) {
        SalesAccess.requireAny(of(Area.CUSTOMERS_SALES, Action.READ), of(Area.INVOICES_PAYMENTS, Action.READ));
        return service.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.CREATE)
    @Operation(summary = "Raise a return or complaint", description = "A return names an issued invoice of the customer and the lines "
            + "coming back (not more than invoiced); it is inspected first. Due in 7 days.")
    public Case create(@Validated @RequestBody CaseInput input) {
        return service.create(input);
    }

    @PostMapping("/{id}/inspection")
    @RequirePermission(area = Area.INVENTORY, action = Action.UPDATE)
    @Operation(summary = "Record the yard inspection", description = "INSPECTION -> OPEN. Accepted m³ is at most what was claimed. "
            + "RESTOCK puts the accepted timber back into stock straight away.")
    public Case inspect(@PathVariable long id, @Validated @RequestBody InspectionInput input) {
        return service.inspect(id, input);
    }

    @PostMapping("/{id}/resolution")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Propose a resolution", description = "OPEN -> AWAITING_APPROVAL (credit note, replacement, write-off or "
            + "re-grade) or RESOLVED. A credit note is at most the invoice total less other credit notes.")
    public Case propose(@PathVariable long id, @Validated @RequestBody ResolutionInput input) {
        return service.propose(id, input);
    }

    @PostMapping("/{id}/resolution/decision")
    @Operation(summary = "Approve or reject the proposed resolution", description = "BR-07: not by the proposer. A rejection needs a "
            + "note of 10+ characters and sends the case back to OPEN.")
    public Case decide(@PathVariable long id, @Validated @RequestBody CaseDecisionInput input) {
        SalesAccess.requireAny(of(Area.CUSTOMERS_SALES, Action.APPROVE), of(Area.INVOICES_PAYMENTS, Action.APPROVE),
                of(Area.INVENTORY, Action.APPROVE));
        return service.decide(id, input);
    }

    @PostMapping("/{id}/messages")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Reply to the customer or add an internal note", description = "external = true is shown in the portal.")
    public Case message(@PathVariable long id, @Validated @RequestBody MessageInput input) {
        return service.addMessage(id, input);
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Reject the claim", description = "OPEN or INSPECTION -> REJECTED, with a reason of 10+ characters that "
            + "the customer sees. The case is kept (BR-09).")
    public Case reject(@PathVariable long id, @Validated @RequestBody ReasonRequest input) {
        return service.reject(id, input.reason());
    }

    @PostMapping("/{id}/close")
    @RequirePermission(area = Area.CUSTOMERS_SALES, action = Action.UPDATE)
    @Operation(summary = "Close a resolved or rejected case")
    public Case close(@PathVariable long id) {
        return service.close(id);
    }
}
