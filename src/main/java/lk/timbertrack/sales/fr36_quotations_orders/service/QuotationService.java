package lk.timbertrack.sales.fr36_quotations_orders.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationLineRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationLineResponse;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationRequest;
import lk.timbertrack.sales.fr36_quotations_orders.api.dto.QuotationResponse;
import lk.timbertrack.sales.fr36_quotations_orders.domain.Quotation;
import lk.timbertrack.sales.fr36_quotations_orders.domain.QuotationLine;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrder;
import lk.timbertrack.sales.fr36_quotations_orders.domain.SalesOrderLine;
import lk.timbertrack.sales.fr36_quotations_orders.repository.QuotationLineRepository;
import lk.timbertrack.sales.fr36_quotations_orders.repository.QuotationRepository;
import lk.timbertrack.sales.fr36_quotations_orders.repository.SalesOrderLineRepository;
import lk.timbertrack.sales.fr36_quotations_orders.repository.SalesOrderRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-36 Quotations and orders: business logic for sales.quotations.
 */
@Service
public class QuotationService extends CrudService<Quotation, QuotationRequest, QuotationResponse> {

    private static final Set<String> FILTERS = Set.of("quoteNo", "customerId", "quoteDate", "validUntil", "status", "approvedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "quoteNo", "customerId", "quoteDate", "validUntil", "discountPct", "totalLkr", "status", "approvedBy");
    private static final Set<String> SEARCH = Set.of("quoteNo");
    private static final Set<String> EDITABLE_STATUSES = Set.of("DRAFT", "PENDING");
    private static final Set<String> CONVERTIBLE_STATUSES = Set.of("APPROVED", "SENT");

    private final ReferenceGenerator references;
    private final QuotationLineRepository quotationLineRepository;
    private final SalesOrderRepository salesOrderRepository;
    private final SalesOrderLineRepository salesOrderLineRepository;
    private final JdbcTemplate jdbc;

    public QuotationService(
            QuotationRepository repository,
            AuditService audit,
            ReferenceGenerator references,
            QuotationLineRepository quotationLineRepository,
            SalesOrderRepository salesOrderRepository,
            SalesOrderLineRepository salesOrderLineRepository,
            JdbcTemplate jdbc) {
        super(repository, audit);
        this.references = references;
        this.quotationLineRepository = quotationLineRepository;
        this.salesOrderRepository = salesOrderRepository;
        this.salesOrderLineRepository = salesOrderLineRepository;
        this.jdbc = jdbc;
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
        ensureCustomerExists(e.getCustomerId());
        if (e.getQuoteNo() == null) {
            e.setQuoteNo(references.next("QT"));
        }
        if (e.getQuoteDate() == null) {
            e.setQuoteDate(CompanyClock.today());
        }
        if (e.getValidUntil() == null) {
            e.setValidUntil(e.getQuoteDate().plusDays(14));
        }
        validateDates(e);
        if (e.getDiscountPct() == null) {
            e.setDiscountPct(BigDecimal.ZERO);
        }
        if (e.getTotalLkr() == null) {
            e.setTotalLkr(BigDecimal.ZERO);
        }
    }

    @Override
    protected void beforeUpdate(Quotation e, QuotationRequest r) {
        if (!EDITABLE_STATUSES.contains(e.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Cannot edit quotation when status is " + e.getStatus());
        }
        if (r.customerId() != null) {
            ensureCustomerExists(r.customerId());
        }
        validateDates(e);
    }

    /**
     * Send for approval (needed when discount is above the price list max).
     * Status: DRAFT -> PENDING.
     */
    @Transactional
    public QuotationResponse submit(Long id, ActionRequest body) {
        return transition(id, body, "submit", Set.of("DRAFT"), "PENDING", false, e -> {
            validateDates(e);
        });
    }

    /**
     * Approve the discount. BR-07 maker-checker is enforced by CrudService.transition(..., approval = true).
     * Status: PENDING -> APPROVED.
     */
    @Transactional
    public QuotationResponse approve(Long id, ActionRequest body) {
        return transition(id, body, "approve", Set.of("PENDING"), "APPROVED", true, e -> { });
    }

    /**
     * Mark as sent to the customer.
     * Status: APPROVED -> SENT.
     */
    @Transactional
    public QuotationResponse send(Long id, ActionRequest body) {
        return transition(id, body, "send", Set.of("APPROVED"), "SENT", false, e -> { });
    }

    /**
     * Convert an APPROVED or SENT quotation into a sales order (copy lines, set status to CONVERTED).
     */
    @Transactional
    public QuotationResponse convert(Long id, ActionRequest body) {
        Quotation quotation = load(id);
        checkVersion(quotation, body.version());

        String oldStatus = quotation.getStatus();
        if (!CONVERTIBLE_STATUSES.contains(oldStatus)) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Cannot convert quotation when status is " + oldStatus + ". Allowed from: APPROVED, SENT");
        }

        List<QuotationLine> quoteLines = quotationLineRepository.findByQuotationIdOrderByIdAsc(id);

        SalesOrder order = new SalesOrder();
        order.setOrderNo(references.next("SO"));
        order.setCustomerId(quotation.getCustomerId());
        order.setQuotationId(quotation.getId());
        order.setOrderDate(CompanyClock.today());
        order.setExpectedDate(CompanyClock.today().plusDays(7));
        order.setAmountLkr(quotation.getTotalLkr() != null ? quotation.getTotalLkr() : BigDecimal.ZERO);
        order.setStatus("DRAFT");
        SalesOrder savedOrder = salesOrderRepository.saveAndFlush(order);

        for (QuotationLine ql : quoteLines) {
            SalesOrderLine sol = new SalesOrderLine();
            sol.setOrderId(savedOrder.getId());
            sol.setSpeciesId(ql.getSpeciesId());
            sol.setGrade(ql.getGrade());
            sol.setSize(ql.getSize());
            sol.setQuantityM3(ql.getQuantityM3());
            sol.setUnitPrice(ql.getUnitPrice());
            sol.setDispatchedM3(BigDecimal.ZERO);
            salesOrderLineRepository.saveAndFlush(sol);
        }

        audit.record("CREATE", "sales.sales_orders", savedOrder.getId(), null, SalesOrderMapper.toResponse(savedOrder));

        quotation.setStatus("CONVERTED");
        Quotation savedQuotation = repository.saveAndFlush(quotation);

        Map<String, Object> oldValue = new LinkedHashMap<>();
        oldValue.put("status", oldStatus);
        Map<String, Object> newValue = new LinkedHashMap<>();
        newValue.put("status", "CONVERTED");
        newValue.put("orderId", savedOrder.getId());
        newValue.put("orderNo", savedOrder.getOrderNo());
        audit.record("CONVERT", auditName(), savedQuotation.getId(), oldValue, newValue);

        return toResponse(savedQuotation);
    }

    /** sales.quotation_lines rows under one quotations row. */
    @Transactional(readOnly = true)
    public List<QuotationLineResponse> listLines(Long id) {
        load(id);
        return quotationLineRepository.findByQuotationIdOrderByIdAsc(id).stream()
                .map(QuotationLineMapper::toResponse)
                .toList();
    }

    /** Adds one sales.quotation_lines row under a quotations row and recalculates total_lkr. */
    @Transactional
    public QuotationLineResponse addQuotationLine(Long id, QuotationLineRequest request) {
        Quotation parent = load(id);
        if (!EDITABLE_STATUSES.contains(parent.getStatus())) {
            throw new ApiException(
                    PlatformErrorCode.INVALID_STATUS,
                    "Cannot add lines when quotation status is " + parent.getStatus());
        }

        QuotationLine child = new QuotationLine();
        QuotationLineMapper.apply(request, child);
        child.setQuotationId(id);

        if (child.getLineTotal() == null && child.getQuantityM3() != null && child.getUnitPrice() != null) {
            child.setLineTotal(child.getQuantityM3()
                    .multiply(child.getUnitPrice())
                    .setScale(2, RoundingMode.HALF_UP));
        }

        child = quotationLineRepository.saveAndFlush(child);
        recalculateTotal(parent);

        QuotationLineResponse out = QuotationLineMapper.toResponse(child);
        audit.record("CREATE", "sales.quotation_lines", child.getId(), null, out);
        return out;
    }

    private void recalculateTotal(Quotation parent) {
        List<QuotationLine> lines = quotationLineRepository.findByQuotationIdOrderByIdAsc(parent.getId());
        BigDecimal subtotal = lines.stream()
                .map(l -> l.getLineTotal() != null ? l.getLineTotal() : BigDecimal.ZERO)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal discountPct = parent.getDiscountPct() != null ? parent.getDiscountPct() : BigDecimal.ZERO;
        BigDecimal factor = BigDecimal.ONE.subtract(
                discountPct.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
        BigDecimal netTotal = subtotal.multiply(factor).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        parent.setTotalLkr(netTotal);
        repository.saveAndFlush(parent);
    }

    private void ensureCustomerExists(Long customerId) {
        if (customerId == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "customerId is required");
        }
        Integer count = jdbc.queryForObject(
                "SELECT count(*) FROM sales.customers WHERE id = ?",
                Integer.class,
                customerId);
        if (count == null || count == 0) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Customer not found: " + customerId);
        }
    }

    private void validateDates(Quotation q) {
        if (q.getQuoteDate() != null && q.getValidUntil() != null
                && q.getValidUntil().isBefore(q.getQuoteDate())) {
            throw new ApiException(
                    PlatformErrorCode.VALIDATION_FAILED,
                    "validUntil cannot be earlier than quoteDate");
        }
    }
}
