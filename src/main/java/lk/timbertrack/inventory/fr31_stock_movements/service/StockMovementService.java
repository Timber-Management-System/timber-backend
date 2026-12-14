package lk.timbertrack.inventory.fr31_stock_movements.service;

import java.time.Instant;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockMovementRequest;
import lk.timbertrack.inventory.fr31_stock_movements.api.dto.StockMovementResponse;
import lk.timbertrack.inventory.fr31_stock_movements.domain.StockMovement;
import lk.timbertrack.inventory.fr31_stock_movements.repository.StockMovementRepository;
import org.springframework.stereotype.Service;

/**
 * FR-31 Stock movements and adjustments: business logic for inventory.stock_movements.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class StockMovementService extends CrudService<StockMovement, StockMovementRequest, StockMovementResponse> {

    private static final Set<String> FILTERS = Set.of("movementNo", "itemId", "type", "fromLocationId", "toLocationId", "direction", "reason", "referenceType", "referenceId", "status", "postedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "movementNo", "itemId", "type", "fromLocationId", "toLocationId", "quantityM3", "direction", "reason", "referenceType", "referenceId", "status", "postedAt", "postedBy");
    private static final Set<String> SEARCH = Set.of("movementNo", "referenceType");

    public StockMovementService(StockMovementRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "inventory.stock_movements";
    }

    @Override
    protected StockMovement newEntity() {
        return new StockMovement();
    }

    @Override
    protected void apply(StockMovementRequest request, StockMovement entity) {
        StockMovementMapper.apply(request, entity);
    }

    @Override
    protected StockMovementResponse toResponse(StockMovement entity) {
        return StockMovementMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(StockMovementRequest request) {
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
    protected void beforeCreate(StockMovement e, StockMovementRequest r) {
        // TODO(FR-31): add business checks for a new row here (see README.md in this folder).
        e.setPostedBy(CurrentUser.idOrNull());
        if (e.getPostedAt() == null) {
            e.setPostedAt(Instant.now());
        }
    }

    @Override
    protected void beforeUpdate(StockMovement e, StockMovementRequest r) {
        // TODO(FR-31): block changes that the current status does not allow (for example after approval).
    }


}
