package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalTime;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.LabourRecord;
import lk.timbertrack.felling.fr18_equipment_safety.repository.LabourRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-18 Equipment, labour and safety: business logic for felling.labour_records.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * The record follows the approval workflow in {@link RecordWorkflow}; approved hours feed FR-47 wages.
 */
@Service
public class LabourRecordService extends CrudService<LabourRecord, LabourRecordRequest, LabourRecordResponse> {

    private static final Set<String> FILTERS = Set.of("workOrderId", "workerId", "workDate", "task", "role", "attendance", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "workOrderId", "workerId", "workDate", "hours",
            "overtimeHours", "task", "status");
    private static final Set<String> SEARCH = Set.of("task", "workerName");
    /** Attendance that records no working time. */
    private static final Set<String> NOT_WORKING = Set.of("ABSENT", "LEAVE");
    private static final String WHAT = "labour record";

    private final FieldRecordChecks checks;
    private final FieldRecordLookups lookups;

    public LabourRecordService(LabourRecordRepository repository, AuditService audit, FieldRecordChecks checks,
            FieldRecordLookups lookups) {
        super(repository, audit);
        this.checks = checks;
        this.lookups = lookups;
    }

    @Override
    protected String auditName() {
        return "felling.labour_records";
    }

    @Override
    protected LabourRecord newEntity() {
        return new LabourRecord();
    }

    @Override
    protected void apply(LabourRecordRequest request, LabourRecord entity) {
        LabourRecordMapper.apply(request, entity);
    }

    @Override
    protected LabourRecordResponse toResponse(LabourRecord e) {
        Optional<FieldRecordLookups.Worker> worker = lookups.worker(e.getWorkerId());
        return LabourRecordMapper.toResponse(e, lookups.names(e.getWorkOrderId(), e.getCreatedBy(), e.getEditedBy(),
                e.getApprovedBy(), e.getVoidedBy()), worker.map(FieldRecordLookups.Worker::code).orElse(null),
                worker.map(FieldRecordLookups.Worker::name).orElse(null));
    }

    @Override
    protected Long versionOf(LabourRecordRequest request) {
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
    protected void beforeCreate(LabourRecord e, LabourRecordRequest r) {
        resolveWorker(e, r);
        if (e.getWorkerId() == null && e.getWorkerName() == null) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Pick the worker, or type the name of a casual worker",
                    Map.of("field", "workerName"));
        }
        applyShift(e, r.startTime(), r.endTime());
        RecordWorkflow.requireHours(e.getHours());
        checks.requireOpenWorkOrder(e.getWorkOrderId());
        checks.requireWithinEntryDeadline(e.getWorkDate());                                      // BR-10
        FieldRecordChecks.requireHoursInDay(e.getHours(), e.getOvertimeHours(), "overtimeHours");
        e.setEditedBy(CurrentUser.idOrNull());
        e.setStatus(RecordWorkflow.DRAFT);
        if (Boolean.TRUE.equals(r.submit())) {
            markSubmitted(e);
        }
    }

    /**
     * Records on a completed or cancelled work order are locked, and so are approved and void records. A changed work
     * date is checked against BR-10 again.
     */
    @Override
    @Transactional
    public LabourRecordResponse update(Long id, LabourRecordRequest request) {
        LabourRecord current = load(id);
        checks.requireOpenWorkOrder(current.getWorkOrderId());
        RecordWorkflow.requireOpen(current.getStatus(), WHAT);
        if (request.workDate() != null && !request.workDate().equals(current.getWorkDate())) {
            checks.requireWithinEntryDeadline(request.workDate());                               // BR-10
        }
        return super.update(id, request);
    }

    @Override
    protected void beforeUpdate(LabourRecord e, LabourRecordRequest r) {
        if (r.workOrderId() != null) {
            checks.requireOpenWorkOrder(e.getWorkOrderId());
        }
        resolveWorker(e, r);
        LocalTime start = r.startTime() != null ? r.startTime() : FieldRecordLookups.timeOf(e.getStartedAt());
        LocalTime end = r.endTime() != null ? r.endTime() : FieldRecordLookups.timeOf(e.getEndedAt());
        if (r.startTime() != null || r.endTime() != null || r.workDate() != null || r.attendance() != null) {
            applyShift(e, start, end);
        }
        FieldRecordChecks.requireHoursInDay(e.getHours(), e.getOvertimeHours(), "overtimeHours");
        e.setEditedBy(CurrentUser.idOrNull());
        if (Boolean.TRUE.equals(r.submit()) && RecordWorkflow.DRAFT.equals(e.getStatus())) {
            markSubmitted(e);
        }
    }

    // ---- workflow -----------------------------------------------------------------------------------------------

    /** DRAFT -> SUBMITTED: sent for approval. */
    @Transactional
    public LabourRecordResponse submit(Long id, ActionRequest body) {
        return transition(id, body, "submit", Set.of(RecordWorkflow.DRAFT), RecordWorkflow.SUBMITTED, false, this::markSubmitted);
    }

    /** SUBMITTED -> APPROVED (locked; the hours now count for FR-47 wages). BR-07 as in {@link RecordWorkflow}. */
    @Transactional
    public LabourRecordResponse approve(Long id, ActionRequest body) {
        LabourRecord current = load(id);
        if (RecordWorkflow.SUBMITTED.equals(current.getStatus())) {
            RecordWorkflow.requireChecker(current.getCreatedBy(), current.getEditedBy());
        }
        return transition(id, body, "approve", Set.of(RecordWorkflow.SUBMITTED), RecordWorkflow.APPROVED, true, e -> { });
    }

    /** SUBMITTED -> DRAFT: returned for correction with a note. BR-07 as for approve. */
    @Transactional
    public LabourRecordResponse returnForCorrection(Long id, ActionRequest body) {
        requireReason(body);
        LabourRecord current = load(id);
        if (RecordWorkflow.SUBMITTED.equals(current.getStatus())) {
            RecordWorkflow.requireChecker(current.getCreatedBy(), current.getEditedBy());
        }
        return transition(id, body, "return", Set.of(RecordWorkflow.SUBMITTED), RecordWorkflow.DRAFT, false,
                e -> e.setReturnNote(body.reason().trim()));
    }

    /** DRAFT or SUBMITTED -> VOID, with a reason (BR-09: the record stays). */
    @Transactional
    public LabourRecordResponse voidRecord(Long id, ActionRequest body) {
        requireReason(body);
        return transition(id, body, "void", RecordWorkflow.OPEN, RecordWorkflow.VOID, false, e -> {
            e.setVoidReason(body.reason().trim());
            e.setVoidedBy(CurrentUser.idOrNull());
        });
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private void markSubmitted(LabourRecord e) {
        e.setStatus(RecordWorkflow.SUBMITTED);
        e.setSubmittedAt(Instant.now());
        e.setReturnNote(null);
    }

    /** An employee number picks the worker; a typed name alone is a casual worker. */
    private void resolveWorker(LabourRecord e, LabourRecordRequest r) {
        if (r.workerCode() != null && !r.workerCode().isBlank()) {
            e.setWorkerId(lookups.workerIdByCode(r.workerCode()));
        } else if (r.workerCode() != null && r.workerId() == null && e.getWorkerName() != null) {
            e.setWorkerId(null);                       // the employee number was cleared: now a casual worker
        }
    }

    /** Absent or on leave: no hours. Otherwise the start and end time give the hours when both are there. */
    private static void applyShift(LabourRecord e, LocalTime start, LocalTime end) {
        if (e.getAttendance() != null && NOT_WORKING.contains(e.getAttendance())) {
            e.setStartedAt(null);
            e.setEndedAt(null);
            e.setHours(BigDecimal.ZERO);
            e.setOvertimeHours(BigDecimal.ZERO);
            return;
        }
        RecordWorkflow.Shift shift = RecordWorkflow.shift(e.getWorkDate(), start, end, "endTime");
        if (shift != null) {
            e.setStartedAt(shift.startedAt());
            e.setEndedAt(shift.endedAt());
            e.setHours(shift.hours());
        }
    }
}
