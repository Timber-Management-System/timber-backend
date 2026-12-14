package lk.timbertrack.sales.fr39_invoicing_payments.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceLineRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceLineResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceRequest;
import lk.timbertrack.sales.fr39_invoicing_payments.api.dto.InvoiceResponse;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.Invoice;
import lk.timbertrack.sales.fr39_invoicing_payments.domain.InvoiceLine;
import lk.timbertrack.sales.fr39_invoicing_payments.repository.InvoiceLineRepository;
import lk.timbertrack.sales.fr39_invoicing_payments.repository.InvoiceRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-39 Invoicing and payments: business logic for sales.invoices.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class InvoiceService extends CrudService<Invoice, InvoiceRequest, InvoiceResponse> {

    private static final Set<String> FILTERS = Set.of("invoiceNo", "customerId", "orderId", "dispatchId", "issueDate", "dueDate", "status", "voidReason");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "invoiceNo", "customerId", "orderId", "dispatchId", "issueDate", "dueDate", "subtotal", "taxTotal", "total", "paidTotal", "status", "voidReason");
    private static final Set<String> SEARCH = Set.of("invoiceNo");

    private final ReferenceGenerator references;
    private final InvoiceLineRepository invoiceLineRepository;

    public InvoiceService(InvoiceRepository repository, AuditService audit, ReferenceGenerator references, InvoiceLineRepository invoiceLineRepository) {
        super(repository, audit);
        this.references = references;
        this.invoiceLineRepository = invoiceLineRepository;
    }

    @Override
    protected String auditName() {
        return "sales.invoices";
    }

    @Override
    protected Invoice newEntity() {
        return new Invoice();
    }

    @Override
    protected void apply(InvoiceRequest request, Invoice entity) {
        InvoiceMapper.apply(request, entity);
    }

    @Override
    protected InvoiceResponse toResponse(Invoice entity) {
        return InvoiceMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(InvoiceRequest request) {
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
    protected void beforeCreate(Invoice e, InvoiceRequest r) {
        // TODO(FR-39): add business checks for a new row here (see README.md in this folder).
        if (e.getInvoiceNo() == null) {
            e.setInvoiceNo(references.next("INV"));
        }
    }

    @Override
    protected void beforeUpdate(Invoice e, InvoiceRequest r) {
        // TODO(FR-39): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Issue the invoice (totals become read-only).
     * Status: DRAFT -> ISSUED.
     */
    @Transactional
    public InvoiceResponse issue(Long id, ActionRequest body) {
        // TODO(FR-39): add any extra checks this step needs.
        return transition(id, body, "issue", Set.of("DRAFT"), "ISSUED", false, e -> { });
    }

    /**
     * Void with a reason (store it in void_reason). BR-09: never delete; use a credit note for issued invoices.
     * Status: DRAFT / ISSUED -> VOID.
     */
    @Transactional
    public InvoiceResponse voidRecord(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-39): call BR-09 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "void", Set.of("DRAFT", "ISSUED"), "VOID", false, e -> e.setVoidReason(body.reason()));
    }

    /** sales.invoice_lines rows under one invoices row. */
    @Transactional(readOnly = true)
    public List<InvoiceLineResponse> listLines(Long id) {
        load(id);
        return invoiceLineRepository.findByInvoiceIdOrderByIdAsc(id).stream().map(InvoiceLineMapper::toResponse).toList();
    }

    /** Adds one sales.invoice_lines row under a invoices row. */
    @Transactional
    public InvoiceLineResponse addInvoiceLine(Long id, InvoiceLineRequest request) {
        load(id);
        // TODO(FR-39): check the parent's status allows new lines and apply any business rule.
        InvoiceLine child = new InvoiceLine();
        InvoiceLineMapper.apply(request, child);
        child.setInvoiceId(id);
        child = invoiceLineRepository.saveAndFlush(child);
        InvoiceLineResponse out = InvoiceLineMapper.toResponse(child);
        audit.record("CREATE", "sales.invoice_lines", child.getId(), null, out);
        return out;
    }
}
