
package lk.timbertrack.inventory.fr34_stock_valuation.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.inventory.fr34_stock_valuation.api.dto.StockValuationRequest;
import lk.timbertrack.inventory.fr34_stock_valuation.api.dto.StockValuationResponse;
import lk.timbertrack.inventory.fr34_stock_valuation.domain.StockValuationSnapshot;
import lk.timbertrack.inventory.fr34_stock_valuation.repository.StockValuationSnapshotRepository;
import org.springframework.stereotype.Service;

/**
 * FR-34 Stock valuation: business logic for inventory.stock_valuation_snapshots.
 * List / get / create / update are handled by CrudService
 * (paging, filters, version check, audit log).
 * This FR does not own additional business rules.
 */
@Service
public class StockValuationService extends CrudService<StockValuationSnapshot, StockValuationRequest, StockValuationResponse> {

    private static final Set<String> FILTERS = Set.of("snapshotDate", "itemId", "locationId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "snapshotDate", "itemId", "locationId", "quantityM3", "unitCost", "valueLkr");
    private static final Set<String> SEARCH = Set.of();

    public StockValuationService(StockValuationSnapshotRepository repository, AuditService audit) {
        super(repository, audit);
    }

    @Override
    protected String auditName() {
        return "inventory.stock_valuation_snapshots";
    }

    @Override
    protected StockValuationSnapshot newEntity() {
        return new StockValuationSnapshot();
    }

    @Override
    protected void apply(StockValuationRequest request, StockValuationSnapshot entity) {
        StockValuationMapper.apply(request, entity);
    }

    @Override
    protected StockValuationResponse toResponse(StockValuationSnapshot entity) {
        return StockValuationMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(StockValuationRequest request) {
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
    protected void beforeCreate(StockValuationSnapshot entity, StockValuationRequest request) {
        // No additional FR-34 business rules.
    }

    @Override
    protected void beforeUpdate(StockValuationSnapshot entity, StockValuationRequest request) {
        // No additional FR-34 business rules.
    }
}
