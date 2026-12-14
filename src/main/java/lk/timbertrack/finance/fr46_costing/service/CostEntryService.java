package lk.timbertrack.finance.fr46_costing.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.finance.fr46_costing.api.dto.CostEntryRequest;
import lk.timbertrack.finance.fr46_costing.api.dto.CostEntryResponse;
import lk.timbertrack.finance.fr46_costing.domain.CostEntry;
import lk.timbertrack.finance.fr46_costing.repository.CostEntryRepository;
import org.springframework.stereotype.Service;

/**
 * FR-46 Costing: business logic for finance.cost_entries.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class CostEntryService extends CrudService<CostEntry, CostEntryRequest, CostEntryResponse> {

    private static final Set<String> FILTERS = Set.of("sourceType", "sourceId", "processingOrderId", "batchNo", "category", "costDate");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "sourceType", "sourceId", "processingOrderId", "batchNo", "category", "amount", "costDate");
    private static final Set<String> SEARCH = Set.of("batchNo", "category");

    public CostEntryService(CostEntryRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "finance.cost_entries";
    }

    @Override
    protected CostEntry newEntity() {
        return new CostEntry();
    }

    @Override
    protected void apply(CostEntryRequest request, CostEntry entity) {
        CostEntryMapper.apply(request, entity);
    }

    @Override
    protected CostEntryResponse toResponse(CostEntry entity) {
        return CostEntryMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(CostEntryRequest request) {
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
    protected void beforeCreate(CostEntry e, CostEntryRequest r) {
        // TODO(FR-46): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(CostEntry e, CostEntryRequest r) {
        // TODO(FR-46): block changes that the current status does not allow (for example after approval).
    }


}
