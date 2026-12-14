package lk.timbertrack.sales.fr39_invoicing_payments.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentAllocationRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentAllocationResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.PaymentResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.Payment;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.PaymentAllocation;
import lk.timbertrack.sales.fr39_invoicing_payments.repository.PaymentAllocationRepository;
import lk.timbertrack.sales.fr39_invoicing_payments.repository.PaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-39 Invoicing and payments: business logic for sales.payments.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class PaymentService extends CrudService<Payment, PaymentRequest, PaymentResponse> {

    private static final Set<String> FILTERS = Set.of("receiptNo", "customerId", "paidOn", "method", "reference", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "receiptNo", "customerId", "paidOn", "amount", "method", "reference", "status", "unallocated");
    private static final Set<String> SEARCH = Set.of("receiptNo", "reference");

    private final ReferenceGenerator references;
    private final PaymentAllocationRepository paymentAllocationRepository;

    public PaymentService(PaymentRepository repository, AuditService audit, ReferenceGenerator references, PaymentAllocationRepository paymentAllocationRepository) {
        super(repository, audit);
        this.references = references;
        this.paymentAllocationRepository = paymentAllocationRepository;
    }

    @Override
    protected String auditName() {
        return "sales.payments";
    }

    @Override
    protected Payment newEntity() {
        return new Payment();
    }

    @Override
    protected void apply(PaymentRequest request, Payment entity) {
        PaymentMapper.apply(request, entity);
    }

    @Override
    protected PaymentResponse toResponse(Payment entity) {
        return PaymentMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(PaymentRequest request) {
        return request.version();
    }

    @Override
    protected Set<String> filterFields() {
        return FILTERS;
    }

    @Override
    protected Set<String> sortFields() {
        return SORTS;
    }

    @Override
    protected Set<String> searchFields() {
        return SEARCH;
    }

    @Override
    protected void beforeCreate(Payment e, PaymentRequest r) {
        // TODO(FR-39): add business checks for a new row here (see README.md in this folder).
        if (e.getReceiptNo() == null) {
            e.setReceiptNo(references.next("RCPT"));
        }
    }

    @Override
    protected void beforeUpdate(Payment e, PaymentRequest r) {
        // TODO(FR-39): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Mark the payment cleared by the bank.
     * Status: PENDING_CLEARANCE -> CLEARED.
     */
    @Transactional
    public PaymentResponse clear(Long id, ActionRequest body) {
        // TODO(FR-39): add any extra checks this step needs.
        return transition(id, body, "clear", Set.of("PENDING_CLEARANCE"), "CLEARED", false, e -> { });
    }

    /**
     * Mark bounced and reverse its allocations.
     * Status: PENDING_CLEARANCE / CLEARED -> BOUNCED.
     */
    @Transactional
    public PaymentResponse bounce(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-39): add any extra checks this step needs.
        return transition(id, body, "bounce", Set.of("PENDING_CLEARANCE", "CLEARED"), "BOUNCED", false, e -> { });
    }

    /** sales.payment_allocations rows under one payments row. */
    @Transactional(readOnly = true)
    public List<PaymentAllocationResponse> listAllocations(Long id) {
        load(id);
        return paymentAllocationRepository.findByPaymentIdOrderByIdAsc(id).stream().map(PaymentAllocationMapper::toResponse).toList();
    }

    /** Adds one sales.payment_allocations row under a payments row. */
    @Transactional
    public PaymentAllocationResponse addPaymentAllocation(Long id, PaymentAllocationRequest request) {
        load(id);
        // TODO(FR-39): check the parent's status allows new allocations and apply any business rule.
        PaymentAllocation child = new PaymentAllocation();
        PaymentAllocationMapper.apply(request, child);
        child.setPaymentId(id);
        if (child.getAllocatedAt() == null) {
            child.setAllocatedAt(Instant.now());
        }
        child = paymentAllocationRepository.saveAndFlush(child);
        PaymentAllocationResponse out = PaymentAllocationMapper.toResponse(child);
        audit.record("CREATE", "sales.payment_allocations", child.getId(), null, out);
        return out;
    }
}
