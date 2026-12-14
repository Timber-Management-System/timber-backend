package lk.timbertrack.sales.fr38_dispatch.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchLineRequest;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchLineResponse;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchRequest;
import lk.timbertrack.sales.fr38_dispatch.api.dto.DispatchResponse;
import lk.timbertrack.sales.fr38_dispatch.domain.Dispatch;
import lk.timbertrack.sales.fr38_dispatch.domain.DispatchLine;
import lk.timbertrack.sales.fr38_dispatch.repository.DispatchLineRepository;
import lk.timbertrack.sales.fr38_dispatch.repository.DispatchRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-38 Dispatch: business logic for sales.dispatches.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class DispatchService extends CrudService<Dispatch, DispatchRequest, DispatchResponse> {

    private static final Set<String> FILTERS = Set.of("dispatchNo", "orderId", "dispatchDate", "vehicleId", "driverName", "status", "receivedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "dispatchNo", "orderId", "dispatchDate", "vehicleId", "driverName", "status", "receivedBy", "deliveredAt");
    private static final Set<String> SEARCH = Set.of("dispatchNo", "driverName");

    private final ReferenceGenerator references;
    private final DispatchLineRepository dispatchLineRepository;

    public DispatchService(DispatchRepository repository, AuditService audit, ReferenceGenerator references, DispatchLineRepository dispatchLineRepository) {
        super(repository, audit);
        this.references = references;
        this.dispatchLineRepository = dispatchLineRepository;
    }

    @Override
    protected String auditName() {
        return "sales.dispatches";
    }

    @Override
    protected Dispatch newEntity() {
        return new Dispatch();
    }

    @Override
    protected void apply(DispatchRequest request, Dispatch entity) {
        DispatchMapper.apply(request, entity);
    }

    @Override
    protected DispatchResponse toResponse(Dispatch entity) {
        return DispatchMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(DispatchRequest request) {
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
    protected void beforeCreate(Dispatch e, DispatchRequest r) {
        // TODO(FR-38): add business checks for a new row here (see README.md in this folder).
        if (e.getDispatchNo() == null) {
            e.setDispatchNo(references.next("DSP"));
        }
    }

    @Override
    protected void beforeUpdate(Dispatch e, DispatchRequest r) {
        // TODO(FR-38): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Load and leave: BR-05 stock available, BR-08 credit OK, post an OUT movement per line.
     * Status: SCHEDULED -> IN_TRANSIT.
     */
    @Transactional
    public DispatchResponse dispatch(Long id, ActionRequest body) {
        // TODO(FR-38): call BR-05, BR-08 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "dispatch", Set.of("SCHEDULED"), "IN_TRANSIT", false, e -> { });
    }

    /**
     * Record delivery (received_by, delivered_at).
     * Status: IN_TRANSIT -> DELIVERED.
     */
    @Transactional
    public DispatchResponse deliver(Long id, ActionRequest body) {
        // TODO(FR-38): add any extra checks this step needs.
        return transition(id, body, "deliver", Set.of("IN_TRANSIT"), "DELIVERED", false, e -> e.setDeliveredAt(Instant.now()));
    }

    /**
     * Cancel a scheduled dispatch.
     * Status: SCHEDULED -> CANCELLED.
     */
    @Transactional
    public DispatchResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-38): add any extra checks this step needs.
        return transition(id, body, "cancel", Set.of("SCHEDULED"), "CANCELLED", false, e -> { });
    }

    /** sales.dispatch_lines rows under one dispatches row. */
    @Transactional(readOnly = true)
    public List<DispatchLineResponse> listLines(Long id) {
        load(id);
        return dispatchLineRepository.findByDispatchIdOrderByIdAsc(id).stream().map(DispatchLineMapper::toResponse).toList();
    }

    /** Adds one sales.dispatch_lines row under a dispatches row. */
    @Transactional
    public DispatchLineResponse addDispatchLine(Long id, DispatchLineRequest request) {
        load(id);
        // TODO(FR-38): check the parent's status allows new lines and apply any business rule.
        DispatchLine child = new DispatchLine();
        DispatchLineMapper.apply(request, child);
        child.setDispatchId(id);
        child = dispatchLineRepository.saveAndFlush(child);
        DispatchLineResponse out = DispatchLineMapper.toResponse(child);
        audit.record("CREATE", "sales.dispatch_lines", child.getId(), null, out);
        return out;
    }
}
