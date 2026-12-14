package lk.timbertrack.felling.fr15_work_orders.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.security.CurrentUser;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEquipmentRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEquipmentResponse;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEventRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderEventResponse;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderResponse;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderTreeRequest;
import lk.timbertrack.felling.fr15_work_orders.api.dto.WorkOrderTreeResponse;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrder;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderEquipment;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderEvent;
import lk.timbertrack.felling.fr15_work_orders.domain.WorkOrderTree;
import lk.timbertrack.felling.fr15_work_orders.repository.WorkOrderEquipmentRepository;
import lk.timbertrack.felling.fr15_work_orders.repository.WorkOrderEventRepository;
import lk.timbertrack.felling.fr15_work_orders.repository.WorkOrderRepository;
import lk.timbertrack.felling.fr15_work_orders.repository.WorkOrderTreeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-15 Work orders: business logic for felling.work_orders.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class WorkOrderService extends CrudService<WorkOrder, WorkOrderRequest, WorkOrderResponse> {

    private static final Set<String> FILTERS = Set.of("woNo", "permitId", "siteId", "teamId", "plannedStart", "plannedEnd", "status", "instructions", "issuedBy");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "woNo", "permitId", "siteId", "teamId", "plannedStart", "plannedEnd", "status", "instructions", "issuedBy");
    private static final Set<String> SEARCH = Set.of("woNo");

    private final ReferenceGenerator references;
    private final WorkOrderTreeRepository workOrderTreeRepository;
    private final WorkOrderEquipmentRepository workOrderEquipmentRepository;
    private final WorkOrderEventRepository workOrderEventRepository;

    public WorkOrderService(WorkOrderRepository repository, AuditService audit, ReferenceGenerator references, WorkOrderTreeRepository workOrderTreeRepository, WorkOrderEquipmentRepository workOrderEquipmentRepository, WorkOrderEventRepository workOrderEventRepository) {
        super(repository, audit);
        this.references = references;
        this.workOrderTreeRepository = workOrderTreeRepository;
        this.workOrderEquipmentRepository = workOrderEquipmentRepository;
        this.workOrderEventRepository = workOrderEventRepository;
    }

    @Override
    protected String auditName() {
        return "felling.work_orders";
    }

    @Override
    protected WorkOrder newEntity() {
        return new WorkOrder();
    }

    @Override
    protected void apply(WorkOrderRequest request, WorkOrder entity) {
        WorkOrderMapper.apply(request, entity);
    }

    @Override
    protected WorkOrderResponse toResponse(WorkOrder entity) {
        return WorkOrderMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(WorkOrderRequest request) {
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
    protected void beforeCreate(WorkOrder e, WorkOrderRequest r) {
        // TODO(FR-15): add business checks for a new row here (see README.md in this folder).
        if (e.getWoNo() == null) {
            e.setWoNo(references.next("WO"));
        }
        e.setIssuedBy(CurrentUser.idOrNull());
    }

    @Override
    protected void beforeUpdate(WorkOrder e, WorkOrderRequest r) {
        // TODO(FR-15): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Start felling. BR-06: the felling permit must be ACTIVE and not expired.
     * Status: PLANNED -> IN_PROGRESS.
     */
    @Transactional
    public WorkOrderResponse start(Long id, ActionRequest body) {
        // TODO(FR-15): call BR-06 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "start", Set.of("PLANNED"), "IN_PROGRESS", false, e -> { });
    }

    /**
     * Mark the work order complete.
     * Status: IN_PROGRESS -> COMPLETED.
     */
    @Transactional
    public WorkOrderResponse complete(Long id, ActionRequest body) {
        // TODO(FR-15): add any extra checks this step needs.
        return transition(id, body, "complete", Set.of("IN_PROGRESS"), "COMPLETED", false, e -> { });
    }

    /**
     * Cancel with a reason.
     * Status: PLANNED / IN_PROGRESS -> CANCELLED.
     */
    @Transactional
    public WorkOrderResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-15): add any extra checks this step needs.
        return transition(id, body, "cancel", Set.of("PLANNED", "IN_PROGRESS"), "CANCELLED", false, e -> { });
    }

    /** felling.work_order_trees rows under one work_orders row. */
    @Transactional(readOnly = true)
    public List<WorkOrderTreeResponse> listTrees(Long id) {
        load(id);
        return workOrderTreeRepository.findByWorkOrderIdOrderByIdAsc(id).stream().map(WorkOrderTreeMapper::toResponse).toList();
    }

    /** Adds one felling.work_order_trees row under a work_orders row. */
    @Transactional
    public WorkOrderTreeResponse addWorkOrderTree(Long id, WorkOrderTreeRequest request) {
        load(id);
        // TODO(FR-15): check the parent's status allows new trees and apply any business rule.
        WorkOrderTree child = new WorkOrderTree();
        WorkOrderTreeMapper.apply(request, child);
        child.setWorkOrderId(id);
        child = workOrderTreeRepository.saveAndFlush(child);
        WorkOrderTreeResponse out = WorkOrderTreeMapper.toResponse(child);
        audit.record("CREATE", "felling.work_order_trees", child.getId(), null, out);
        return out;
    }

    /** felling.work_order_equipment rows under one work_orders row. */
    @Transactional(readOnly = true)
    public List<WorkOrderEquipmentResponse> listEquipment(Long id) {
        load(id);
        return workOrderEquipmentRepository.findByWorkOrderIdOrderByIdAsc(id).stream().map(WorkOrderEquipmentMapper::toResponse).toList();
    }

    /** Adds one felling.work_order_equipment row under a work_orders row. */
    @Transactional
    public WorkOrderEquipmentResponse addWorkOrderEquipment(Long id, WorkOrderEquipmentRequest request) {
        load(id);
        // TODO(FR-15): check the parent's status allows new equipment and apply any business rule.
        WorkOrderEquipment child = new WorkOrderEquipment();
        WorkOrderEquipmentMapper.apply(request, child);
        child.setWorkOrderId(id);
        child = workOrderEquipmentRepository.saveAndFlush(child);
        WorkOrderEquipmentResponse out = WorkOrderEquipmentMapper.toResponse(child);
        audit.record("CREATE", "felling.work_order_equipment", child.getId(), null, out);
        return out;
    }

    /** felling.work_order_events rows under one work_orders row. */
    @Transactional(readOnly = true)
    public List<WorkOrderEventResponse> listEvents(Long id) {
        load(id);
        return workOrderEventRepository.findByWorkOrderIdOrderByIdAsc(id).stream().map(WorkOrderEventMapper::toResponse).toList();
    }

    /** Adds one felling.work_order_events row under a work_orders row. */
    @Transactional
    public WorkOrderEventResponse addWorkOrderEvent(Long id, WorkOrderEventRequest request) {
        load(id);
        // TODO(FR-15): check the parent's status allows new events and apply any business rule.
        WorkOrderEvent child = new WorkOrderEvent();
        WorkOrderEventMapper.apply(request, child);
        child.setWorkOrderId(id);
        child.setByUser(CurrentUser.idOrNull());
        if (child.getAt() == null) {
            child.setAt(Instant.now());
        }
        child = workOrderEventRepository.saveAndFlush(child);
        WorkOrderEventResponse out = WorkOrderEventMapper.toResponse(child);
        audit.record("CREATE", "felling.work_order_events", child.getId(), null, out);
        return out;
    }
}
