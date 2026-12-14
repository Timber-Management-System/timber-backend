package lk.timbertrack.inventory.fr29_stock_overview.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemRequest;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockItemResponse;
import lk.timbertrack.inventory.fr29_stock_overview.domain.StockItem;
import lk.timbertrack.inventory.fr29_stock_overview.repository.StockItemRepository;
import org.springframework.stereotype.Service;

/**
 * FR-29 Stock overview: business logic for inventory.stock_items.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class StockItemService extends CrudService<StockItem, StockItemRequest, StockItemResponse> {

    private static final Set<String> FILTERS = Set.of("itemCode", "itemType", "speciesId", "grade", "size", "locationId", "batchNo", "logId", "onHandQty", "reservedQty", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "itemCode", "itemType", "speciesId", "grade", "size", "lengthM", "locationId", "batchNo", "logId", "onHandM3", "reservedM3", "onHandQty", "reservedQty", "minThresholdM3", "unitCost", "status");
    private static final Set<String> SEARCH = Set.of("itemCode", "batchNo", "grade");

    public StockItemService(StockItemRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "inventory.stock_items";
    }

    @Override
    protected StockItem newEntity() {
        return new StockItem();
    }

    @Override
    protected void apply(StockItemRequest request, StockItem entity) {
        StockItemMapper.apply(request, entity);
    }

    @Override
    protected StockItemResponse toResponse(StockItem entity) {
        return StockItemMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(StockItemRequest request) {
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
    protected void beforeCreate(StockItem e, StockItemRequest r) {
        // TODO(FR-29): Quantities (on_hand_m3, reserved_m3) change only through stock movements (FR-31), never through this resource.
    }

    @Override
    protected void beforeUpdate(StockItem e, StockItemRequest r) {
        // TODO(FR-29): block changes that the current status does not allow (for example after approval).
    }


}
