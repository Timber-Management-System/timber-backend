package lk.timbertrack.finance.fr47_wages.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.time.CompanyClock;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WageAdjustmentRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WageAdjustmentResponse;
import lk.timbertrack.finance.fr47_wages.api.dto.WageRecordRequest;
import lk.timbertrack.finance.fr47_wages.api.dto.WageRecordResponse;
import lk.timbertrack.finance.fr47_wages.domain.WageAdjustment;
import lk.timbertrack.finance.fr47_wages.domain.WageRecord;
import lk.timbertrack.finance.fr47_wages.repository.WageAdjustmentRepository;
import lk.timbertrack.finance.fr47_wages.repository.WageRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-47 Wages: business logic for finance.wage_records.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class WageRecordService extends CrudService<WageRecord, WageRecordRequest, WageRecordResponse> {

    private static final Set<String> FILTERS = Set.of("workerId", "weekStart", "status", "submittedBy", "approvedBy", "paidOn");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "workerId", "weekStart", "daysWorked", "overtimeHours", "gross", "deductions", "net", "status", "submittedBy", "approvedBy", "paidOn");
    private static final Set<String> SEARCH = Set.of();

    private final WageAdjustmentRepository wageAdjustmentRepository;

    public WageRecordService(WageRecordRepository repository, AuditService audit, WageAdjustmentRepository wageAdjustmentRepository) {
        super(repository, audit);
        this.wageAdjustmentRepository = wageAdjustmentRepository;
    }

    @Override
    protected String auditName() {
        return "finance.wage_records";
    }

    @Override
    protected WageRecord newEntity() {
        return new WageRecord();
    }

    @Override
    protected void apply(WageRecordRequest request, WageRecord entity) {
        WageRecordMapper.apply(request, entity);
    }

    @Override
    protected WageRecordResponse toResponse(WageRecord entity) {
        return WageRecordMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(WageRecordRequest request) {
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
    protected void beforeCreate(WageRecord e, WageRecordRequest r) {
        // TODO(FR-47): On create: BR-10 EntryDeadlineRule on week_start; compute gross / net from days_worked, overtime_hours and the worker rates.
        e.setSubmittedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(WageRecord e, WageRecordRequest r) {
        // TODO(FR-47): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Submit the week for approval.
     * Status: DRAFT -> SUBMITTED.
     */
    @Transactional
    public WageRecordResponse submit(Long id, ActionRequest body) {
        // TODO(FR-47): add any extra checks this step needs.
        return transition(id, body, "submit", Set.of("DRAFT"), "SUBMITTED", false, e -> { });
    }

    /**
     * Approve wages. BR-07 maker-checker.
     * Status: SUBMITTED -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public WageRecordResponse approve(Long id, ActionRequest body) {
        // TODO(FR-47): call BR-07 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("SUBMITTED"), "APPROVED", true, e -> { });
    }

    /**
     * Mark paid (set paid_on).
     * Status: APPROVED -> PAID.
     */
    @Transactional
    public WageRecordResponse pay(Long id, ActionRequest body) {
        // TODO(FR-47): add any extra checks this step needs.
        return transition(id, body, "pay", Set.of("APPROVED"), "PAID", false, e -> e.setPaidOn(CompanyClock.today()));
    }

    /** finance.wage_adjustments rows under one wage_records row. */
    @Transactional(readOnly = true)
    public List<WageAdjustmentResponse> listAdjustments(Long id) {
        load(id);
        return wageAdjustmentRepository.findByWageRecordIdOrderByIdAsc(id).stream().map(WageAdjustmentMapper::toResponse).toList();
    }

    /** Adds one finance.wage_adjustments row under a wage_records row. */
    @Transactional
    public WageAdjustmentResponse addWageAdjustment(Long id, WageAdjustmentRequest request) {
        load(id);
        // TODO(FR-47): check the parent's status allows new adjustments and apply any business rule.
        WageAdjustment child = new WageAdjustment();
        WageAdjustmentMapper.apply(request, child);
        child.setWageRecordId(id);
        child = wageAdjustmentRepository.saveAndFlush(child);
        WageAdjustmentResponse out = WageAdjustmentMapper.toResponse(child);
        audit.record("CREATE", "finance.wage_adjustments", child.getId(), null, out);
        return out;
    }
}
