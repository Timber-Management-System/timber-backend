package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.time.Instant;
import java.time.LocalTime;
import java.util.Map;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.error.PlatformErrorCode;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.EquipmentUsage;
import lk.timbertrack.felling.fr18_equipment_safety.repository.EquipmentUsageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-18 Equipment, labour and safety: business logic for felling.equipment_usage.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * The record follows the approval workflow in {@link RecordWorkflow}. See README.md in this folder.
 */
@Service
public class EquipmentUsageService extends CrudService<EquipmentUsage, EquipmentUsageRequest, EquipmentUsageResponse> {

    private static final Set<String> FILTERS = Set.of("workOrderId", "equipment", "usedOn", "equipmentType", "equipmentCode",
            "condition", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "workOrderId", "equipment", "hours", "fuelLitres",
            "usedOn", "equipmentCode", "status");
    private static final Set<String> SEARCH = Set.of("equipment", "equipmentCode", "operatorName");
    private static final String WHAT = "equipment record";

    private final FieldRecordChecks checks;
    private final FieldRecordLookups lookups;

    public EquipmentUsageService(EquipmentUsageRepository repository, AuditService audit, FieldRecordChecks checks,
            FieldRecordLookups lookups) {
        super(repository, audit);
        this.checks = checks;
        this.lookups = lookups;
    }

    @Override
    protected String auditName() {
        return "felling.equipment_usage";
    }

    @Override
    protected EquipmentUsage newEntity() {
        return new EquipmentUsage();
    }

    @Override
    protected void apply(EquipmentUsageRequest request, EquipmentUsage entity) {
        EquipmentUsageMapper.apply(request, entity);
    }

    @Override
    protected EquipmentUsageResponse toResponse(EquipmentUsage e) {
        return EquipmentUsageMapper.toResponse(e, lookups.names(e.getWorkOrderId(), e.getCreatedBy(), e.getEditedBy(),
                e.getApprovedBy(), e.getVoidedBy()));
    }

    @Override
    protected Long versionOf(EquipmentUsageRequest request) {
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
    protected void beforeCreate(EquipmentUsage e, EquipmentUsageRequest r) {
        requireMachine(e);
        applyShift(e, r.startTime(), r.endTime());
        RecordWorkflow.requireHours(e.getHours());
        checks.requireOpenWorkOrder(e.getWorkOrderId());
        checks.requireWithinEntryDeadline(e.getUsedOn());                                        // BR-10
        FieldRecordChecks.requireHoursInDay(e.getHours(), null, "hours");
        e.setEditedBy(CurrentUser.idOrNull());
        e.setStatus(RecordWorkflow.DRAFT);
        if (Boolean.TRUE.equals(r.submit())) {
            markSubmitted(e);
        }
    }

    /**
     * Records on a completed or cancelled work order are locked, and so are approved and void records. A changed date
     * is checked against BR-10 again.
     */
    @Override
    @Transactional
    public EquipmentUsageResponse update(Long id, EquipmentUsageRequest request) {
        EquipmentUsage current = load(id);
        checks.requireOpenWorkOrder(current.getWorkOrderId());
        RecordWorkflow.requireOpen(current.getStatus(), WHAT);
        if (request.usedOn() != null && !request.usedOn().equals(current.getUsedOn())) {
            checks.requireWithinEntryDeadline(request.usedOn());                                 // BR-10
        }
        return super.update(id, request);
    }

    @Override
    protected void beforeUpdate(EquipmentUsage e, EquipmentUsageRequest r) {
        if (r.workOrderId() != null) {
            checks.requireOpenWorkOrder(e.getWorkOrderId());
        }
        requireMachine(e);
        LocalTime start = r.startTime() != null ? r.startTime() : FieldRecordLookups.timeOf(e.getStartedAt());
        LocalTime end = r.endTime() != null ? r.endTime() : FieldRecordLookups.timeOf(e.getEndedAt());
        if (r.startTime() != null || r.endTime() != null || r.usedOn() != null) {
            applyShift(e, start, end);
        }
        FieldRecordChecks.requireHoursInDay(e.getHours(), null, "hours");
        e.setEditedBy(CurrentUser.idOrNull());
        if (Boolean.TRUE.equals(r.submit()) && RecordWorkflow.DRAFT.equals(e.getStatus())) {
            markSubmitted(e);
        }
    }

    // ---- workflow -----------------------------------------------------------------------------------------------

    /** DRAFT -> SUBMITTED: sent for approval. */
    @Transactional
    public EquipmentUsageResponse submit(Long id, ActionRequest body) {
        return transition(id, body, "submit", Set.of(RecordWorkflow.DRAFT), RecordWorkflow.SUBMITTED, false, this::markSubmitted);
    }

    /** SUBMITTED -> APPROVED (locked). BR-07: not by the person who entered or last changed it. */
    @Transactional
    public EquipmentUsageResponse approve(Long id, ActionRequest body) {
        EquipmentUsage current = load(id);
        if (RecordWorkflow.SUBMITTED.equals(current.getStatus())) {
            RecordWorkflow.requireChecker(current.getCreatedBy(), current.getEditedBy());
        }
        return transition(id, body, "approve", Set.of(RecordWorkflow.SUBMITTED), RecordWorkflow.APPROVED, true, e -> { });
    }

    /** SUBMITTED -> DRAFT: returned for correction with a note. BR-07 as for approve. */
    @Transactional
    public EquipmentUsageResponse returnForCorrection(Long id, ActionRequest body) {
        requireReason(body);
        EquipmentUsage current = load(id);
        if (RecordWorkflow.SUBMITTED.equals(current.getStatus())) {
            RecordWorkflow.requireChecker(current.getCreatedBy(), current.getEditedBy());
        }
        return transition(id, body, "return", Set.of(RecordWorkflow.SUBMITTED), RecordWorkflow.DRAFT, false,
                e -> e.setReturnNote(body.reason().trim()));
    }

    /** DRAFT or SUBMITTED -> VOID, with a reason (BR-09: the record stays). */
    @Transactional
    public EquipmentUsageResponse voidRecord(Long id, ActionRequest body) {
        requireReason(body);
        return transition(id, body, "void", RecordWorkflow.OPEN, RecordWorkflow.VOID, false, e -> {
            e.setVoidReason(body.reason().trim());
            e.setVoidedBy(CurrentUser.idOrNull());
        });
    }

    // ---- helpers ------------------------------------------------------------------------------------------------

    private void markSubmitted(EquipmentUsage e) {
        e.setStatus(RecordWorkflow.SUBMITTED);
        e.setSubmittedAt(Instant.now());
        e.setReturnNote(null);
    }

    /** The machine is its code, or the older free-text name; the free-text name falls back to the code. */
    private static void requireMachine(EquipmentUsage e) {
        boolean noCode = e.getEquipmentCode() == null || e.getEquipmentCode().isBlank();
        boolean noName = e.getEquipment() == null || e.getEquipment().isBlank();
        if (noCode && noName) {
            throw new ApiException(PlatformErrorCode.VALIDATION_FAILED, "Give the equipment code", Map.of("field", "equipmentCode"));
        }
        if (noName) {
            e.setEquipment(e.getEquipmentCode());
        }
    }

    private static void applyShift(EquipmentUsage e, LocalTime start, LocalTime end) {
        RecordWorkflow.Shift shift = RecordWorkflow.shift(e.getUsedOn(), start, end, "endTime");
        if (shift != null) {
            e.setStartedAt(shift.startedAt());
            e.setEndedAt(shift.endedAt());
            e.setHours(shift.hours());
        }
    }
}
