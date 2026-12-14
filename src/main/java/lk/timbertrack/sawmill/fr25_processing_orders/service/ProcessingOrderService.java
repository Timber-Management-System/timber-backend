package lk.timbertrack.sawmill.fr25_processing_orders.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import lk.timbertrack.core.audit.AuditService;
import lk.timbertrack.core.crud.CrudService;
import lk.timbertrack.core.reference.ReferenceGenerator;
import lk.timbertrack.core.web.ActionRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.PlannedOutputRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.PlannedOutputResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingInputRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingInputResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingOrderRequest;
import lk.timbertrack.sawmill.fr25_processing_orders.api.dto.ProcessingOrderResponse;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.PlannedOutput;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingInput;
import lk.timbertrack.sawmill.fr25_processing_orders.domain.ProcessingOrder;
import lk.timbertrack.sawmill.fr25_processing_orders.repository.PlannedOutputRepository;
import lk.timbertrack.sawmill.fr25_processing_orders.repository.ProcessingInputRepository;
import lk.timbertrack.sawmill.fr25_processing_orders.repository.ProcessingOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * FR-25 Processing orders: business logic for sawmill.processing_orders.
 * List / get / create / update are handled by {@link CrudService} (paging, filters, version check, audit log).
 * Put the business rules in the hooks and action methods below. See README.md in this folder.
 */
@Service
public class ProcessingOrderService extends CrudService<ProcessingOrder, ProcessingOrderRequest, ProcessingOrderResponse> {

    private static final Set<String> FILTERS = Set.of("orderNo", "machineId", "speciesId", "salesOrderId", "plannedDate", "status", "supervisorId");
    private static final Set<String> SORTS = Set.of("id", "createdAt", "updatedAt", "orderNo", "machineId", "speciesId", "salesOrderId", "plannedDate", "targetOutputM3", "status", "supervisorId");
    private static final Set<String> SEARCH = Set.of("orderNo");

    private final ReferenceGenerator references;
    private final ProcessingInputRepository processingInputRepository;
    private final PlannedOutputRepository plannedOutputRepository;

    public ProcessingOrderService(ProcessingOrderRepository repository, AuditService audit, ReferenceGenerator references, ProcessingInputRepository processingInputRepository, PlannedOutputRepository plannedOutputRepository) {
        super(repository, audit);
        this.references = references;
        this.processingInputRepository = processingInputRepository;
        this.plannedOutputRepository = plannedOutputRepository;
    }

    @Override
    protected String auditName() {
        return "sawmill.processing_orders";
    }

    @Override
    protected ProcessingOrder newEntity() {
        return new ProcessingOrder();
    }

    @Override
    protected void apply(ProcessingOrderRequest request, ProcessingOrder entity) {
        ProcessingOrderMapper.apply(request, entity);
    }

    @Override
    protected ProcessingOrderResponse toResponse(ProcessingOrder entity) {
        return ProcessingOrderMapper.toResponse(entity);
    }

    @Override
    protected Long versionOf(ProcessingOrderRequest request) {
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
    protected void beforeCreate(ProcessingOrder e, ProcessingOrderRequest r) {
        // TODO(FR-25): add business checks for a new row here (see README.md in this folder).
        if (e.getOrderNo() == null) {
            e.setOrderNo(references.next("PRC"));
        }
    }

    @Override
    protected void beforeUpdate(ProcessingOrder e, ProcessingOrderRequest r) {
        // TODO(FR-25): block changes that the current status does not allow (for example after approval).
    }

    /**
     * Release the order to the floor. BR-05: input logs must be in stock.
     * Status: DRAFT -> NOT_STARTED.
     */
    @Transactional
    public ProcessingOrderResponse release(Long id, ActionRequest body) {
        // TODO(FR-25): call BR-05 here before the status changes, then add any extra checks this step needs.
        return transition(id, body, "release", Set.of("DRAFT"), "NOT_STARTED", false, e -> { });
    }

    /**
     * Start processing.
     * Status: NOT_STARTED -> IN_PROGRESS.
     */
    @Transactional
    public ProcessingOrderResponse start(Long id, ActionRequest body) {
        // TODO(FR-25): add any extra checks this step needs.
        return transition(id, body, "start", Set.of("NOT_STARTED"), "IN_PROGRESS", false, e -> { });
    }

    /**
     * Complete the order.
     * Status: IN_PROGRESS -> COMPLETED.
     */
    @Transactional
    public ProcessingOrderResponse complete(Long id, ActionRequest body) {
        // TODO(FR-25): add any extra checks this step needs.
        return transition(id, body, "complete", Set.of("IN_PROGRESS"), "COMPLETED", false, e -> { });
    }

    /**
     * Cancel the order.
     * Status: DRAFT / NOT_STARTED -> CANCELLED.
     */
    @Transactional
    public ProcessingOrderResponse cancel(Long id, ActionRequest body) {
        requireReason(body);
        // TODO(FR-25): add any extra checks this step needs.
        return transition(id, body, "cancel", Set.of("DRAFT", "NOT_STARTED"), "CANCELLED", false, e -> { });
    }

    /** sawmill.processing_inputs rows under one processing_orders row. */
    @Transactional(readOnly = true)
    public List<ProcessingInputResponse> listInputs(Long id) {
        load(id);
        return processingInputRepository.findByOrderIdOrderByIdAsc(id).stream().map(ProcessingInputMapper::toResponse).toList();
    }

    /** Adds one sawmill.processing_inputs row under a processing_orders row. */
    @Transactional
    public ProcessingInputResponse addProcessingInput(Long id, ProcessingInputRequest request) {
        load(id);
        // TODO(FR-25): check the parent's status allows new inputs and apply any business rule.
        ProcessingInput child = new ProcessingInput();
        ProcessingInputMapper.apply(request, child);
        child.setOrderId(id);
        if (child.getIssuedAt() == null) {
            child.setIssuedAt(Instant.now());
        }
        child = processingInputRepository.saveAndFlush(child);
        ProcessingInputResponse out = ProcessingInputMapper.toResponse(child);
        audit.record("CREATE", "sawmill.processing_inputs", child.getId(), null, out);
        return out;
    }

    /** sawmill.planned_outputs rows under one processing_orders row. */
    @Transactional(readOnly = true)
    public List<PlannedOutputResponse> listPlannedOutputs(Long id) {
        load(id);
        return plannedOutputRepository.findByOrderIdOrderByIdAsc(id).stream().map(PlannedOutputMapper::toResponse).toList();
    }

    /** Adds one sawmill.planned_outputs row under a processing_orders row. */
    @Transactional
    public PlannedOutputResponse addPlannedOutput(Long id, PlannedOutputRequest request) {
        load(id);
        // TODO(FR-25): check the parent's status allows new planned-outputs and apply any business rule.
        PlannedOutput child = new PlannedOutput();
        PlannedOutputMapper.apply(request, child);
        child.setOrderId(id);
        child = plannedOutputRepository.saveAndFlush(child);
        PlannedOutputResponse out = PlannedOutputMapper.toResponse(child);
        audit.record("CREATE", "sawmill.planned_outputs", child.getId(), null, out);
        return out;
    }
}
