package lk.timbertrack.sales.fr39_invoicing_payments.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/**
 * The customer ledger shared by invoicing (FR-39), credit control (FR-40), returns and complaints (FR-41) and the
 * customer portal (FR-42): the frontend's {@code SalesLedger} (src/shared/types/sales-ledger.ts). Ids are strings,
 * amounts are LKR, volumes m³. Every screen works out balances from this one shape, so they all agree.
 */
public record SalesLedgerView(List<Customer> customers, List<Invoice> invoices, List<Payment> payments, List<CreditNote> creditNotes,
        List<Order> orders, List<CreditOverride> overrides, List<Case> cases) {

    /** portalAccess: NONE, INVITED, ACTIVE or SUSPENDED (FR-42). */
    public record Customer(String code, String name, String type, BigDecimal creditLimit, int paymentTermsDays, boolean onHold,
            String holdReason, String contactName, String contactEmail, String phone, String portalAccess, Instant portalInvitedAt) {
    }

    public record Line(String description, String species, String grade, BigDecimal quantityM3, BigDecimal unitPrice) {
    }

    /** status: DRAFT, ISSUED or VOID. taxRate is the VAT percent used for the invoice. */
    public record Invoice(String id, String number, String customerCode, String orderRef, String dispatchRef, LocalDate issueDate,
            LocalDate dueDate, List<Line> lines, BigDecimal taxRate, String status, String voidReason, String createdBy) {
    }

    public record Allocation(String invoiceId, BigDecimal amount) {
    }

    /** method: CASH, BANK_TRANSFER, CHEQUE or CARD. status: CLEARED, PENDING_CLEARANCE or BOUNCED. */
    public record Payment(String id, String receiptNo, String customerCode, LocalDate date, BigDecimal amount, String method,
            String reference, List<Allocation> allocations, String status, String recordedBy, Instant recordedAt) {
    }

    /** status: PENDING, APPROVED or REJECTED. */
    public record CreditNote(String id, String number, String customerCode, String invoiceId, String caseId, BigDecimal amount,
            String reason, String status, String requestedBy, String decidedBy, String decisionNote, Instant createdAt) {
    }

    /** status: SCHEDULED, IN_TRANSIT or DELIVERED. */
    public record Delivery(String noteNo, LocalDate date, String vehicle, String driver, String status, BigDecimal quantityM3,
            String receivedBy) {
    }

    /** amount includes VAT. invoiceId is the order's invoice that is not void. */
    public record Order(String ref, String customerCode, LocalDate date, String summary, BigDecimal quantityM3, BigDecimal amount,
            String status, LocalDate expectedDate, String invoiceId, List<Delivery> deliveries) {
    }

    /** A request to let one order through although the customer is over the limit or on hold (BR-08, FR-40). */
    public record CreditOverride(String id, String customerCode, String orderRef, BigDecimal amount, String reason, String status,
            String requestedBy, Instant requestedAt, String decidedBy, String decisionNote) {
    }

    public record CaseItem(String description, BigDecimal quantityM3, BigDecimal unitPrice) {
    }

    /** condition: RESTOCK, REGRADE or WRITE_OFF. */
    public record Inspection(BigDecimal acceptedM3, String condition, String notes, String inspectedBy, Instant inspectedAt,
            String stockMovementId) {
    }

    /** type: CREDIT_NOTE, REPLACEMENT or NO_ACTION. status: PENDING, APPROVED or REJECTED. */
    public record Resolution(String type, BigDecimal amount, String creditNoteId, String note, String requestedBy, String status,
            String decidedBy) {
    }

    /** external: sent to or from the customer (shown in the portal); false is an internal note. */
    public record Message(Instant at, String by, String text, boolean external) {
    }

    /** A return or complaint (FR-41). */
    public record Case(String id, String ref, String type, String customerCode, String invoiceId, String orderRef, Instant raisedAt,
            LocalDate dueBy, String channel, String category, String description, List<CaseItem> items, String status,
            String assignedTo, Inspection inspection, Resolution resolution, List<Message> messages) {
    }
}
