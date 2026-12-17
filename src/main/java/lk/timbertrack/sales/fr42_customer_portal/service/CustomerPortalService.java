package lk.timbertrack.sales.fr42_customer_portal.service;

import java.util.List;
import java.util.Map;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Case;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.CreditNote;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Customer;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Payment;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Resolution;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService.CustomerRef;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInput;
import lk.timbertrack.sales.fr41_returns_complaints.service.CaseService;
import lk.timbertrack.sales.fr42_customer_portal.api.dto.PortalAccount;
import lk.timbertrack.sales.fr42_customer_portal.api.dto.PortalCaseInput;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-42 customer side (WR-09). The customer is the one linked to the signed-in user (auth.users.customer_id); the
 * request never names it. Everything is scoped as the frontend's scopeLedger: only this customer's records, no draft
 * invoices, only approved credit notes, no internal notes, inspections or staff names on approvals.
 */
@Service
public class CustomerPortalService {

    /** Shortest description of a case raised in the portal (the frontend asks for 10). */
    public static final int DESCRIPTION_MIN = 10;

    private final NamedParameterJdbcTemplate jdbc;
    private final SalesLedgerService ledger;
    private final CaseService cases;
    private final AuditService audit;

    public CustomerPortalService(NamedParameterJdbcTemplate jdbc, SalesLedgerService ledger, CaseService cases, AuditService audit) {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.cases = cases;
        this.audit = audit;
    }

    /** S-24.2 The customer's account. The first visit after the invite makes the access ACTIVE. */
    @Transactional
    public PortalAccount account() {
        long customerId = myCustomer();
        int activated = jdbc.update("""
                UPDATE sales.customers SET portal_access = 'ACTIVE', updated_at = now(), version = version + 1
                 WHERE id = :id AND COALESCE(portal_access, 'NONE') IN ('NONE', 'INVITED')
                """, new MapSqlParameterSource("id", customerId));
        if (activated > 0) {
            audit.record("PORTAL_ACTIVATED", "sales.customers", customerId, null, Map.of("portalAccess", "ACTIVE"));
        }
        return scope(ledger.ledger(customerId));
    }

    /** S-24.7 Raise a complaint or return; it reaches the sales team's register (FR-41) as a PORTAL case. */
    @Transactional
    public Case raiseCase(PortalCaseInput in) {
        String description = in.description() == null ? "" : in.description().trim();
        if (description.length() < DESCRIPTION_MIN) {
            throw new ApiException(PortalErrorCode.TEXT_REQUIRED, "Describe the problem in at least " + DESCRIPTION_MIN + " characters",
                    Map.of("field", "description", "min", DESCRIPTION_MIN));
        }
        CustomerRef customer = ledger.customerRef(customerCode(myCustomer()));
        Case created = cases.createFromPortal(new CaseInput(in.type(), customer.code(), in.invoiceId(), in.category(), "PORTAL",
                description, List.of(), "RETURN".equals(in.type())), customer);
        return scope(created);
    }

    /** The customer replies on one of their own cases. */
    @Transactional
    public void reply(long caseId, String text) {
        if (text == null || text.isBlank()) {
            throw new ApiException(PortalErrorCode.TEXT_REQUIRED, "Write the message", Map.of("field", "text"));
        }
        cases.replyFromPortal(caseId, myCustomer(), text);
    }

    // ---- scoping (same as the frontend's scopeLedger) ---------------------------------------------------------------

    static PortalAccount scope(SalesLedgerView l) {
        Customer c = l.customers().get(0);
        return new PortalAccount(
                new PortalAccount.Customer(c.code(), c.name(), c.type(), c.creditLimit(), c.paymentTermsDays(), c.onHold(),
                        c.contactName(), c.contactEmail(), c.phone()),
                l.orders(),
                l.invoices().stream().filter(i -> !"DRAFT".equals(i.status())).toList(),
                l.payments().stream().map(p -> new Payment(p.id(), p.receiptNo(), p.customerCode(), p.date(), p.amount(), p.method(),
                        p.reference(), p.allocations(), p.status(), "", p.recordedAt())).toList(),
                l.creditNotes().stream().filter(n -> "APPROVED".equals(n.status())).map(n -> new CreditNote(n.id(), n.number(),
                        n.customerCode(), n.invoiceId(), n.caseId(), n.amount(), n.reason(), n.status(), "", null, null, n.createdAt()))
                        .toList(),
                l.cases().stream().map(CustomerPortalService::scope).toList());
    }

    static Case scope(Case x) {
        Resolution r = x.resolution();
        Resolution shown = r != null && "APPROVED".equals(r.status())
                ? new Resolution(r.type(), r.amount(), r.creditNoteId(), r.note(), "", r.status(), null)
                : null;
        return new Case(x.id(), x.ref(), x.type(), x.customerCode(), x.invoiceId(), x.orderRef(), x.raisedAt(), x.dueBy(), x.channel(),
                x.category(), x.description(), x.items(), x.status(), null, null, shown,
                x.messages().stream().filter(SalesLedgerView.Message::external).toList());
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    /** The customer of the signed-in user: 403 NOT_LINKED for staff, 403 SUSPENDED when access was stopped. */
    private long myCustomer() {
        Long user = CurrentUser.idOrNull();
        if (user == null) {
            throw new ApiException(PlatformErrorCode.UNAUTHENTICATED, "Please sign in");
        }
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT c.id, COALESCE(c.portal_access, 'NONE') AS portal_access
                  FROM auth.users u JOIN sales.customers c ON c.id = u.customer_id
                 WHERE u.id = :user
                """, new MapSqlParameterSource("user", user));
        if (rows.isEmpty()) {
            throw new ApiException(PortalErrorCode.NOT_LINKED, "This sign-in is not linked to a customer account");
        }
        if ("SUSPENDED".equals(rows.get(0).get("portal_access"))) {
            throw new ApiException(PortalErrorCode.SUSPENDED, "Portal access for this account is suspended");
        }
        return ((Number) rows.get(0).get("id")).longValue();
    }

    private String customerCode(long customerId) {
        return jdbc.queryForObject("SELECT customer_code FROM sales.customers WHERE id = :id", new MapSqlParameterSource("id", customerId),
                String.class);
    }
}
