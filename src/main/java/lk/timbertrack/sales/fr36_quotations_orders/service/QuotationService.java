package lk.timbertrack.sales.fr36_quotations_orders.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.NotImplementedYetException;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationLineRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationLineResponse;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationResponse;
import lk.timbertrack.sales.fr36_quotations_orders.domain.Quotation;
import lk.timbertrack.sales.fr36_quotations_orders.domain.QuotationLine;
import lk.timbertrack.sales.fr36_quotations_orders.repository.QuotationLineRepository;
import lk.timbertrack.sales.fr36_quotations_orders.repository.QuotationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-36 Quotations and orders: business logic for sales.quotations.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class QuotationService extends CrudService<Quotation, QuotationRequest, QuotationResponse> {

    private static final Set<String> FILTERS = Set.of("quoteNo", "customerId", "quoteDate", "validUntil", "status", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "quoteNo", "customerId", "quoteDate", "validUntil", "discountPct", "totalLkr", "status", "approvedBy");
    private static final Set<String> SEARCH = Set.of("quoteNo");

    private final ReferenceGenerator references;
    private final QuotationLineRepository quotationLineRepository;

    public QuotationService(QuotationRepository repository, AuditService audit, ReferenceGenerator references, QuotationLineRepository quotationLineRepository) {
        super(repository, audit);
        this.references = references;
        this.quotationLineRepository = quotationLineRepository;
    }

    @Override
    protected String auditName() {
        return "sales.quotations";
    }

    @Override
    protected Quotation newEntity() {
        return new Quotation();
    }

    @Override
    protected void apply(QuotationRequest request, Quotation entity) {
        QuotationMapper.apply(request, entity);
    }

    @Override
    protected QuotationResponse toResponse(Quotation entity) {
        return QuotationMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(QuotationRequest request) {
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
    protected void beforeCreate(Quotation e, QuotationRequest r) {
        // TODO(FR-36): add business checks for a new row here (see README.md in this folder).
        if (e.getQuoteNo() == null) {
            e.setQuoteNo(references.next("QT"));
        }
    }

    @Override
    protected void beforeUpdate(Quotation e, QuotationRequest r) {
        // TODO(FR-36): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Send for approval (needed when discount is above the price list max).
     * Status: DRAFT -> PENDING.
     */
    @Transactional
    public QuotationResponse submit(Long id, ActionRequest body) {
        // TODO(FR-36): add any extra checks this step needs.
        return transition(id, body, "submit", Set.of("DRAFT"), "PENDING", false, e -> { });
    }

    /**
     * Approve the discount. BR-07 maker-checker.
     * Status: PENDING -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public QuotationResponse approve(Long id, ActionRequest body) {
        // TODO(FR-36): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, e -> { });
    }

    /**
     * Mark as sent to the customer.
     * Status: APPROVED -> SENT.
     */
    @Transactional
    public QuotationResponse send(Long id, ActionRequest body) {
        // TODO(FR-36): add any extra checks this step needs.
        return transition(id, body, "send", Set.of("APPROVED"), "SENT", false, e -> { });
    }

    /** Convert an APPROVED or SENT quotation into a sales order (copy the lines, set CONVERTED). */
    public QuotationResponse convert(Long id, ActionRequest body) {
        // TODO(FR-36): build this step. Load with load(id), check body.version(), change the row, audit it.
        throw new NotImplementedYetException("FR-36", "convert on sales.quotations");
    }

    /** sales.quotation_lines rows under one quotations row. */
    @Transactional(readOnly = true)
    public List<QuotationLineResponse> listLines(Long id) {
        load(id);
        return quotationLineRepository.findByQuotationIdOrderByIdAsc(id).stream().map(QuotationLineMapper::toResponse).toList();
    }

    /** Adds one sales.quotation_lines row under a quotations row. */
    @Transactional
    public QuotationLineResponse addQuotationLine(Long id, QuotationLineRequest request) {
        load(id);
        // TODO(FR-36): check the parent's status allows new lines and apply any business rule.
        QuotationLine child = new QuotationLine();
        QuotationLineMapper.apply(request, child);
        child.setQuotationId(id);
        child = quotationLineRepository.saveAndFlush(child);
        QuotationLineResponse out = QuotationLineMapper.toResponse(child);
        audit.record("CREATE", "sales.quotation_lines", child.getId(), null, out);
        return out;
    }
}
