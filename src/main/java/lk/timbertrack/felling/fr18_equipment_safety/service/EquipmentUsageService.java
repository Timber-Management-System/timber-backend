package lk.timbertrack.felling.fr18_equipment_safety.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageRequest;
import lk.timbertrack.felling.fr18_equipment_safety.api.dto.EquipmentUsageResponse;
import lk.timbertrack.felling.fr18_equipment_safety.domain.EquipmentUsage;
import lk.timbertrack.felling.fr18_equipment_safety.repository.EquipmentUsageRepository;
import org.springframework.stereotype.Service;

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

    public EquipmentUsageService(EquipmentUsageRepository repository, AuditService audit) {
        super(repository, audit);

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
        // TODO(FR-18): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(EquipmentUsage e, EquipmentUsageRequest r) {
        // TODO(FR-18): block changes that the current status does not allow (for example after approval).
    }


}
