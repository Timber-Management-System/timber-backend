package lk.timbertrack.sales.fr41_returns_complaints.service;

import static lk.timbertrack.sales.fr39_invoicing_payments.service.SalesAccess.has;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.NotFoundException;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.Action;
import lk.timbertrack.core.security.Area;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.SalesLedgerView.Case;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService;
import lk.timbertrack.sales.fr39_invoicing_payments.service.SalesLedgerService.CustomerRef;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseDecisionInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.CaseItemInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.InspectionInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.MessageInput;
import lk.timbertrack.sales.fr41_returns_complaints.api.dto.ResolutionInput;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-41 returns and complaints (S-18.18, S-23.3 to S-23.7). The flow and its checks match the frontend's returns.api:
 *
 * <pre>
 *   raised (INSPECTION when goods are checked first, else OPEN)
 *     -> inspection saved (OPEN; RESTOCK goes straight back into stock)
 *     -> resolution proposed (AWAITING_APPROVAL, or RESOLVED when there is nothing to approve)
 *     -> approved by a second person, BR-07 (RESOLVED; a re-grade goes back into stock as grade C) or rejected (OPEN)
 *     -> CLOSED.  A claim that is not valid is REJECTED with a reason, never deleted (BR-09).
 * </pre>
 *
 * A credit note is raised as SUBMITTED with the proposal; approving the resolution approves it, which lowers the invoice
 * balance in FR-39 and FR-40 straight away. Every change is in the audit log.
 */
@Service
public class CaseService {

    /** Days the team has to resolve a case (service level), as the frontend's CASE_SLA_DAYS. */
    public static final int SLA_DAYS = 7;
    /** Shortest description, note or proposal text. */
    public static final int TEXT_MIN = 5;
    /** BR-09: shortest reason for a rejection (the frontend's ADJUSTMENT_REASON_MIN). */
    public static final int REASON_MIN = 10;

    private static final BigDecimal TOLERANCE = new BigDecimal("0.000000001");

    private record CaseRow(long id, String caseNo, String type, long customerId, Long invoiceId, String status) {
    }

    private record InvoiceLine(long id, String description, BigDecimal quantity, BigDecimal unitPrice) {
    }

    private record ResolutionRow(long id, String type, Long creditNoteId, Long requestedBy) {
    }

    private final NamedParameterJdbcTemplate jdbc;
    private final AuditService audit;
    private final ReferenceGenerator references;
    private final SalesLedgerService ledger;
    private final ReturnStockReceipt stock;

    public CaseService(NamedParameterJdbcTemplate jdbc, AuditService audit, ReferenceGenerator references, SalesLedgerService ledger,
            ReturnStockReceipt stock) {
        this.jdbc = jdbc;
        this.audit = audit;
        this.references = references;
        this.ledger = ledger;
        this.stock = stock;
    }

    @Transactional(readOnly = true)
    public Case get(long id) {
        return ledger.salesCase(id);
    }

    // ---- S-18.18 new complaint, S-23.3 new return ---------------------------------------------------------------------

    /** Raise a case for the customer named in the input. */
    @Transactional
    public Case create(CaseInput in) {
        return create(in, ledger.customerRef(in.customerCode()), false);
    }

    /**
     * A case the customer raises in the portal (FR-42) for their own account, channel PORTAL. A return names the invoice
     * but not the items yet: the yard checks what came back and the sales team adds the exact items. The description is
     * also the customer's first message.
     */
    @Transactional
    public Case createFromPortal(CaseInput in, CustomerRef customer) {
        return create(in, customer, true);
    }

    private Case create(CaseInput in, CustomerRef customer, boolean portal) {
        String description = text(in.description(), "description");
        boolean isReturn = "RETURN".equals(in.type());
        Long invoiceId = parseId(in.invoiceId());
        Long orderId = null;
        List<InvoiceLine> lines = List.of();
        if (invoiceId == null && isReturn) {
            throw new ApiException(ReturnsErrorCode.INVOICE_REQUIRED, "A return is made against an invoice", Map.of("field", "invoiceId"));
        }
        if (invoiceId != null) {
            List<Map<String, Object>> found = jdbc.queryForList("""
                    SELECT customer_id, order_id, status FROM sales.invoices WHERE id = :id
                    """, new MapSqlParameterSource("id", invoiceId));
            if (found.isEmpty() || ((Number) found.get(0).get("customer_id")).longValue() != customer.id()
                    || !"ISSUED".equals(found.get(0).get("status"))) {
                throw new ApiException(ReturnsErrorCode.WRONG_INVOICE, "Pick an issued invoice of " + customer.name(),
                        Map.of("field", "invoiceId"));
            }
            orderId = found.get(0).get("order_id") == null ? null : ((Number) found.get(0).get("order_id")).longValue();
            lines = jdbc.query("""
                    SELECT id, COALESCE(description, concat_ws(' ', species_name, grade)) AS description, quantity_m3, unit_price
                      FROM sales.invoice_lines WHERE invoice_id = :id ORDER BY id
                    """, new MapSqlParameterSource("id", invoiceId), (rs, n) -> new InvoiceLine(rs.getLong("id"),
                    rs.getString("description"), rs.getBigDecimal("quantity_m3"), rs.getBigDecimal("unit_price")));
        }
        List<CaseItemInput> items = in.items() == null ? List.of() : in.items();
        if (isReturn && items.isEmpty() && !portal) {
            throw new ApiException(ReturnsErrorCode.NO_ITEMS, "Pick at least one invoice line to return", Map.of("field", "items"));
        }
        List<Object[]> rows = new ArrayList<>();
        Map<Long, BigDecimal> perLine = new HashMap<>();
        for (CaseItemInput item : items) {
            BigDecimal qty = item.quantityM3();
            InvoiceLine line = lines.stream().filter(l -> l.description() != null && l.description().equals(item.description().trim()))
                    .findFirst().orElse(null);
            if (qty == null || qty.signum() <= 0 || (isReturn && line == null)) {
                throw badQuantity(item.description());
            }
            BigDecimal price = line != null ? line.unitPrice() : item.unitPrice();
            if (price != null && price.signum() < 0) {
                throw badQuantity(item.description());
            }
            if (line != null) {
                BigDecimal total = perLine.merge(line.id(), qty, BigDecimal::add);
                if (isReturn && line.quantity() != null && total.compareTo(line.quantity()) > 0) {
                    throw badQuantity(item.description());
                }
            }
            rows.add(new Object[] {line == null ? null : line.id(), item.description().trim(), qty, price});
        }
        boolean inspect = isReturn || Boolean.TRUE.equals(in.needsInspection());
        Long user = CurrentUser.idOrNull();
        String caseNo = references.next("RC");
        Long id = jdbc.queryForObject("""
                INSERT INTO sales.cases (case_no, type, customer_id, invoice_id, order_id, channel, category, description, status,
                                         assigned_to, raised_at, due_by, created_by, updated_by)
                VALUES (:no, :type, :customer, :invoice, :order, :channel, :category, :description, :status, :user, now(), :due,
                        :user, :user)
                RETURNING id
                """, new MapSqlParameterSource("no", caseNo).addValue("type", in.type()).addValue("customer", customer.id())
                .addValue("invoice", invoiceId).addValue("order", orderId).addValue("channel", portal ? "PORTAL" : in.channel())
                .addValue("category", in.category()).addValue("description", description)
                .addValue("status", inspect ? "INSPECTION" : "OPEN").addValue("user", user)
                .addValue("due", CompanyClock.today().plusDays(SLA_DAYS)), Long.class);
        for (Object[] row : rows) {
            jdbc.update("""
                    INSERT INTO sales.case_items (case_id, invoice_line_id, description, quantity_m3, unit_price, created_by, updated_by)
                    VALUES (:case, :line, :description, :qty, :price, :user, :user)
                    """, new MapSqlParameterSource("case", id).addValue("line", row[0]).addValue("description", row[1])
                    .addValue("qty", row[2]).addValue("price", row[3]).addValue("user", user));
        }
        if (portal) {
            message(id, description, true, user);
        }
        Case saved = ledger.salesCase(id);
        audit.record("CREATE", "sales.cases", id, null, saved);
        return saved;
    }

    // ---- S-23.4 inspection --------------------------------------------------------------------------------------------

    /** The yard records how much came back usable and in what condition. RESTOCK goes back into stock now. */
    @Transactional
    public Case inspect(long id, InspectionInput in) {
        CaseRow c = lock(id);
        requireStatus(c, "INSPECTION");
        BigDecimal claimed = jdbc.queryForObject("SELECT COALESCE(sum(quantity_m3), 0) FROM sales.case_items WHERE case_id = :id",
                new MapSqlParameterSource("id", id), BigDecimal.class);
        BigDecimal accepted = in.acceptedM3();
        if (accepted.signum() < 0 || accepted.stripTrailingZeros().scale() > 3
                || (claimed.signum() > 0 && accepted.compareTo(claimed.add(TOLERANCE)) > 0)) {
            throw new ApiException(ReturnsErrorCode.ACCEPTED_TOO_HIGH, "Accept between 0 and " + claimed.stripTrailingZeros().toPlainString()
                    + " m³ (3 decimals at most)", Map.of("field", "acceptedM3"));
        }
        Case before = ledger.salesCase(id);
        Long user = CurrentUser.idOrNull();
        String notes = in.notes() == null ? "" : in.notes().trim();
        jdbc.update("""
                INSERT INTO sales.case_inspections (case_id, accepted_m3, condition, notes, inspected_by, inspected_at, created_by, updated_by)
                VALUES (:case, :accepted, :condition, :notes, :user, now(), :user, :user)
                """, new MapSqlParameterSource("case", id).addValue("accepted", accepted).addValue("condition", in.condition())
                .addValue("notes", notes).addValue("user", user));
        setStatus(id, "OPEN", user);
        if ("RESTOCK".equals(in.condition())) {
            stock.receive(id, false);
        }
        Case after = ledger.salesCase(id);
        audit.record("INSPECT", "sales.cases", id, before, after);
        return after;
    }

    // ---- S-23.5 resolution and credit note ----------------------------------------------------------------------------

    /**
     * Propose how the case is settled. A credit note or replacement, or anything that writes off or re-grades returned
     * stock, waits for approval (BR-07); a plain answer with nothing to approve resolves the case now.
     */
    @Transactional
    public Case propose(long id, ResolutionInput in) {
        CaseRow c = lock(id);
        requireStatus(c, "OPEN");
        String note = text(in.note(), "note");
        Long user = CurrentUser.idOrNull();
        Case before = ledger.salesCase(id);
        BigDecimal amount = BigDecimal.ZERO;
        Long creditNote = null;
        if ("CREDIT_NOTE".equals(in.type())) {
            if (c.invoiceId() == null) {
                throw new ApiException(ReturnsErrorCode.INVOICE_REQUIRED, "A credit note needs the case to name an invoice");
            }
            amount = in.amount() == null ? BigDecimal.ZERO : in.amount();
            if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
                throw new ApiException(ReturnsErrorCode.AMOUNT_REQUIRED, "Enter the credit note amount in LKR (cents at most)",
                        Map.of("field", "amount"));
            }
            BigDecimal creditable = creditable(c.invoiceId());
            if (amount.compareTo(creditable) > 0) {
                throw new ApiException(ReturnsErrorCode.AMOUNT_TOO_HIGH, "At most LKR " + creditable.toPlainString()
                        + " can still be credited on this invoice", Map.of("field", "amount", "max", creditable));
            }
            amount = amount.setScale(2, RoundingMode.HALF_UP);
            creditNote = jdbc.queryForObject("""
                    INSERT INTO sales.credit_notes (credit_note_no, invoice_id, case_id, amount, reason, status, created_by, updated_by)
                    VALUES (:no, :invoice, :case, :amount, :reason, 'SUBMITTED', :user, :user)
                    RETURNING id
                    """, new MapSqlParameterSource("no", references.next("CN")).addValue("invoice", c.invoiceId()).addValue("case", id)
                    .addValue("amount", amount).addValue("reason", c.caseNo() + ": " + note).addValue("user", user), Long.class);
            audit.record("CREATE", "sales.credit_notes", creditNote, null, Map.of("caseNo", c.caseNo(), "amount", amount));
        }
        String condition = jdbc.query("SELECT condition FROM sales.case_inspections WHERE case_id = :id",
                new MapSqlParameterSource("id", id), (rs, n) -> rs.getString(1)).stream().findFirst().orElse(null);
        boolean needsApproval = needsApproval(in.type(), condition);
        jdbc.update("""
                INSERT INTO sales.case_resolutions (case_id, type, amount, credit_note_id, note, status, decided_at, created_by, updated_by)
                VALUES (:case, :type, :amount, :creditNote, :note, :status, CASE WHEN :status = 'APPROVED' THEN now() END, :user, :user)
                """, new MapSqlParameterSource("case", id).addValue("type", in.type()).addValue("amount", amount)
                .addValue("creditNote", creditNote).addValue("note", note).addValue("status", needsApproval ? "PENDING" : "APPROVED")
                .addValue("user", user));
        setStatus(id, needsApproval ? "AWAITING_APPROVAL" : "RESOLVED", user);
        Case after = ledger.salesCase(id);
        audit.record("PROPOSE", "sales.cases", id, before, after);
        return after;
    }

    // ---- S-23.6 approval ----------------------------------------------------------------------------------------------

    /**
     * Approve or reject the proposed resolution. BR-07: not by the person who proposed it. Yard approvers (INVENTORY
     * APPROVE only) may decide write-offs and re-grades but not credit notes. A rejection sends the case back to OPEN.
     */
    @Transactional
    public Case decide(long id, CaseDecisionInput in) {
        CaseRow c = lock(id);
        requireStatus(c, "AWAITING_APPROVAL");
        boolean approve = "APPROVED".equals(in.decision());
        String note = in.note() == null || in.note().isBlank() ? null : in.note().trim();
        if (!approve) {
            note = reason(in.note(), "note");
        }
        ResolutionRow r = jdbc.query("""
                SELECT id, type, credit_note_id, created_by FROM sales.case_resolutions
                 WHERE case_id = :id AND status = 'PENDING' FOR NO KEY UPDATE
                """, new MapSqlParameterSource("id", id), (rs, n) -> new ResolutionRow(rs.getLong("id"), rs.getString("type"),
                (Long) rs.getObject("credit_note_id", Long.class), (Long) rs.getObject("created_by", Long.class)))
                .stream().findFirst().orElseThrow(() -> new ApiException(ReturnsErrorCode.WRONG_STATUS, "Nothing is waiting for approval"));
        Long user = CurrentUser.idOrNull();
        if (user != null && Objects.equals(user, r.requestedBy())) {
            throw new ApiException(ReturnsErrorCode.SELF_APPROVAL, "BR-07: someone else must decide a resolution you proposed");
        }
        boolean salesOrFinance = has(Area.CUSTOMERS_SALES, Action.APPROVE) || has(Area.INVOICES_PAYMENTS, Action.APPROVE);
        if (!salesOrFinance && "CREDIT_NOTE".equals(r.type())) {
            throw new ApiException(ReturnsErrorCode.NOT_AN_APPROVER, "Credit notes are approved by sales management or finance");
        }
        Case before = ledger.salesCase(id);
        MapSqlParameterSource p = new MapSqlParameterSource("id", r.id()).addValue("status", in.decision()).addValue("user", user)
                .addValue("note", note);
        jdbc.update("""
                UPDATE sales.case_resolutions
                   SET status = :status, approved_by = :user, decision_note = :note, decided_at = now(), updated_at = now(),
                       updated_by = :user, version = version + 1
                 WHERE id = :id
                """, p);
        if (r.creditNoteId() != null) {
            jdbc.update("""
                    UPDATE sales.credit_notes
                       SET status = :status, approved_by = :user, decision_note = :note, decided_at = now(), updated_at = now(),
                           updated_by = :user, version = version + 1
                     WHERE id = :id
                    """, new MapSqlParameterSource("id", r.creditNoteId()).addValue("status", approve ? "APPROVED" : "VOID")
                    .addValue("user", user).addValue("note", note));
            audit.record(approve ? "APPROVE" : "VOID", "sales.credit_notes", r.creditNoteId(), null, Map.of("caseNo", c.caseNo()));
        }
        setStatus(id, approve ? "RESOLVED" : "OPEN", user);
        if (note != null) {
            message(id, note, false, user);
        }
        if (approve) {
            String condition = jdbc.query("SELECT condition FROM sales.case_inspections WHERE case_id = :id",
                    new MapSqlParameterSource("id", id), (rs, n) -> rs.getString(1)).stream().findFirst().orElse(null);
            // A re-grade goes back into stock as grade C only once it is approved.
            if ("REGRADE".equals(condition)) {
                stock.receive(id, true);
            }
        }
        Case after = ledger.salesCase(id);
        audit.record(approve ? "APPROVE" : "REJECT", "sales.case_resolutions", r.id(), before, after);
        return after;
    }

    // ---- S-23.7 messages, rejecting a claim, closing ------------------------------------------------------------------

    /** Reply to the customer (external, shown in the portal) or add an internal note. */
    @Transactional
    public Case addMessage(long id, MessageInput in) {
        CaseRow c = lock(id);
        String text = in.text() == null ? "" : in.text().trim();
        if (text.isEmpty()) {
            throw new ApiException(ReturnsErrorCode.TEXT_REQUIRED, "Write the message", Map.of("field", "text"));
        }
        long message = message(c.id(), text, in.external(), CurrentUser.idOrNull());
        audit.record("MESSAGE", "sales.case_messages", message, null, Map.of("caseNo", c.caseNo(), "external", in.external()));
        return ledger.salesCase(id);
    }

    /**
     * The customer replies in the portal (FR-42) on one of their own cases (404 for anyone else's), until it is closed.
     */
    @Transactional
    public void replyFromPortal(long id, long customerId, String text) {
        CaseRow c = lock(id);
        if (c.customerId() != customerId) {
            throw new NotFoundException("case", id);
        }
        if ("CLOSED".equals(c.status())) {
            throw new ApiException(ReturnsErrorCode.WRONG_STATUS, "Case " + c.caseNo() + " is closed", Map.of("status", c.status()));
        }
        String body = text == null ? "" : text.trim();
        if (body.isEmpty()) {
            throw new ApiException(ReturnsErrorCode.TEXT_REQUIRED, "Write the message", Map.of("field", "text"));
        }
        long message = message(id, body, true, CurrentUser.idOrNull());
        audit.record("MESSAGE", "sales.case_messages", message, null, Map.of("caseNo", c.caseNo(), "external", true, "portal", true));
    }

    /** The claim is not valid: the case is kept as REJECTED and the customer is told why (BR-09: never deleted). */
    @Transactional
    public Case reject(long id, String reasonText) {
        CaseRow c = lock(id);
        requireStatus(c, "OPEN", "INSPECTION");
        String reason = reason(reasonText, "reason");
        Case before = ledger.salesCase(id);
        Long user = CurrentUser.idOrNull();
        setStatus(id, "REJECTED", user);
        message(id, reason, true, user);
        Case after = ledger.salesCase(id);
        audit.record("REJECT", "sales.cases", id, before, after);
        return after;
    }

    /** Close a resolved or rejected case. */
    @Transactional
    public Case close(long id) {
        CaseRow c = lock(id);
        requireStatus(c, "RESOLVED", "REJECTED");
        Case before = ledger.salesCase(id);
        setStatus(id, "CLOSED", CurrentUser.idOrNull());
        Case after = ledger.salesCase(id);
        audit.record("CLOSE", "sales.cases", id, before, after);
        return after;
    }

    // ---- rules --------------------------------------------------------------------------------------------------------

    /** BR-07: credit notes, replacements and write-off or re-grade of returned stock need approval. */
    public static boolean needsApproval(String type, String condition) {
        return "CREDIT_NOTE".equals(type) || "REPLACEMENT".equals(type) || "WRITE_OFF".equals(condition) || "REGRADE".equals(condition);
    }

    /** What can still be credited on an invoice: its total less credit notes approved or waiting. */
    private BigDecimal creditable(long invoiceId) {
        // Lock the invoice so two proposals can't both use the same headroom.
        jdbc.query("SELECT id FROM sales.invoices WHERE id = :id FOR NO KEY UPDATE", new MapSqlParameterSource("id", invoiceId),
                (rs, n) -> rs.getLong(1));
        BigDecimal value = jdbc.queryForObject("""
                SELECT GREATEST(0, COALESCE(i.total, 0)
                         - COALESCE((SELECT sum(cn.amount) FROM sales.credit_notes cn WHERE cn.invoice_id = i.id AND cn.status <> 'VOID'), 0))
                  FROM sales.invoices i WHERE i.id = :id
                """, new MapSqlParameterSource("id", invoiceId), BigDecimal.class);
        return value == null ? BigDecimal.ZERO : value.setScale(2, RoundingMode.HALF_UP);
    }

    // ---- helpers ------------------------------------------------------------------------------------------------------

    private CaseRow lock(long id) {
        return jdbc.query("""
                SELECT id, case_no, type, customer_id, invoice_id, status FROM sales.cases WHERE id = :id FOR NO KEY UPDATE
                """, new MapSqlParameterSource("id", id), (rs, n) -> new CaseRow(rs.getLong("id"), rs.getString("case_no"),
                rs.getString("type"), rs.getLong("customer_id"), (Long) rs.getObject("invoice_id", Long.class), rs.getString("status")))
                .stream().findFirst().orElseThrow(() -> new NotFoundException("case", id));
    }

    private static void requireStatus(CaseRow c, String... allowed) {
        if (!List.of(allowed).contains(c.status())) {
            throw new ApiException(ReturnsErrorCode.WRONG_STATUS, "Case " + c.caseNo() + " is " + c.status() + "; this step needs "
                    + String.join(" or ", allowed), Map.of("status", c.status()));
        }
    }

    private void setStatus(long id, String status, Long user) {
        jdbc.update("""
                UPDATE sales.cases SET status = :status, updated_at = now(), updated_by = :user, version = version + 1 WHERE id = :id
                """, new MapSqlParameterSource("id", id).addValue("status", status).addValue("user", user));
    }

    private long message(long caseId, String text, boolean external, Long user) {
        return jdbc.queryForObject("""
                INSERT INTO sales.case_messages (case_id, author_id, internal, body, sent_at, created_by, updated_by)
                VALUES (:case, :user, :internal, :body, clock_timestamp(), :user, :user)
                RETURNING id
                """, new MapSqlParameterSource("case", caseId).addValue("user", user).addValue("internal", !external)
                .addValue("body", text), Long.class);
    }

    private static ApiException badQuantity(String description) {
        return new ApiException(ReturnsErrorCode.BAD_QUANTITY, "Check the item " + description
                + ": it must be on the invoice, with a quantity above 0 and not more than invoiced", Map.of("field", "items"));
    }

    private static String text(String value, String field) {
        String text = value == null ? "" : value.trim();
        if (text.length() < TEXT_MIN) {
            throw new ApiException(ReturnsErrorCode.TEXT_REQUIRED, "Write at least " + TEXT_MIN + " characters",
                    Map.of("field", field, "min", TEXT_MIN));
        }
        return text;
    }

    private static String reason(String value, String field) {
        String why = value == null ? "" : value.trim();
        if (why.length() < REASON_MIN) {
            throw new ApiException(ReturnsErrorCode.REASON_REQUIRED, "BR-09: give a reason of at least " + REASON_MIN + " characters",
                    Map.of("field", field, "min", REASON_MIN));
        }
        return why;
    }

    private static Long parseId(String id) {
        if (id == null || id.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(id.trim());
        } catch (NumberFormatException ex) {
            throw new ApiException(ReturnsErrorCode.WRONG_INVOICE, "Unknown invoice " + id, Map.of("field", "invoiceId"));
        }
    }
}
