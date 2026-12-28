package lk.timbertrack.inventory.fr30_stock_by_location.service;

import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.error.ApiException;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationRequest;
import lk.timbertrack.inventory.fr30_stock_by_location.api.dto.LocationResponse;
import lk.timbertrack.inventory.fr30_stock_by_location.domain.Location;
import lk.timbertrack.inventory.fr30_stock_by_location.repository.LocationRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * FR-30 Stock by location: business logic for inventory.locations.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class LocationService extends CrudService<Location, LocationRequest, LocationResponse> {

    private static final Set<String> FILTERS = Set.of("code", "name", "type", "parentId", "active");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "code", "name", "type", "parentId", "active");
    private static final Set<String> SEARCH = Set.of("code", "name");
    /** The location given by the first parameter and everything inside it. */
    private static final String TREE = """
            WITH RECURSIVE tree(id) AS (
                SELECT id FROM inventory.locations WHERE id = ?
                UNION
                SELECT c.id FROM inventory.locations c JOIN tree t ON c.parent_id = t.id
            )
            """;

    /** Plain JDBC, so the checks see the stored rows without flushing the edited entity first. */
    private final JdbcTemplate jdbc;

    public LocationService(LocationRepository repository, AuditService audit, JdbcTemplate jdbc) {
        super(repository, audit);
        this.jdbc = jdbc;
    }

    @Override
    protected String auditName() {
        return "inventory.locations";
    }

    @Override
    protected Location newEntity() {
        return new Location();
    }

    @Override
    protected void apply(LocationRequest request, Location entity) {
        LocationMapper.apply(request, entity);
    }

    @Override
    protected LocationResponse toResponse(Location entity) {
        return LocationMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(LocationRequest request) {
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
    protected void beforeCreate(Location e, LocationRequest r) {
        requireFreeCode(e.getCode(), null);
        requireValidParent(e.getParentId(), null);
    }

    @Override
    protected void beforeUpdate(Location e, LocationRequest r) {
        if (r.code() != null) {
            requireFreeCode(e.getCode(), e.getId());
        }
        if (r.parentId() != null || Boolean.TRUE.equals(r.active())) {
            requireValidParent(e.getParentId(), e.getId());
        }
        if (Boolean.FALSE.equals(r.active())) {
            requireEmpty(e.getId());
        }
    }

    private void requireFreeCode(String code, Long id) {
        if (count("SELECT count(*) FROM inventory.locations WHERE lower(code) = lower(?) AND id IS DISTINCT FROM ?", code, id) > 0) {
            throw new ApiException(LocationErrorCode.DUPLICATE_LOCATION_CODE, "A location with the code " + code + " already exists");
        }
    }

    /** The parent must be an active location that is not this one or one inside it. */
    private void requireValidParent(Long parentId, Long id) {
        if (parentId == null) {
            return;
        }
        if (count("SELECT count(*) FROM inventory.locations WHERE id = ? AND active", parentId) == 0) {
            throw new ApiException(LocationErrorCode.INVALID_PARENT, "Choose an active parent location");
        }
        if (id != null && count(TREE + "SELECT count(*) FROM tree WHERE id = ?", id, parentId) > 0) {
            throw new ApiException(LocationErrorCode.INVALID_PARENT, "A location cannot be inside itself");
        }
    }

    private void requireEmpty(Long id) {
        if (count(TREE + "SELECT count(*) FROM inventory.stock_items WHERE on_hand_m3 > 0 AND location_id IN (SELECT id FROM tree)",
                id) > 0) {
            throw new ApiException(LocationErrorCode.LOCATION_IN_USE, "Stock is still held here. Move it before deactivating");
        }
        if (count("SELECT count(*) FROM inventory.locations WHERE parent_id = ? AND active", id) > 0) {
            throw new ApiException(LocationErrorCode.LOCATION_IN_USE, "Deactivate the locations inside this one first");
        }
    }

    private long count(String sql, Object... args) {
        Long n = jdbc.queryForObject(sql, Long.class, args);
        return n == null ? 0 : n;
    }
}
