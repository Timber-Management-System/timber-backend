package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.LabourRecordResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.LabourRecord;
import lk.timbertrack.felling.fr18_equipment_safety.repository.LabourRecordRepository;
import org.springframework.stereotype.Service;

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

    public LabourRecordService(LabourRecordRepository repository, AuditService audit) {
        super(repository, audit);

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
        // TODO(FR-18): On create: BR-10 EntryDeadlineRule on work_date.
    }

    @Override
    protected void beforeUpdate(LabourRecord e, LabourRecordRequest r) {
        // TODO(FR-18): block changes that the current status does not allow (for example after approval).
    }


}
