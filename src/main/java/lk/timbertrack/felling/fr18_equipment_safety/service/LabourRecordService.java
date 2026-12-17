package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.LabourRecord;
import lk.timbertrack.felling.fr18_equipment_safety.repository.LabourRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-18 Equipment, labour and safety: business logic for felling.labour_records.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class LabourRecordService extends CrudService<LabourRecord, LabourRecordRequest, LabourRecordResponse> {

    private static final Set<String> FILTERS = Set.of("workOrderId", "workerId", "workDate", "task");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "workOrderId", "workerId", "workDate", "hours", "overtimeHours", "task");
    private static final Set<String> SEARCH = Set.of("task");

    private final FieldRecordChecks checks;

    public LabourRecordService(LabourRecordRepository repository, AuditService audit, FieldRecordChecks checks) {
        super(repository, audit);
        this.checks = checks;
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
    protected LabourRecordResponse toResponse(LabourRecord entity) {
        return LabourRecordMapper.toResponse(entity);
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
        checks.requireOpenWorkOrder(e.getWorkOrderId());
        checks.requireWithinEntryDeadline(e.getWorkDate());                                      // BR-10
        FieldRecordChecks.requireHoursInDay(e.getHours(), e.getOvertimeHours(), "overtimeHours");
    }

    /**
     * Labour records have no status of their own: they follow their work order. A record on a completed or cancelled
     * work order is locked, and a changed work date is checked against BR-10 again.
     */
    @Override
    @Transactional
    public LabourRecordResponse update(Long id, LabourRecordRequest request) {
        LabourRecord current = load(id);
        checks.requireOpenWorkOrder(current.getWorkOrderId());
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
        FieldRecordChecks.requireHoursInDay(e.getHours(), e.getOvertimeHours(), "overtimeHours");
    }


}
