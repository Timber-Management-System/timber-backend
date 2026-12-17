package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.EquipmentUsage;
import lk.timbertrack.felling.fr18_equipment_safety.repository.EquipmentUsageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-18 Equipment, labour and safety: business logic for felling.equipment_usage.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class EquipmentUsageService extends CrudService<EquipmentUsage, EquipmentUsageRequest, EquipmentUsageResponse> {

    private static final Set<String> FILTERS = Set.of("workOrderId", "equipment", "usedOn");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "workOrderId", "equipment", "hours", "fuelLitres", "usedOn");
    private static final Set<String> SEARCH = Set.of("equipment");

    private final FieldRecordChecks checks;

    public EquipmentUsageService(EquipmentUsageRepository repository, AuditService audit, FieldRecordChecks checks) {
        super(repository, audit);
        this.checks = checks;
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
    protected EquipmentUsageResponse toResponse(EquipmentUsage entity) {
        return EquipmentUsageMapper.toResponse(entity);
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
        checks.requireOpenWorkOrder(e.getWorkOrderId());
        checks.requireWithinEntryDeadline(e.getUsedOn());                                        // BR-10
        FieldRecordChecks.requireHoursInDay(e.getHours(), null, "hours");
    }

    /**
     * Equipment usage has no status of its own: it follows its work order. A record on a completed or cancelled
     * work order is locked, and a changed date is checked against BR-10 again.
     */
    @Override
    @Transactional
    public EquipmentUsageResponse update(Long id, EquipmentUsageRequest request) {
        EquipmentUsage current = load(id);
        checks.requireOpenWorkOrder(current.getWorkOrderId());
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
        FieldRecordChecks.requireHoursInDay(e.getHours(), null, "hours");
    }


}
