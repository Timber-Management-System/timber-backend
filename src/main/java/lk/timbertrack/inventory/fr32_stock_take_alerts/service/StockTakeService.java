package lk.timbertrack.inventory.fr32_stock_take_alerts.service;

import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeCountRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeCountResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeRequest;
import lk.timbertrack.inventory.fr32_stock_take_alerts.api.dto.StockTakeResponse;
import lk.timbertrack.inventory.fr32_stock_take_alerts.domain.StockTakeCount;
import lk.timbertrack.inventory.fr32_stock_take_alerts.domain.StockTakeSession;
import lk.timbertrack.inventory.fr32_stock_take_alerts.repository.StockTakeCountRepository;
import lk.timbertrack.inventory.fr32_stock_take_alerts.repository.StockTakeSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-32 Stock take and alerts: business logic for inventory.stock_take_sessions.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class StockTakeService extends CrudService<StockTakeSession, StockTakeRequest, StockTakeResponse> {

    private static final Set<String> FILTERS = Set.of("sessionNo", "locationId", "countDate", "status", "startedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "sessionNo", "locationId", "countDate", "status", "startedBy");
    private static final Set<String> SEARCH = Set.of("sessionNo");

    private final ReferenceGenerator references;
    private final StockTakeCountRepository stockTakeCountRepository;

    public StockTakeService(StockTakeSessionRepository repository, AuditService audit, ReferenceGenerator references, StockTakeCountRepository stockTakeCountRepository) {
        super(repository, audit);
        this.references = references;
        this.stockTakeCountRepository = stockTakeCountRepository;
    }

    @Override
    protected String auditName() {
        return "inventory.stock_take_sessions";
    }

    @Override
    protected StockTakeSession newEntity() {
        return new StockTakeSession();
    }

    @Override
    protected void apply(StockTakeRequest request, StockTakeSession entity) {
        StockTakeMapper.apply(request, entity);
    }

    @Override
    protected StockTakeResponse toResponse(StockTakeSession entity) {
        return StockTakeMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(StockTakeRequest request) {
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
    protected void beforeCreate(StockTakeSession e, StockTakeRequest r) {
        // TODO(FR-32): add business checks for a new row here (see README.md in this folder).
        if (e.getSessionNo() == null) {
            e.setSessionNo(references.next("STK"));
        }
        e.setStartedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(StockTakeSession e, StockTakeRequest r) {
        // TODO(FR-32): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Submit the counts.
     * Status: OPEN -> SUBMITTED.
     */
    @Transactional
    public StockTakeResponse submit(Long id, ActionRequest body) {
        // TODO(FR-32): add any extra checks this step needs.
        return transition(id, body, "submit", Set.of("OPEN"), "SUBMITTED", false, e -> { });
    }

    /**
     * Approve: create a stock adjustment for each variance (BR-09). BR-07 maker-checker.
     * Status: SUBMITTED -> APPROVED. Records approved_by / approved_at and checks BR-07 (maker cannot approve).
     */
    @Transactional
    public StockTakeResponse approve(Long id, ActionRequest body) {
        // TODO(FR-32): call BR-07, BR-09 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "approve", Set.of("SUBMITTED"), "APPROVED", true, e -> { });
    }

    /** inventory.stock_take_counts rows under one stock_take_sessions row. */
    @Transactional(readOnly = true)
    public List<StockTakeCountResponse> listCounts(Long id) {
        load(id);
        return stockTakeCountRepository.findBySessionIdOrderByIdAsc(id).stream().map(StockTakeCountMapper::toResponse).toList();
    }

    /** Adds one inventory.stock_take_counts row under a stock_take_sessions row. */
    @Transactional
    public StockTakeCountResponse addStockTakeCount(Long id, StockTakeCountRequest request) {
        load(id);
        // TODO(FR-32): check the parent's status allows new counts and apply any business rule.
        StockTakeCount child = new StockTakeCount();
        StockTakeCountMapper.apply(request, child);
        child.setSessionId(id);
        child = stockTakeCountRepository.saveAndFlush(child);
        StockTakeCountResponse out = StockTakeCountMapper.toResponse(child);
        audit.record("CREATE", "inventory.stock_take_counts", child.getId(), null, out);
        return out;
    }
}
