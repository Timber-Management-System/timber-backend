package lk.timbertrack.inventory.fr29_stock_overview.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockReservationRequest;
import lk.timbertrack.inventory.fr29_stock_overview.api.dto.StockReservationResponse;
import lk.timbertrack.inventory.fr29_stock_overview.domain.StockReservation;
import lk.timbertrack.inventory.fr29_stock_overview.repository.StockReservationRepository;
import org.springframework.stereotype.Service;

/**
 * FR-29 Stock overview: business logic for inventory.stock_reservations.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class StockReservationService extends CrudService<StockReservation, StockReservationRequest, StockReservationResponse> {

    private static final Set<String> FILTERS = Set.of("itemId", "referenceType", "referenceId", "status");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "itemId", "referenceType", "referenceId", "reservedM3", "status", "expiresAt");
    private static final Set<String> SEARCH = Set.of();

    public StockReservationService(StockReservationRepository repository, AuditService audit) {
        super(repository, audit);

    }

    @Override
    protected String auditName() {
        return "inventory.stock_reservations";
    }

    @Override
    protected StockReservation newEntity() {
        return new StockReservation();
    }

    @Override
    protected void apply(StockReservationRequest request, StockReservation entity) {
        StockReservationMapper.apply(request, entity);
    }

    @Override
    protected StockReservationResponse toResponse(StockReservation entity) {
        return StockReservationMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(StockReservationRequest request) {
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
    protected void beforeCreate(StockReservation e, StockReservationRequest r) {
        // TODO(FR-29): add business checks for a new row here (see README.md in this folder).
    }

    @Override
    protected void beforeUpdate(StockReservation e, StockReservationRequest r) {
        // TODO(FR-29): block changes that the current status does not allow (for example after approval).
    }


}
